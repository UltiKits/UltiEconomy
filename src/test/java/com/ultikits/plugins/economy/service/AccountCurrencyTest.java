package com.ultikits.plugins.economy.service;

import com.ultikits.plugins.economy.UltiEconomy;
import com.ultikits.plugins.economy.entity.AccountCurrencyEntity;
import com.ultikits.plugins.economy.entity.CurrencyBalanceEntity;
import com.ultikits.plugins.economy.entity.PlayerAccountEntity;
import com.ultikits.plugins.economy.i18n.CatalogueText;
import com.ultikits.plugins.economy.testsupport.InMemoryDataOperator;
import com.ultikits.plugins.economy.testsupport.LiveEconomy;
import com.ultikits.plugins.economy.testsupport.SteppedOperator;
import com.ultikits.plugins.economy.text.EconomyText;
import com.ultikits.ultitools.abstracts.UltiToolsPlugin;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.interfaces.DataOperator;
import com.ultikits.ultitools.interfaces.impl.data.sqlite.SQLiteDataOperator;
import com.ultikits.ultitools.interfaces.impl.logger.PluginLogger;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;

import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("UltiKits/UltiEconomy#72: accounts are never used as another currency")
class AccountCurrencyTest extends LiveEconomy {

    private static final String STEVE = "00000000-0000-0000-0000-00000000000a";

    @Autowired private UltiEconomy module;

    private final List<String> walletWrites = new ArrayList<>();
    private final InMemoryDataOperator<PlayerAccountEntity> accounts =
            InMemoryDataOperator.relational("economy_accounts", PlayerAccountEntity.class, null);
    private final InMemoryDataOperator<CurrencyBalanceEntity> balances =
            InMemoryDataOperator.relational("currency_balances", CurrencyBalanceEntity.class, null);
    private InMemoryDataOperator<AccountCurrencyEntity> records =
            InMemoryDataOperator.relational("economy_account_currency", AccountCurrencyEntity.class, null);
    private PluginLogger logger;
    private String language = "en";

    /** {@code currencies.yml} with coins and gems, one of them primary, and optional top-level lines. */
    private static CurrencyManager primary(String id, String... topLevel) {
        return new CurrencyManager(YamlConfiguration.loadConfiguration(new StringReader(
                String.join("\n", topLevel) + "\ncurrencies:\n  coins:\n    primary: " + "coins".equals(id)
                        + "\n  gems:\n    primary: " + "gems".equals(id) + "\n")));
    }

    private boolean start(CurrencyManager currencies) {
        return start(accounts, balances, records, currencies);
    }

    private boolean start(DataOperator<PlayerAccountEntity> accountStore, DataOperator<CurrencyBalanceEntity> balanceStore,
                          DataOperator<AccountCurrencyEntity> recordStore, CurrencyManager currencies) {
        UltiToolsPlugin plugin = mock(UltiToolsPlugin.class);
        logger = mock(PluginLogger.class);
        when(plugin.getLogger()).thenReturn(logger);
        CatalogueText.bind(plugin, language);
        return new AccountCurrency(plugin, watched("economy_accounts", accountStore),
                watched("currency_balances", balanceStore), recordStore, currencies,
                EconomyText.messagesFor(plugin)).matchesPrimary();
    }

    private <T extends com.ultikits.ultitools.abstracts.data.BaseDataEntity<String>> DataOperator<T> watched(
            String table, DataOperator<T> store) {
        return new SteppedOperator<>(table, store, call -> {
            if (!call.startsWith("get")) {
                walletWrites.add(call);
            }
        });
    }

    private String error() {
        ArgumentCaptor<String> line = ArgumentCaptor.forClass(String.class);
        verify(logger).error(line.capture());
        return line.getValue();
    }

    private void account() {
        accounts.seed(PlayerAccountEntity.builder().uuid(STEVE).playerName("Steve").cash(100).bank(50).build());
    }

