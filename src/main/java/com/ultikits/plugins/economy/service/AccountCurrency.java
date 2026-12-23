package com.ultikits.plugins.economy.service;

import com.ultikits.plugins.economy.entity.AccountCurrencyEntity;
import com.ultikits.plugins.economy.entity.CurrencyBalanceEntity;
import com.ultikits.plugins.economy.entity.PlayerAccountEntity;
import com.ultikits.plugins.economy.model.CurrencyDefinition;
import com.ultikits.plugins.economy.text.EconomyText;
import com.ultikits.ultitools.abstracts.UltiToolsPlugin;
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
 * until the operator says which it is. One change stays invisible: the former primary currency was
 * removed from the configuration in the same restart that installs this check. No balance is moved then
 * either, because the merge has nothing to add.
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
                if (held == null && !safeToAssume(primary)) {
                    plugin.getLogger().error(EconomyText.plain(messages, "economy.log.account_currency.unknown",
                            Arg.string("currency", primary)));
                    return false;
                }
                if (held == null || held.equals(primary)) {
                    held = record(primary);
                }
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
        return stored.getCurrencyId();
    }
}
