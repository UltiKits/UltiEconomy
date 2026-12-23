package com.ultikits.plugins.economy.service;

import com.ultikits.plugins.economy.UltiEconomy;
import com.ultikits.plugins.economy.config.EconomyConfig;
import com.ultikits.plugins.economy.config.WealthTaxTerms;
import com.ultikits.plugins.economy.entity.PlayerAccountEntity;
import com.ultikits.plugins.economy.entity.TreasuryEntity;
import com.ultikits.plugins.economy.entity.WealthTaxPlayerEntity;
import com.ultikits.plugins.economy.entity.WealthTaxStateEntity;
import com.ultikits.plugins.economy.testsupport.LiveEconomy;
import com.ultikits.ultitools.abstracts.data.BaseDataEntity;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.context.BeanRegistry;
import com.ultikits.ultitools.entities.WhereCondition;
import com.ultikits.ultitools.exceptions.DataAccessException;
import com.ultikits.ultitools.exceptions.ErrorCode;
import com.ultikits.ultitools.interfaces.DataOperator;
import com.ultikits.ultitools.interfaces.impl.data.json.JsonStore;
import com.ultikits.ultitools.interfaces.impl.logger.PluginLogger;
import com.ultikits.ultitools.manager.DataStoreManager;
import com.ultikits.ultitools.scheduling.Scheduler;
import com.ultikits.ultitools.scheduling.TaskContext;
import com.ultikits.ultitools.text.Messages;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockito.stubbing.Answer;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Collections against the framework's real SQLite and JSON storage; the clock is the test's. */
class WealthTaxTest extends LiveEconomy {
    private static final long DAY = TimeUnit.DAYS.toMillis(1);

    @Autowired private UltiEconomy module;
    @TempDir Path directory;

    private long now = 1_800_000_000_000L;

    enum Storage { SQLITE, JSON }

    /** One server: its own memory, on storage it may share with another {@code Server}. */
    private final class Server {
        final EconomyConfig config = new EconomyConfig();
        final UltiEconomy plugin = mock(UltiEconomy.class);
        final PluginLogger log = mock(PluginLogger.class);
        final TaskContext async = mock(TaskContext.class);
        final TaskContext global = mock(TaskContext.class);
        final Map<Class<?>, DataOperator<?>> tables;
        final WealthTaxService service;

        Server(Map<Class<?>, DataOperator<?>> tables) {
            this.tables = tables;
            when(plugin.getConfig(EconomyConfig.class)).thenReturn(config);
            tables.forEach((type, table) -> doAnswer(call -> table).when(plugin).getDataOperator(raw(type)));
            var currencies = mock(CurrencyManager.class);
            when(currencies.getPrimaryCurrencyId()).thenReturn("coins");
            when(plugin.getCurrencyManager()).thenReturn(currencies);
            when(plugin.getLogger()).thenReturn(log);
            for (var task : List.of(async, global)) {
                doAnswer(call -> {
                    call.<Runnable>getArgument(0).run();
                    return null;
                }).when(task).execute(any());
            }
            var scheduler = mock(Scheduler.class);
            when(scheduler.async()).thenReturn(async);
            when(scheduler.global()).thenReturn(global);
            var beans = mock(BeanRegistry.class);
            when(beans.getBean(Scheduler.class)).thenReturn(scheduler);
            when(plugin.getBeanRegistry()).thenReturn(beans);
            var messages = module.getBeanRegistry().getBean(Messages.class);
            service = new WealthTaxService(plugin, module.getBeanRegistry().getBean(EconomyService.class), messages);
            service.clock = () -> now;
        }

        void run(Object... online) {
            Map<String, Boolean> players = new HashMap<>();
            for (Object id : online) {
                players.put(id.toString(), false);
            }
            service.run(WealthTaxTerms.from(config), players);
        }

        void exempt(Object id) {
            service.run(WealthTaxTerms.from(config), Map.of(id.toString(), true));
        }

