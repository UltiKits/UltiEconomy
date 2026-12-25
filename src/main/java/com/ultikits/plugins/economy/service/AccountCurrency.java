package com.ultikits.plugins.economy.service;

import com.ultikits.plugins.economy.entity.AccountCurrencyEntity;
import com.ultikits.plugins.economy.entity.CurrencyBalanceEntity;
import com.ultikits.plugins.economy.entity.PlayerAccountEntity;
import com.ultikits.plugins.economy.model.CurrencyDefinition;
import com.ultikits.plugins.economy.text.EconomyText;
import com.ultikits.ultitools.abstracts.UltiToolsPlugin;
import com.ultikits.ultitools.entities.WhereCondition;
import com.ultikits.ultitools.interfaces.Cached;
import com.ultikits.ultitools.interfaces.DataOperator;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.ultitools.text.Messages;

import java.util.HashSet;
import java.util.Set;

/**
 * Refuses to start on a database whose accounts are in another currency than the configured primary one
 * (UltiKits/UltiEconomy#72). Runs before {@link PrimaryWalletMerge}, which would otherwise add the new
 * primary currency's wallets to accounts holding the old one. It never writes a balance.
 *
 * <p><b>A database without the record.</b> Every database written before this check lacks it. The primary
 * currency is recorded only where that cannot mix two currencies:
 * <ul>
 *   <li>there is no account, so there is nothing the record could mislabel; or</li>
 *   <li>the operator declared it ({@code account-currency} in {@code currencies.yml}); or</li>
 *   <li>no wallet row is in the primary currency, so the merge has nothing to add, and every other
 *       configured currency has rows. From 3.0.0 on, a joining player gets a row for each currency
 *       except the primary one, so a configured currency without rows may be the former primary.</li>
 * </ul>
 * Otherwise the stored rows fit two histories equally well -- a 2.0.0 database, whose second wallet has to
 * be merged, and a changed primary currency, whose wallet must not be -- so the module does not start
 * until the operator says which it is.
 *
 * <p><b>Before the first account.</b> The record is made on the first start, when {@code currencies.yml} has just
 * been created. While the account table reads as empty there is no amount in the recorded currency, so the
 * record follows the configuration (UltiKits/UltiEconomy#135). A read that fails is not an empty table.
 *
 * <p><b>A wrong record.</b> When the primary currency is changed in the same restart that installs this
 * check, the new one is recorded although the accounts hold the old one, if the new one has no wallets and
 * the old one either was removed from the configuration or has wallets because the database comes directly
 * from 2.0.0. These rows look like those of a server that never changed it. No balance is moved then, because
 * the merge has nothing to add, but changing the configuration back is refused. So recording is logged, and
 * the refusal says how to correct the record.
 */
public final class AccountCurrency {

    /** The record's id; being the table's primary key, it admits one record per database. */
    static final String RECORD_ID = "account-currency";

    private final UltiToolsPlugin plugin;
    private final DataOperator<PlayerAccountEntity> accounts;
    private final DataOperator<CurrencyBalanceEntity> balances;
    private final DataOperator<AccountCurrencyEntity> records;
    private final CurrencyManager currencies;
    private final Messages messages;

    public AccountCurrency(UltiToolsPlugin plugin, DataOperator<PlayerAccountEntity> accounts,
                           DataOperator<CurrencyBalanceEntity> balances,
                           DataOperator<AccountCurrencyEntity> records,
                           CurrencyManager currencies, Messages messages) {
        this.plugin = plugin;
        this.accounts = accounts;
        this.balances = balances;
        this.records = records;
        this.currencies = currencies;
        this.messages = messages;
    }