    private void wallet(String currencyId) {
        balances.seed(CurrencyBalanceEntity.builder().uuid(STEVE).currencyId(currencyId).cash(7).bank(3).build());
    }

    private List<String> recorded() {
        return records.getAll().stream().map(AccountCurrencyEntity::getCurrencyId).toList();
    }

    @Test
    @DisplayName("an empty database records the primary currency, and a later change of it is refused until it is changed back")
    void changeAfterRecordingIsRefused() {
        assertThat(start(primary("coins"))).isTrue();
        assertThat(recorded()).containsExactly("coins");
        account();
        wallet("gems");

        assertThat(start(primary("gems"))).isFalse();
        assertThat(error()).contains("No balance was changed", "balances are in 'coins'", "primary currency is now 'gems'",
                "Set primary: true on 'coins' again");
        assertThat(recorded()).containsExactly("coins");

        assertThat(start(primary("coins"))).isTrue();
        verify(logger, never()).error(anyString());
        assertThat(walletWrites).isEmpty();
    }

    @Test
    @DisplayName("UltiKits/UltiEconomy#135: while there is no account the primary currency can still be changed")
    void changeWithoutAccountsIsRecorded() {
        assertThat(start(primary("coins"))).isTrue();
        wallet("coins");

        assertThat(start(primary("gems"))).isTrue();
        verify(logger, never()).error(anyString());
        verify(logger).info(contains("'gems' instead of 'coins'"));
        assertThat(recorded()).containsExactly("gems");
        assertThat(walletWrites).isEmpty();

        account();
        assertThat(start(primary("coins"))).isFalse();
        assertThat(error()).contains("balances are in 'gems'");
        assertThat(recorded()).containsExactly("gems");
    }

    @Test
    @DisplayName("a leftover declaration does not stop a database without accounts either")
    void declarationWithoutAccountsDoesNotMatter() {
        assertThat(start(primary("gems", "account-currency: coins"))).isTrue();
        assertThat(recorded()).containsExactly("gems");
    }

    @Test
    @DisplayName("accounts that cannot be read are not taken for no accounts")
    void unreadableAccountsAreNotNoAccounts() {
        assertThat(start(primary("coins"))).isTrue();
        DataOperator<PlayerAccountEntity> unreadable = new SteppedOperator<>("accounts", accounts, call -> {
            throw new IllegalStateException("connection lost");
        });

        assertThat(start(unreadable, balances, records, primary("gems"))).isFalse();
        assertThat(error()).contains("connection lost", "No balance was changed");
        assertThat(recorded()).containsExactly("coins");
    }

    @Test
    @DisplayName("a change that cannot be stored refuses the module")
    void unstorableChangeIsRefused() {
        assertThat(start(primary("coins"))).isTrue();
        DataOperator<AccountCurrencyEntity> broken = new SteppedOperator<>("records", records, call -> {
            if (call.startsWith("update")) {
                throw new IllegalStateException("disk full");
            }
        });

        assertThat(start(accounts, balances, broken, primary("gems"))).isFalse();
        assertThat(error()).contains("disk full");
        assertThat(recorded()).containsExactly("coins");
    }

    @Test
    @DisplayName("of two servers changing it at once, the one whose currency lost is refused")
    void firstChangeWins() {
        assertThat(start(primary("coins"))).isTrue();
        DataOperator<AccountCurrencyEntity> raced = new SteppedOperator<>("records", records, call -> {
            if (call.startsWith("update")) {
                records.delById(AccountCurrency.RECORD_ID);
                AccountCurrencyEntity other = new AccountCurrencyEntity("rubies");
                other.setId(AccountCurrency.RECORD_ID);
                records.insert(other);
            }
        });

        assertThat(start(accounts, balances, raced, primary("gems"))).isFalse();
        assertThat(error()).contains("balances are in 'rubies'");
        assertThat(recorded()).containsExactly("rubies");
    }