        <T extends BaseDataEntity<String>> DataOperator<T> table(Class<T> type) {
            @SuppressWarnings("unchecked")
            var table = (DataOperator<T>) tables.get(type);
            return table;
        }

        /** Replaces a table for this server only, before anything reads it. */
        <T extends BaseDataEntity<String>> DataOperator<T> watch(Class<T> type) {
            var watched = spy(table(type));
            tables.put(type, watched);
            return watched;
        }

        Server restarted() {
            return new Server(tables);
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Class<BaseDataEntity> raw(Class<?> type) {
        return (Class) type;
    }

    private static final List<Class<? extends BaseDataEntity<String>>> TABLES = List.of(PlayerAccountEntity.class,
            TreasuryEntity.class, WealthTaxStateEntity.class, WealthTaxPlayerEntity.class);

    private Map<Class<?>, DataOperator<?>> sqlite() {
        Map<Class<?>, DataOperator<?>> tables = new HashMap<>();
        TABLES.forEach(type -> tables.put(type, module.getDataOperator(raw(type))));
        return tables;
    }

    private Map<Class<?>, DataOperator<?>> json() {
        var scope = mock(com.ultikits.ultitools.manager.DataScope.class);
        when(scope.getDataFolder()).thenReturn(directory.toFile());
        // Keep this store out of the global registry.
        try (var ignored = mockStatic(DataStoreManager.class)) {
            var store = new JsonStore(directory.toString());
            Map<Class<?>, DataOperator<?>> tables = new HashMap<>();
            TABLES.forEach(type -> tables.put(type, store.getOperatorUnchecked(scope, raw(type))));
            return tables;
        }
    }

    /** The framework gives a test class one database. */
    @BeforeEach
    void emptyTables() {
        for (var type : TABLES) {
            for (var row : module.getDataOperator(type).getAll()) {
                module.getDataOperator(type).delById(row.getId());
            }
        }
    }

    private Server server() {
        return new Server(sqlite());
    }

    private UUID account(Server server, double cash, double bank) {
        UUID id = UUID.randomUUID();
        var row = new PlayerAccountEntity(id.toString(), "P" + id.toString().substring(0, 6), cash, bank);
        row.setId(PrimaryWalletMerge.createdAccountId(id.toString()));
        server.table(PlayerAccountEntity.class).insert(row);
        return id;
    }

    private PlayerAccountEntity wallet(Server server, UUID id) {
        return server.table(PlayerAccountEntity.class).getById(PrimaryWalletMerge.createdAccountId(id.toString()));
    }

    private void assertWallet(Server server, UUID id, double cash, double bank) {
        var row = wallet(server, id);
        assertThat(row.getCash()).as("cash").isEqualTo(cash);
        assertThat(row.getBank()).as("bank").isEqualTo(bank);
    }

    private double treasury(Server server) {
        return new TaxService(server.config, server.table(TreasuryEntity.class)).getTreasuryBalance("coins");
    }

    private void nextDay() {
        now += DAY;
    }

    @ParameterizedTest
    @CsvSource({"0, 0, 0", "8000, 0, 0", "10000, 0, 0", "10000.99, 0, 0", "10001, 0, 0.01", "50000, 0, 400",
            "0, 50000, 400", "100000, 0, 900", "100001, 0, 900.02", "1000, 199000, 2900", "-500, 20500, 100",
            "20500, -500, 100", "10123.456, 0, 1.23"})
    void eachRateAppliesOnlyWithinItsBracket(double cash, double bank, String tax) {
        assertThat(WealthTaxTerms.from(new EconomyConfig()).tax(cash, bank)).isEqualByComparingTo(tax);
    }

    @ParameterizedTest
    @EnumSource(Storage.class)
    void takesCashFirstThenBankAndPaysTheTreasury(Storage storage) {
        var server = new Server(storage == Storage.JSON ? json() : sqlite());
        UUID rich = account(server, 1000, 199000);
        UUID poor = account(server, 8000, 0);

        server.run(rich, poor);
        assertWallet(server, rich, 1000, 199000);
        nextDay();
        server.run(rich, poor);

        assertWallet(server, rich, 0, 197100);
        assertWallet(server, poor, 8000, 0);
        assertThat(treasury(server)).isEqualTo(2900);
        verify(server.log).info(contains("$2,900.00"));
    }

    /** Income and interest leave numbers such as 956.7399999999998 behind; the tax must not strand such a wallet. */
    @Test
    void aWalletWithABinaryTailIsTaxedAndCanStillMoveMoney() {
        var server = server();
        UUID rich = account(server, 956.7399999999998, 49043.270000000004);
        UUID other = account(server, 1956.7399999999998, 0);
        server.run(rich, other);
        nextDay();
        server.run(rich, other);

        // 1% of the 40000.01 above 10000
        assertWallet(server, rich, 556.7399999999998, 49043.270000000004);
        assertThat(treasury(server)).isEqualTo(400);
        var economy = module.getBeanRegistry().getBean(EconomyService.class);
        assertThat(economy.transfer(other, rich, 847)).as("pay the taxed player").isTrue();
        assertThat(economy.withdrawFromBank(rich, 101.05)).as("withdraw after the tax").isTrue();
        assertThat(economy.depositToBank(rich, 250.31)).as("deposit after the tax").isTrue();
        assertThat(economy.getCash(other)).isCloseTo(1109.74, within(1e-9));
        assertThat(economy.getCash(rich)).isCloseTo(1212.13, within(1e-9));
        assertThat(economy.getBank(rich)).isCloseTo(49192.53, within(1e-9));
    }

    @Test
    void theFirstCollectionComesOneIntervalAfterTheTaxIsEnabled() {
        var server = server();
        UUID id = account(server, 50000, 0);
        server.run(id);
        now += DAY - 1;
        server.run(id);
        assertWallet(server, id, 50000, 0);
        now += 1;
        server.run(id);
        assertWallet(server, id, 49600, 0);
    }

    @Test
    void aRestartNeitherRestartsTheIntervalNorCollectsAgain() {
        var server = server();
        UUID id = account(server, 50000, 0);
        server.run(id);
        now += DAY / 2;
        server = server.restarted();
        server.run(id);
        assertWallet(server, id, 50000, 0);
        now += DAY / 2;
        server = server.restarted();
        server.run(id);
        assertWallet(server, id, 49600, 0);
        server = server.restarted();
        server.run(id);
        assertWallet(server, id, 49600, 0);
    }

    @Test
    void severalMissedIntervalsAreCollectedOnce() {
        var server = server();
        UUID id = account(server, 50000, 0);
        server.run(id);
        now += 5 * DAY;
        server = server.restarted();
        server.run(id);
        server.run(id);
        assertWallet(server, id, 49600, 0);
        now += DAY - 1;
        server.run(id);
        assertWallet(server, id, 49600, 0);
    }

    @Test
    void offlinePlayersAreTaxedUntilTheyHaveBeenAwayTooLong() {
        var server = server();
        UUID id = account(server, 50000, 0);
        UUID neverSeen = account(server, 50000, 0);
        server.run(id);
        for (int day = 1; day <= 7; day++) {
            nextDay();
            server.run();
        }
        double afterSevenDays = wallet(server, id).getCash();
        assertThat(server.table(WealthTaxPlayerEntity.class).getById(id.toString()).getNoticeCount()).isEqualTo(7);
        nextDay();
        server.run();
        assertThat(wallet(server, id).getCash()).isEqualTo(afterSevenDays);
        assertWallet(server, neverSeen, 50000, 0);

        // Back online: taxed again at the next collection, once.
        nextDay();
        server.run(id);
        assertThat(wallet(server, id).getCash()).isLessThan(afterSevenDays).isGreaterThan(afterSevenDays - 400);
    }

    @Test
    void minusOneInactiveDaysTaxesEveryone() {
        var server = server();
        server.config.setWealthTaxInactiveDays(-1);
        UUID neverSeen = account(server, 50000, 0);
        server.run();
        nextDay();
        server.run();
        server = server.restarted();
        server.config.setWealthTaxInactiveDays(-1);
        server.run();
        assertWallet(server, neverSeen, 49600, 0);
    }

    @Test
    void theExemptionIsTheOneSeenWhenThePlayerWasLastOnline() {
        var server = server();
        UUID id = account(server, 50000, 0);
        server.exempt(id);
        nextDay();
        server.restarted().run();
        assertWallet(server, id, 50000, 0);
        // Online without the permission now, whatever was recorded.
        nextDay();
        server.run(id);
        assertWallet(server, id, 49600, 0);
        nextDay();
        server.exempt(id);
        assertWallet(server, id, 49600, 0);
    }

    @Test
    void twoServersOnOneDatabaseTaxEachPlayerOnce() {
        var tables = sqlite();
        var a = new Server(tables);
        var b = new Server(tables);
        UUID onA = account(a, 50000, 0);
        UUID onB = account(b, 50000, 0);
        a.run(onA);
        b.run(onB);
        nextDay();
        a.run(onA);
        b.run(onB);
        assertWallet(a, onA, 49600, 0);
        assertWallet(a, onB, 49600, 0);
        assertThat(treasury(a)).isEqualTo(800);
    }

    @Test
    void aServerDoesNotJoinACollectionThatIsStillRunning() {
        var tables = sqlite();
        var a = new Server(new HashMap<>(tables));
        UUID first = account(a, 50000, 0);
        UUID second = account(a, 50000, 0);
        a.run(first, second);
        nextDay();
        var b = new Server(tables);
        var accounts = a.watch(PlayerAccountEntity.class);
        var collecting = new Server(a.tables);
        var ran = new AtomicInteger();
        doAnswer(call -> {
            if (ran.getAndIncrement() == 0) {
                b.run();
                assertThat(treasury(b)).as("the other server collected nothing").isZero();
            }
            return call.callRealMethod();
        }).when(accounts).page(org.mockito.ArgumentMatchers.anyInt(), org.mockito.ArgumentMatchers.anyInt(),
                any(WhereCondition[].class));
        collecting.run(first, second);
        assertThat(ran.get()).isPositive();
        assertThat(treasury(b)).isEqualTo(800);
    }

    @Test
    void aCollectionCutShortIsFinishedWithoutTaxingAnyoneTwice() {
        var server = server();
        var ids = List.of(account(server, 50000, 0), account(server, 50000, 0), account(server, 50000, 0));
        server.run(ids.toArray());
        nextDay();
        // The server stops after the first player.
        var stopping = server.restarted();
        when(stopping.plugin.isUnloading()).thenAnswer(call -> treasury(stopping) >= 400);
        stopping.run(ids.toArray());
        assertThat(treasury(server)).isEqualTo(400);

        var restarted = server.restarted();
        restarted.run();
        assertThat(treasury(server)).as("another server may still be collecting").isEqualTo(400);
        now += TimeUnit.MINUTES.toMillis(3);
        restarted.run();
        assertThat(treasury(server)).isEqualTo(1200);
        ids.forEach(id -> assertWallet(restarted, id, 49600, 0));
        verify(restarted.log).info(contains("$1,200.00"));
        now += TimeUnit.MINUTES.toMillis(3);
        restarted.run();
        assertThat(treasury(server)).isEqualTo(1200);
    }

    @Test
    void aCollectionCutShortBeforeALongStopIsNotFollowedByASecondOne() {
        var server = server();
        var ids = List.of(account(server, 50000, 0), account(server, 50000, 0));
        server.config.setWealthTaxInactiveDays(-1);
        server.run(ids.toArray());
        nextDay();
        var stopping = server.restarted();
        when(stopping.plugin.isUnloading()).thenAnswer(call -> treasury(stopping) >= 400);
        stopping.run(ids.toArray());
        assertThat(treasury(server)).isEqualTo(400);

        now += 5 * DAY;
        var restarted = server.restarted();
        restarted.config.setWealthTaxInactiveDays(-1);
        restarted.run();
        restarted.run();
        now += TimeUnit.MINUTES.toMillis(3);
        restarted.run();
        assertThat(treasury(server)).as("each player once after the stop").isEqualTo(400 + 400 + 396);
    }

    @ParameterizedTest
    @EnumSource(Storage.class)
    void aTreasuryFailureLeavesTheWalletAndTheRecordUnchanged(Storage storage) {
        var server = new Server(storage == Storage.JSON ? json() : sqlite());
        UUID id = account(server, 50000, 0);
        server.run(id);
        nextDay();
        var treasury = server.watch(TreasuryEntity.class);
        doAnswer(refuse()).when(treasury).updateIf(any(), any(WhereCondition[].class));
        var failing = server.restarted();
        failing.run(id);

        assertWallet(server, id, 50000, 0);
        assertThat(server.table(WealthTaxPlayerEntity.class).getById(id.toString()).getNoticeCount()).isZero();
        assertThat(server.table(WealthTaxPlayerEntity.class).getById(id.toString()).getTaxedCycle()).isZero();
        verify(failing.log).error(contains("storage is down"));
        verify(treasury, times(3)).updateIf(any(), any(WhereCondition[].class));
    }

    @Test
    void aFailedAttemptIsRetriedAndTaxesOnce() {
        var server = server();
        UUID id = account(server, 50000, 0);
        server.run(id);
        nextDay();
        var treasury = server.watch(TreasuryEntity.class);
        var calls = new AtomicInteger();
        doAnswer(call -> calls.getAndIncrement() == 0 ? refuse().answer(call) : call.callRealMethod())
                .when(treasury).updateIf(any(), any(WhereCondition[].class));
        var retrying = server.restarted();
        retrying.run(id);
        assertWallet(server, id, 49600, 0);
        assertThat(treasury(server)).isEqualTo(400);
        verify(retrying.log, never()).error(anyString());
    }

    @Test
    void aPaymentMadeMeanwhileIsKeptAndTheTaxFollowsTheNewBalance() {
        var server = server();
        UUID id = account(server, 50000, 0);
        server.run(id);
        nextDay();
        var accounts = server.watch(PlayerAccountEntity.class);
        var plain = module.getDataOperator(PlayerAccountEntity.class);
        var racing = server.restarted();
        var paid = new AtomicInteger();
        // After the scan, before this player's own transaction: the player spends 30000.
        when(racing.plugin.isUnloading()).thenAnswer(call -> {
            var row = plain.getById(PrimaryWalletMerge.createdAccountId(id.toString()));
            if (org.mockito.Mockito.mockingDetails(accounts).getInvocations().stream()
                    .anyMatch(i -> i.getMethod().getName().equals("page")) && paid.getAndIncrement() == 0) {
                row.setCash(row.getCash() - 30000);
                plain.update(row);
            }
            return false;
        });
        racing.run(id);
        assertThat(paid.get()).isPositive();
        assertWallet(server, id, 19900, 0);
        assertThat(treasury(server)).isEqualTo(100);
    }

    @Test
    void anUnusableSettingCollectsNothing() {
        var config = new EconomyConfig();
        assertThat(WealthTaxTerms.from(config)).isNotNull();
        config.setWealthTaxInterval(24);
        assertThat(WealthTaxTerms.from(config)).as("an interval typed in hours").isNull();
        config.setWealthTaxInterval(60);
        config.setWealthTaxInactiveDays(0);
        assertThat(WealthTaxTerms.from(config)).isNull();
        config.setWealthTaxInactiveDays(1);
        assertThat(WealthTaxTerms.from(config)).isNotNull();
        for (Object wrong : new Object[]{null, 5, List.of(), List.of(5), List.of(Map.of("above", 1)),
                List.of(Map.of("above", "1", "rate", 0.1)), List.of(Map.of("above", 1, "rate", "10%")),
                List.of(Map.of("above", 1, "rate", 1.5)), List.of(Map.of("above", -1, "rate", 0.1)),
                List.of(Map.of("above", 1, "rate", Double.NaN)), List.of(Map.of("above", Double.NaN, "rate", 0.1)),
                List.of(Map.of("above", Double.POSITIVE_INFINITY, "rate", 0.1)),
                List.of(Map.of("above", 1, "rate", 0.1, "rat", 0.2)),
                List.of(Map.of("above", 5, "rate", 0.1), Map.of("above", 5, "rate", 0.2))}) {
            config.setWealthTaxBrackets(wrong);
            assertThat(WealthTaxTerms.from(config)).as(String.valueOf(wrong)).isNull();
        }
    }

    @Test
    void anOnlinePlayerIsToldOnceWhatWasTakenFromCashAndBank(ServerMock bukkit) {
        var server = server();
        PlayerMock player = bukkit.addPlayer();
        setWallet(server, player, 1000, 199000);
        server.run(player.getUniqueId());
        nextDay();
        drain(player);
        server.run(player.getUniqueId());
        assertThat(drain(player)).as("told by the next check").isEmpty();
        server.run(player.getUniqueId());
        assertThat(drain(player)).containsExactly("Wealth tax collected: $2,900.00 (cash $1,000.00, bank $1,900.00)");
        server.run(player.getUniqueId());
        server.service.joined(player);
        assertThat(drain(player)).isEmpty();
    }

    @Test
    void aReturningPlayerIsToldTheTotalOnce(ServerMock bukkit) {
        var server = server();
        PlayerMock player = bukkit.addPlayer();
        setWallet(server, player, 1000, 199000);
        server.run(player.getUniqueId());
        server.service.left(player);
        for (int day = 0; day < 3; day++) {
            nextDay();
            server.run();
        }
        drain(player);
        server = server.restarted();
        server.service.joined(player);
        assertThat(drain(player)).containsExactly(
                "While you were away, wealth tax was collected 3 time(s): $8,527.16 in total");
        server.service.joined(player);
        assertThat(drain(player)).isEmpty();
    }

    @Test
    void aPlayerOnAnotherServerIsToldThere(ServerMock bukkit) {
        var tables = sqlite();
        var collecting = new Server(tables);
        var other = new Server(tables);
        PlayerMock player = bukkit.addPlayer();
        setWallet(collecting, player, 50000, 0);
        collecting.run();
        other.run(player.getUniqueId());
        drain(player);
        nextDay();
        collecting.run();
        assertThat(drain(player)).isEmpty();
        other.run(player.getUniqueId());
        assertThat(drain(player)).containsExactly("Wealth tax collected: $400.00 (cash $400.00, bank $0.00)");
    }

    @Test
    void aNoticeThatCouldNotBeShownIsKept(ServerMock bukkit) {
        var server = server();
        UUID gone = account(server, 50000, 0);
        server.run(gone);
        nextDay();
        server.run(gone);
        // Still in this check's list of online players, but already off the server.
        server.run(gone);
        var row = server.table(WealthTaxPlayerEntity.class).getById(gone.toString());
        assertThat(row.getNoticeCount()).isEqualTo(1);
        assertThat(row.getNoticeCash()).isEqualTo(400);
    }

    @Test
    void aPlayerWhoJoinedDuringTheCollectionIsToldAtTheNextCheck(ServerMock bukkit) {
        var server = server();
        PlayerMock player = bukkit.addPlayer();
        setWallet(server, player, 50000, 0);
        server.run(player.getUniqueId());
        drain(player);
        nextDay();
        // Not yet online when the collection began.
        server.run();
        assertThat(drain(player)).isEmpty();
        server.run(player.getUniqueId());
        assertThat(drain(player)).containsExactly("Wealth tax collected: $400.00 (cash $400.00, bank $0.00)");
        server.run(player.getUniqueId());
        assertThat(drain(player)).isEmpty();
    }

    @Test
    void aNoticeIsKeptWhenTheModuleIsUnloading(ServerMock bukkit) {
        var server = server();
        PlayerMock player = bukkit.addPlayer();
        setWallet(server, player, 50000, 0);
        server.run(player.getUniqueId());
        server.service.left(player);
        nextDay();
        server.run();
        drain(player);

        var refusing = server.restarted();
        doThrow(new RejectedExecutionException("unloading")).when(refusing.global).execute(any());
        refusing.service.joined(player);
        var unloading = server.restarted();
        when(unloading.plugin.isUnloading()).thenReturn(true);
        unloading.service.joined(player);
        assertThat(drain(player)).isEmpty();

        server.restarted().service.joined(player);
        assertThat(drain(player)).containsExactly(
                "While you were away, wealth tax was collected 1 time(s): $400.00 in total");
    }

    @Test
    void leavingRecordsTheTimeAndThePermission(ServerMock bukkit) {
        var server = server();
        PlayerMock player = bukkit.addPlayer();
        server.service.left(player);
        assertThat(server.table(WealthTaxPlayerEntity.class).getAll()).as("the tax is off").isEmpty();

        server.config.setWealthTaxEnabled(true);
        player.addAttachment(org.mockbukkit.mockbukkit.MockBukkit.createMockPlugin(), "ultieconomy.wealthtax.exempt", true);
        server.service.left(player);
        var row = server.table(WealthTaxPlayerEntity.class).getById(player.getUniqueId().toString());
        assertThat(row.getLastSeen()).isEqualTo(now);
        assertThat(row.isExempt()).isTrue();
    }

    @Test
    void theScheduledCheckNeedsBothSwitchesAndUsableSettings() {
        var server = server();
        var states = server.table(WealthTaxStateEntity.class);
        server.service.check();
        assertThat(states.getAll()).as("off by default").isEmpty();
        server.config.setWealthTaxEnabled(true);
        server.config.setTaxEnabled(false);
        server.service.check();
        assertThat(states.getAll()).as("tax.enabled is the master switch").isEmpty();
        server.config.setTaxEnabled(true);
        server.config.setWealthTaxInterval(24);
        server.service.check();
        assertThat(states.getAll()).as("unusable interval").isEmpty();
        server.config.setWealthTaxInterval(60);
        server.service.check();
        assertThat(states.getAll()).hasSize(1);
    }

    @Test
    void aStorageFailureIsLoggedAndTheNextCheckGoesOn() {
        var server = server();
        var states = server.watch(WealthTaxStateEntity.class);
        doAnswer(refuse()).when(states).getById(any());
        var failing = server.restarted();
        failing.config.setWealthTaxEnabled(true);
        failing.service.check();
        failing.service.check();
        verify(failing.log, times(2)).error(contains("storage is down"));
    }

    private void setWallet(Server server, PlayerMock player, double cash, double bank) {
        var accounts = server.table(PlayerAccountEntity.class);
        var row = accounts.query().where("uuid").eq(player.getUniqueId().toString()).first();
        row.setCash(cash);
        row.setBank(bank);
        accounts.updateCounted(row);
    }

    private static List<String> drain(PlayerMock player) {
        var lines = new java.util.ArrayList<String>();
        for (var line = player.nextComponentMessage(); line != null; line = player.nextComponentMessage()) {
            lines.add(PlainTextComponentSerializer.plainText().serialize(line));
        }
        return lines;
    }

    private static Answer<Object> refuse() {
        return call -> {
            throw new DataAccessException(ErrorCode.TRANSACTION_FAILED, "storage is down");
        };
    }
}