    /**
     * Compares the recorded currency with the configured primary one, recording it first where that is safe.
     *
     * @return true when they are the same; false, after logging what to do, when they differ, when the
     *         accounts' currency is unknown, or when storage failed: the caller must not start
     */
    public boolean matchesPrimary() {
        String primary = currencies.getPrimaryCurrencyId();
        try {
            AccountCurrencyEntity stored = records.getById(RECORD_ID);
            String held;
            if (stored != null) {
                held = stored.getCurrencyId();
            } else {
                held = currencies.getDeclaredAccountCurrency();
                if (held != null && !currencies.hasCurrency(held)) {
                    plugin.getLogger().error(EconomyText.plain(messages, "economy.log.account_currency.undefined",
                            Arg.string("declared", held)));
                    return false;
                }
                if (held == null && !safeToAssume(primary)) {
                    plugin.getLogger().error(EconomyText.plain(messages, "economy.log.account_currency.unknown",
                            Arg.string("currency", primary)));
                    return false;
                }
                if (held == null || held.equals(primary) || accounts.getAll().isEmpty()) {
                    held = record(primary);
                }
            }
            // Without an account nothing is held in the recorded currency yet (UltiKits/UltiEconomy#135). A
            // record another server has just made is left alone: that server is starting with its currency.
            if (stored != null && !primary.equals(held) && accounts.getAll().isEmpty()) {
                held = replace(stored, primary);
            }
            if (primary.equals(held)) {
                return true;
            }
            plugin.getLogger().error(EconomyText.plain(messages, "economy.log.account_currency.changed",
                    Arg.string("recorded", String.valueOf(held)), Arg.string("currency", primary)));
        } catch (RuntimeException e) {
            plugin.getLogger().error(EconomyText.plain(messages, "economy.log.account_currency.failed",
                    Arg.string("reason", String.valueOf(e.getMessage()))));
        }
        return false;
    }

    private boolean safeToAssume(String primary) {
        Set<String> stored = new HashSet<>();
        for (CurrencyBalanceEntity row : balances.getAll()) {
            stored.add(row.getCurrencyId());
        }
        for (CurrencyDefinition currency : currencies.getAllCurrencies()) {
            if (currency.getId().equals(primary) == stored.contains(currency.getId())) {
                // Read only here: one unreadable account row (UltiKits/UltiEconomy#73) makes this throw.
                return accounts.getAll().isEmpty();
            }
        }
        return true;
    }

    /**
     * Changes the record to {@code currencyId}, durably, before anything is merged.
     *
     * @return the currency then stored: another server's when it changed the record first
     */
    private String replace(AccountCurrencyEntity stored, String currencyId) {
        String previous = stored.getCurrencyId();
        stored.setCurrencyId(currencyId);
        boolean replaced = records.updateIf(stored,
                WhereCondition.builder().column("currency_id").value(previous).build());
        AccountCurrencyEntity now = records.getById(RECORD_ID);
        if (now == null) {
            throw new IllegalStateException("the record could not be stored");
        }
        if (records instanceof Cached) {
            ((Cached) records).flush();
        }
        if (replaced) {
            plugin.getLogger().info(EconomyText.plain(messages, "economy.log.account_currency.replaced",
                    Arg.string("recorded", String.valueOf(previous)), Arg.string("currency", currencyId)));
        }
        return now.getCurrencyId();
    }

    /**
     * Stores the record, durably, before anything is merged.
     *
     * @return the stored currency: another server's when it recorded first
     */
    private String record(String currencyId) {
        AccountCurrencyEntity created = new AccountCurrencyEntity(currencyId);
        created.setId(RECORD_ID);
        RuntimeException refused = null;
        try {
            records.insert(created);
        } catch (RuntimeException e) {
            refused = e;
        }
        AccountCurrencyEntity stored = records.getById(RECORD_ID);
        if (stored == null) {
            throw refused != null ? refused : new IllegalStateException("the record could not be stored");
        }
        if (records instanceof Cached) {
            ((Cached) records).flush();
        }
        if (refused == null) {
            plugin.getLogger().info(EconomyText.plain(messages, "economy.log.account_currency.recorded",
                    Arg.string("currency", currencyId)));
        }
        return stored.getCurrencyId();
    }
}