    @Test
    @DisplayName("on JSON storage a change is on disk before the merge may start")
    void cachedChangeIsFlushed() {
        records = InMemoryDataOperator.cached("economy_account_currency", AccountCurrencyEntity.class, null);
        assertThat(start(primary("coins"))).isTrue();
        assertThat(start(primary("gems"))).isTrue();
        records.restartFromDisk();
        assertThat(recorded()).containsExactly("gems");
    }

    @Test
    @DisplayName("a declaration cannot override the record")
    void declarationDoesNotOverrideTheRecord() {
        assertThat(start(primary("coins"))).isTrue();
        account();

        assertThat(start(primary("gems", "account-currency: gems"))).isFalse();
        assertThat(recorded()).containsExactly("coins");
    }

    @Test
    @DisplayName("an older database whose other currencies all have wallets, and the primary none, records the primary currency")
    void mergedDatabaseIsRecorded() {
        account();
        wallet("gems");

        assertThat(start(primary("coins"))).isTrue();
        assertThat(recorded()).containsExactly("coins");
        assertThat(walletWrites).isEmpty();
    }

    @Test
    @DisplayName("an account row that cannot be read (#73) does not stop a database whose wallets settle the question")
    void unreadableAccountDoesNotMatterWhenWalletsSettleIt() {
        account();
        wallet("gems");
        DataOperator<PlayerAccountEntity> unreadable = new SteppedOperator<>("accounts", accounts, call -> {
            throw new IllegalArgumentException("Infinity is not a valid double value");
        });

        assertThat(start(unreadable, balances, records, primary("coins"))).isTrue();
        assertThat(recorded()).containsExactly("coins");
    }

