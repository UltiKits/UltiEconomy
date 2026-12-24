package com.ultikits.plugins.economy;

import com.ultikits.plugins.economy.config.EconomyConfig;
import com.ultikits.plugins.economy.entity.AccountCurrencyEntity;
import com.ultikits.plugins.economy.entity.CurrencyBalanceEntity;
import com.ultikits.plugins.economy.entity.PlayerAccountEntity;
import com.ultikits.plugins.economy.entity.TreasuryEntity;
import com.ultikits.plugins.economy.entity.WalletMergeClaimEntity;
import com.ultikits.plugins.economy.entity.WealthTaxStateEntity;
import com.ultikits.plugins.economy.i18n.CatalogueText;
import com.ultikits.plugins.economy.service.CurrencyManager;
import com.ultikits.plugins.economy.service.EconomyService;
import com.ultikits.plugins.economy.service.TaxService;
import com.ultikits.plugins.economy.service.WealthTaxService;
import com.ultikits.plugins.economy.testsupport.LiveEconomy;
import com.ultikits.ultitools.UltiTools;
import com.ultikits.ultitools.abstracts.data.BaseDataEntity;
import com.ultikits.ultitools.context.BeanRegistry;
import com.ultikits.ultitools.interfaces.Cached;
import com.ultikits.ultitools.interfaces.DataOperator;
import com.ultikits.ultitools.interfaces.DataStore;
import com.ultikits.ultitools.interfaces.impl.data.mysql.MysqlDataOperator;
import com.ultikits.ultitools.interfaces.impl.data.sqlite.SQLiteDataOperator;
import com.ultikits.ultitools.interfaces.impl.logger.PluginLogger;
import com.ultikits.ultitools.manager.DataScope;
import com.ultikits.ultitools.manager.DataStoreManager;
import com.ultikits.ultitools.text.Messages;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.sqlite.SQLiteDataSource;

import java.io.IOException;
import java.io.StringReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * UltiKits/UltiEconomy#112 and #116. The JSON store is the one the framework itself opens for a server with
 * {@code datasource.type: json}, and the files are written where the framework's documentation puts them,
 * so a framework that moves them fails here.
 */
@DisplayName("UltiKits/UltiEconomy#112: a balance file that cannot be read refuses the module")
class UnreadableBalanceFilesOnLoadTest extends LiveEconomy {

    private static final String STEVE = "00000000-0000-0000-0000-00000000000a";

    private Path data;
    private DataStore json;
    private PluginLogger logger;

    @BeforeEach
    void emptyStore() throws IOException {
        data = UltiTools.getInstance().getDataFolder().toPath().resolve("data").resolve("UltiTools-Economy");
        assertThat(data).doesNotExist();
    }

    @AfterEach
    void closeStore() throws IOException {
        if (json != null) {
            DataStoreManager.unregister(json);
        }
        if (Files.exists(data)) {
            try (var files = Files.walk(data)) {
                for (Path file : files.sorted(java.util.Comparator.reverseOrder()).toList()) {
                    Files.delete(file);
                }
            }
        }
    }