    @Test
    @DisplayName("an older database with wallets in the primary currency is refused, unrecorded: a 2.0.0 store and a changed primary look the same")
    void walletsInThePrimaryCurrencyAreRefused() {
        account();
        wallet("coins");
        wallet("gems");

        assertThat(start(primary("coins"))).isFalse();
        assertThat(error()).contains("No balance was changed", "make the original currency primary again");
        assertThat(recorded()).isEmpty();
        assertThat(walletWrites).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"en", "zh"})
    @DisplayName("each refusal is one log record of short lines, and what has to be copied stands on a line of its own")
    void refusalsAreReadable(String code) {
        language = code;
        String file = "plugins/UltiTools/pluginConfig/UltiTools-Economy/config/currencies.yml";
        account();
        wallet("coins");

        assertThat(start(primary("coins"))).isFalse();
        assertThat(error()).contains(file);
        assertThat(error().lines()).contains("account-currency: coins").hasSize(8).allMatch(line -> line.length() <= 200);

        assertThat(start(primary("coins", "account-currency: gems"))).isFalse();
        assertThat(error()).contains(file);
        assertThat(error().lines()).contains("DELETE FROM economy_account_currency;", "account-currency: coins")
                .allMatch(line -> line.length() <= 200);

        assertThat(start(primary("coins", "account-currency: conis"))).isFalse();
        assertThat(error()).contains(file);
        assertThat(error().lines()).hasSize(3).allMatch(line -> line.length() <= 200);
    }

    @Test
    @DisplayName("a refused change to a new currency, once undone, is settled by the line the error then shows")
    void undoneChangeIsSettledByTheDeclaration() {
        account();

        assertThat(start(primary("gems"))).isFalse();
        assertThat(start(primary("coins"))).isFalse();
        assertThat(error()).contains("If this message appears again after that, follow (1)").contains("account-currency: coins");
        assertThat(start(primary("coins", "account-currency: coins"))).isTrue();
        assertThat(recorded()).containsExactly("coins");
        assertThat(walletWrites).isEmpty();
    }

    @Test
    @DisplayName("an older database with no wallets in another configured currency is refused: that may be the former primary")
    void otherCurrencyWithoutWalletsIsRefused() {
        account();

        assertThat(start(primary("gems"))).isFalse();
        assertThat(recorded()).isEmpty();
    }

    @Test
    @DisplayName("the operator's declaration settles an older database: the declared currency starts, any other is refused")
    void declarationSettlesAnOlderDatabase() {
        account();
        wallet("coins");
        wallet("gems");

        assertThat(start(primary("gems", "account-currency: coins"))).isFalse();
        assertThat(error()).contains("balances are in 'coins'", "primary currency is now 'gems'");
        assertThat(recorded()).isEmpty();

        assertThat(start(primary("coins", "account-currency: ' coins '"))).isTrue();
        assertThat(recorded()).containsExactly("coins");
        assertThat(walletWrites).isEmpty();
    }

    @Test
    @DisplayName("a declared currency that is not in the file is reported as such, not as what the accounts hold")
    void declaredCurrencyMustBeConfigured() {
        account();
        wallet("coins");

        assertThat(start(primary("coins", "account-currency: conis"))).isFalse();
        assertThat(error()).contains("account-currency", "'conis'", "no currency with that id")
                .doesNotContain("balances are in 'conis'");
        assertThat(recorded()).isEmpty();
        assertThat(walletWrites).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"account-currency:", "account-currency: ''", "account-currency: '  '"})
    @DisplayName("an empty declaration declares nothing")
    void emptyDeclaration(String line) {
        assertThat(primary("coins", line).getDeclaredAccountCurrency()).isNull();
    }

    @Test
    @DisplayName("of two servers recording at once, the one whose primary currency lost is refused")
    void firstRecordWins() {
        DataOperator<AccountCurrencyEntity> raced = new SteppedOperator<>("records", records, call -> {
            if (call.startsWith("insert")) {
                AccountCurrencyEntity other = new AccountCurrencyEntity("coins");
                other.setId(AccountCurrency.RECORD_ID);
                records.insert(other);
            }
        });

        assertThat(start(accounts, balances, raced, primary("gems"))).isFalse();
        assertThat(error()).contains("balances are in 'coins'");
        assertThat(recorded()).containsExactly("coins");
    }

    @Test
    @DisplayName("a record that cannot be stored refuses the module")
    void storageFailureIsRefused() {
        DataOperator<AccountCurrencyEntity> broken = new SteppedOperator<>("records", records, call -> {
            if (call.startsWith("insert")) {
                throw new IllegalStateException("disk full");
            }
        });

        assertThat(start(accounts, balances, broken, primary("coins"))).isFalse();
        assertThat(error()).contains("disk full", "No balance was changed");
    }

    @Test
    @DisplayName("on JSON storage the record is on disk before the merge may start")
    void cachedRecordIsFlushed() {
        records = InMemoryDataOperator.cached("economy_account_currency", AccountCurrencyEntity.class, null);

        assertThat(start(primary("coins"))).isTrue();
        records.restartFromDisk();
        assertThat(recorded()).containsExactly("coins");
    }

    @Test
    @DisplayName("on real SQLite the loaded module has recorded its primary currency, and a changed one is refused")
    void sqlite() {
        DataOperator<AccountCurrencyEntity> stored = module.getDataOperator(AccountCurrencyEntity.class);
        DataOperator<PlayerAccountEntity> storedAccounts = module.getDataOperator(PlayerAccountEntity.class);
        assertThat(stored).isInstanceOf(SQLiteDataOperator.class);
        assertThat(stored.getAll()).extracting(AccountCurrencyEntity::getId, AccountCurrencyEntity::getCurrencyId)
                .containsExactly(org.assertj.core.groups.Tuple.tuple("account-currency", "coins"));
        storedAccounts.insert(PlayerAccountEntity.builder().uuid(UUID.randomUUID().toString())
                .playerName("Steve").cash(100).bank(50).build());

        assertThat(start(storedAccounts, module.getDataOperator(CurrencyBalanceEntity.class), stored, primary("gems")))
                .isFalse();
        assertThat(stored.getAll()).extracting(AccountCurrencyEntity::getCurrencyId).containsExactly("coins");
    }
}