    @Test
    @DisplayName("a damaged 4.0.0 account is refused without changing any file, and is whole again once restored")
    void damagedAccount() throws IOException {
        String id = UUID.randomUUID().toString();
        String intact = account(id, STEVE, 5000, 700);
        write("economy_accounts", id, intact.substring(0, 60));
        write("economy_accounts", "healthy", account("healthy", UUID.randomUUID().toString(), 1, 2));
        Map<String, String> before = files();

        assertThat(startOnJson()).isFalse();
        assertThat(error()).contains("UltiEconomy did not start. No balance file was changed.")
                .contains("1 balance file(s)").contains("economy_accounts" + java.io.File.separator + id + ".json")
                .doesNotContain("healthy.json");
        closeServer();
        assertThat(files()).isEqualTo(before);

        write("economy_accounts", id, intact);
        assertThat(startOnJson()).isTrue();
        verify(logger, never()).error(anyString());
        assertThat(jsonRows(PlayerAccountEntity.class).getAll()).hasSize(2)
                .filteredOn(a -> STEVE.equals(a.getUuid())).singleElement()
                .satisfies(a -> assertThat(a.getCash() + "/" + a.getBank()).isEqualTo("5000.0/700.0"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "{", "[]", "{}", "\0\0\0\0", "{\"cash\": 5000.0, \"bank\": 700.0}"})
    @DisplayName("an account file without a readable owner is refused")
    void noReadableOwner(String content) throws IOException {
        write("economy_accounts", "broken", content);

        assertThat(startOnJson()).isFalse();
        assertThat(error()).contains("broken.json");
    }

    @ParameterizedTest
    @ValueSource(strings = {"{\"uuid\": \"" + STEVE + "\", \"cu", "{\"uuid\": \"" + STEVE + "\", \"cash\": 5.0}",
            "{\"currencyId\": \"gems\", \"cash\": 5.0}"})
    @DisplayName("a damaged wallet of another currency is refused before the primary wallets are merged")
    void damagedWallet(String content) throws IOException {
        write("economy_accounts", "a", account("a", STEVE, 500, 100));
        write("currency_balances", "merge", "{\"uuid\": \"" + STEVE
                + "\", \"currencyId\": \"coins\", \"cash\": 1000.0, \"bank\": 50.0, \"id\": \"merge\"}");
        write("currency_balances", "broken", content);
        write("economy_account_currency", "account-currency",
                "{\"currencyId\": \"coins\", \"id\": \"account-currency\"}");
        Map<String, String> before = files();

        assertThat(startOnJson()).isFalse();
        assertThat(error()).contains("currency_balances" + java.io.File.separator + "broken.json")
                .doesNotContain("merge.json");
        closeServer();
        assertThat(files()).isEqualTo(before);
    }

    /** UltiKits/UltiEconomy#116: 2.0.0 gave treasury rows random ids, so the next tax made a second row from zero. */
    @ParameterizedTest
    @ValueSource(strings = {"", "{\"currencyId\": \"coins\", \"bal", "{}", "{\"balance\": 500.0, \"id\": \"0b5e\"}"})
    @DisplayName("a damaged treasury file is refused, and no second treasury row appears once it is restored")
    void damagedTreasury(String content) throws Exception {
        String intact = "{\"currencyId\": \"coins\", \"balance\": 500.0, \"id\": \"0b5e\"}";
        write("economy_accounts", "a", account("a", STEVE, 500, 100));
        write("economy_treasury", "gems", "{\"currencyId\": \"gems\", \"balance\": 3.0, \"id\": \"gems\"}");
        write("economy_treasury", "0b5e", content);
        Map<String, String> before = files();

        assertThat(startOnJson()).isFalse();
        assertThat(error()).contains("UltiEconomy did not start. No balance file was changed.")
                .contains("1 balance file(s)").contains("tax treasury")
                .contains("economy_treasury" + java.io.File.separator + "0b5e.json").doesNotContain("gems.json");
        closeServer();
        assertThat(files()).isEqualTo(before);

        write("economy_treasury", "0b5e", intact);
        assertThat(startOnJson()).isTrue();
        verify(logger, never()).error(anyString());
        var treasury = jsonRows(TreasuryEntity.class);
        assertThat(new TaxService(new EconomyConfig(), treasury).depositToTreasury(5, "coins")).isTrue();
        assertThat(treasury.getAll()).filteredOn(row -> "coins".equals(row.getCurrencyId())).singleElement()
                .satisfies(row -> assertThat(row.getBalance()).isEqualTo(505.0));
    }

    /** The framework creates every service before {@code registerSelf()}, and starts its schedule only after it. */
    @Test
    @DisplayName("the wealth tax, created before the check, has written nothing when the module is refused")
    void wealthTaxOfARefusedStart() throws IOException {
        write("economy_accounts", "broken", "");
        Map<String, String> before = files();
        json = DataStoreManager.getDatastore("json");
        UltiEconomy module = mock(UltiEconomy.class);
        EconomyConfig config = new EconomyConfig();
        config.setWealthTaxEnabled(true);
        when(module.getConfig(EconomyConfig.class)).thenReturn(config);
        when(module.getDataOperator(any())).thenAnswer(call -> jsonRows(call.getArgument(0)));
        new WealthTaxService(module, mock(EconomyService.class), mock(Messages.class));

        assertThat(startOnJson()).isFalse();
        closeServer();
        assertThat(files()).isEqualTo(before);
        verify(module).getDataOperator(WealthTaxStateEntity.class);
        assertThat(data.resolve("economy_wealth_tax")).doesNotExist();
        assertThat(data.resolve("economy_wealth_tax_players")).doesNotExist();
    }

    @Test
    @DisplayName("at most 20 files are listed, and the rest are counted")
    void longList() throws IOException {
        for (int i = 10; i < 33; i++) {
            write("economy_accounts", "broken-" + i, "");
        }

        assertThat(startOnJson()).isFalse();
        assertThat(error()).contains("23 balance file(s)").contains("broken-10.json", "broken-29.json")
                .doesNotContain("broken-30.json").contains("3 more");
    }

    @Test
    @DisplayName("an empty JSON store starts, and other files beside the accounts are ignored")
    void nothingDamaged() throws IOException {
        assertThat(startOnJson()).isTrue();
        closeServer();
        Files.createDirectories(data.resolve("economy_accounts"));
        Files.writeString(data.resolve("economy_accounts").resolve("a.json.bak"), "old copy");
        write("economy_accounts", "no-id", account("no-id", STEVE, 5, 6).replace("\"no-id\"", "null"));

        assertThat(startOnJson()).isTrue();
        verify(logger, never()).error(anyString());
    }

    @Test
    @DisplayName("a folder named like a balance file is ignored, as the framework ignores it")
    void folderNamedLikeAFile() throws IOException {
        Files.createDirectories(data.resolve("economy_accounts").resolve("old.json"));
        Files.createDirectories(data.resolve("currency_balances").resolve("old.json"));

        assertThat(startOnJson()).isTrue();
        verify(logger, never()).error(anyString());
    }

    @Test
    @DisplayName("a symbolic link is refused, because the framework does not load it")
    void linkedAccount(@TempDir Path directory) throws IOException {
        Path target = Files.writeString(directory.resolve("linked.json"), account("linked", STEVE, 5000, 700));
        Files.createDirectories(data.resolve("economy_accounts"));
        Files.createSymbolicLink(data.resolve("economy_accounts").resolve("linked.json"), target);

        assertThat(startOnJson()).isFalse();
        assertThat(error()).contains("linked.json");
    }

    @Test
    @DisplayName("SQLite starts even with a damaged file left in the JSON folder; MySQL is not checked either")
    void databasesAreNotChecked(@TempDir Path directory) throws IOException {
        write("economy_accounts", "broken", "");
        write("economy_treasury", "broken", "");
        SQLiteDataSource database = new SQLiteDataSource();
        database.setUrl("jdbc:sqlite:" + directory.resolve("UltiTools-Economy.db"));

        assertThat(start(new SQLiteDataOperator<>(database, PlayerAccountEntity.class),
                new SQLiteDataOperator<>(database, CurrencyBalanceEntity.class),
                new SQLiteDataOperator<>(database, TreasuryEntity.class),
                new SQLiteDataOperator<>(database, AccountCurrencyEntity.class),
                new SQLiteDataOperator<>(database, WalletMergeClaimEntity.class))).isTrue();
        verify(logger, never()).error(anyString());
        // The check applies to Cached operators only.
        assertThat(Cached.class.isAssignableFrom(MysqlDataOperator.class)).isFalse();
    }

    private boolean startOnJson() {
        json = DataStoreManager.getDatastore("json");
        return start(jsonRows(PlayerAccountEntity.class), jsonRows(CurrencyBalanceEntity.class),
                jsonRows(TreasuryEntity.class), jsonRows(AccountCurrencyEntity.class), jsonRows(WalletMergeClaimEntity.class));
    }

    /** Writes what a stopping server writes; the next start reads the files again. */
    private void closeServer() {
        DataStoreManager.unregister(json);
        json = null;
    }

    private <T extends BaseDataEntity<String>> DataOperator<T> jsonRows(Class<T> entity) {
        DataScope scope = mock(DataScope.class);
        when(scope.owns(any())).thenReturn(true);
        when(scope.getPluginName()).thenReturn("UltiTools-Economy");
        when(scope.getDataFolder()).thenReturn(UltiTools.getInstance().getDataFolder());
        return json.getOperator(scope, entity);
    }

    private boolean start(DataOperator<PlayerAccountEntity> accounts, DataOperator<CurrencyBalanceEntity> balances,
                          DataOperator<TreasuryEntity> treasury, DataOperator<AccountCurrencyEntity> records, DataOperator<WalletMergeClaimEntity> claims) {
        UltiEconomy module = mock(UltiEconomy.class);
        logger = mock(PluginLogger.class);
        EconomyConfig config = new EconomyConfig();
        BeanRegistry beans = mock(BeanRegistry.class);
        when(module.getLogger()).thenReturn(logger);
        when(module.getPluginName()).thenReturn("UltiTools-Economy");
        when(module.getConfig(EconomyConfig.class)).thenReturn(config);
        when(module.getBeanRegistry()).thenReturn(beans);
        CatalogueText.bind(module, "en");
        when(beans.getBean(EconomyService.class)).thenReturn(mock(EconomyService.class));
        when(module.getCurrencyManager()).thenReturn(new CurrencyManager(YamlConfiguration.loadConfiguration(
                new StringReader("account-currency: coins\ncurrencies:\n  coins:\n    initial-cash: 1000.0\n"
                        + "    primary: true\n  gems:\n    initial-cash: 0.0\n"))));
        when(module.getDataOperator(PlayerAccountEntity.class)).thenReturn(accounts);
        when(module.getDataOperator(CurrencyBalanceEntity.class)).thenReturn(balances);
        when(module.getDataOperator(TreasuryEntity.class)).thenReturn(treasury);
        when(module.getDataOperator(AccountCurrencyEntity.class)).thenReturn(records);
        when(module.getDataOperator(WalletMergeClaimEntity.class)).thenReturn(claims);
        when(module.registerSelf()).thenCallRealMethod();
        return module.registerSelf();
    }

    private String error() {
        ArgumentCaptor<String> line = ArgumentCaptor.forClass(String.class);
        verify(logger).error(line.capture());
        return line.getValue();
    }

    private void write(String table, String id, String content) throws IOException {
        Files.createDirectories(data.resolve(table));
        Files.writeString(data.resolve(table).resolve(id + ".json"), content);
    }

    private Map<String, String> files() throws IOException {
        try (var files = Files.walk(data)) {
            return files.filter(Files::isRegularFile).collect(Collectors.toMap(
                    file -> data.relativize(file).toString(), UnreadableBalanceFilesOnLoadTest::read,
                    (a, b) -> a, TreeMap::new));
        }
    }

    private static String read(Path file) {
        try {
            return Files.readString(file);
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    private static String account(String id, String uuid, double cash, double bank) {
        return "{\"uuid\": \"" + uuid + "\", \"playerName\": \"Player\", \"cash\": " + cash + ", \"bank\": " + bank
                + ", \"id\": \"" + id + "\"}";
    }
}
