package com.ultikits.plugins.economy.commands;

import com.ultikits.plugins.economy.UltiEconomy;
import com.ultikits.plugins.economy.config.EconomyConfig;
import com.ultikits.plugins.economy.service.EconomyService;
import com.ultikits.ultitools.UltiTools;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import com.ultikits.ultitools.testkit.config.ConfigOverride;
import com.ultikits.ultitools.testkit.text.MessageAssertions;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.ultitools.text.Messages;
import fixture.economy.vault.VaultPresenceFixture;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.OfflinePlayerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mockStatic;

/** /eco for a name the server has not cached: looked up off the server thread, in order (UltiKits/UltiEconomy#129). */
@UltiToolsTest(value = {VaultPresenceFixture.class, UltiEconomy.class}, config = {
        @ConfigOverride(module = UltiEconomy.class, entity = EconomyConfig.class, key = "tax.enabled", value = "false"),
        @ConfigOverride(module = UltiEconomy.class, file = "config/currencies.yml", key = "currencies",
                value = "{coins: {display-name: Coins, primary: true}, gems: {display-name: Gems, symbol: G}}")
})
class EcoUncachedPlayerTest {
    @Autowired private UltiEconomy module;
    @Autowired private EconomyService economy;

    private Messages messages;
    private PlayerMock sender;
    private UUID ghost;
    private final List<String> log = new ArrayList<>();
    private final Handler handler = new Handler() {
        @Override public void publish(LogRecord line) {
            if (line.getLevel() == Level.SEVERE) log.add(line.getMessage());
        }
        @Override public void flush() { }
        @Override public void close() { }
    };

    @AfterEach
    void removeHandler() {
        UltiTools.getInstance().getLogger().removeHandler(handler);
    }

    @BeforeEach
    void setUp(ServerMock server) {
        UltiTools.getInstance().getLogger().addHandler(handler);
        messages = module.getBeanRegistry().getBean(Messages.class);
        ghost = visitedLongAgo(server, "Ghost");
        sender = server.addPlayer("Operator");
        sender.setOp(true);
        while (sender.nextComponentMessage() != null) {
        }
    }

    /** A player with an account whom the server no longer has in its name cache. */
    private UUID visitedLongAgo(ServerMock server, String name) {
        var id = UUID.nameUUIDFromBytes(("OfflinePlayer:" + name).getBytes(StandardCharsets.UTF_8));
        var player = new PlayerMock(server, name, id);
        server.addPlayer(player);
        assertThat(economy.setCash(id, 1000)).isTrue();
        assertThat(economy.setCash(id, 100, "gems")).isTrue();
        player.disconnect();
        server.getPlayerList().clearOfflinePlayers();
        assertThat(Bukkit.getOfflinePlayerIfCached(name)).isNull();
        return id;
    }

    @Test
    void theServerThreadDoesNotLookTheNameUp(ServerMock server) {
        dispatch(server, "give Ghost 100");
        assertThat(economy.getCash(ghost)).isEqualTo(1000);
        assertThat(sender.nextComponentMessage()).isNull();

        until(server, () -> economy.getCash(ghost) == 1100);
        reply("economy.admin.gave", Arg.string("player", "Ghost"), Arg.component("amount", Component.text("$100.00")));
    }

    /** In offline mode names differing in letter case are different players; the server's cache ignores the case. */
    @Test
    void anotherSpellingInTheCacheIsNotPaidInOfflineMode(ServerMock server) {
        server.setOnlineMode(false);
        server.getPlayerList().addOfflinePlayer(new OfflinePlayerMock(ghost, "Ghost"));
        // MockBukkit's cache compares the exact name; the real server's does not.
        try (var bukkit = mockStatic(Bukkit.class, CALLS_REAL_METHODS)) {
            bukkit.when(() -> Bukkit.getOfflinePlayerIfCached("GHOST")).thenReturn(new OfflinePlayerMock(ghost, "Ghost"));
            dispatch(server, "give GHOST 100");
        }
        dispatch(server, "give Ghost 5");

        until(server, () -> economy.getCash(ghost) == 1005);
        new MessageAssertions(messages).assertMessage(sender, messages.key("economy.error.player_not_found"));
        reply("economy.admin.gave", Arg.string("player", "Ghost"), Arg.component("amount", Component.text("$5.00")));
    }

    @Test
    void cachedPlayersAreServedAtOnce(ServerMock server) {
        server.getPlayerList().addOfflinePlayer(new OfflinePlayerMock(ghost, "Ghost"));
        dispatch(server, "give Ghost 5");
        dispatch(server, "give Ghost 6");
        assertThat(economy.getCash(ghost)).isEqualTo(1011);
    }

    @Test
    void giveSetAndTakeForOnePlayerKeepTheirOrder(ServerMock server) {
        dispatch(server, "give Ghost 500");
        dispatch(server, "set Ghost 200");
        dispatch(server, "take Ghost 50");
        dispatch(server, "give Ghost 11 gems");

        until(server, () -> economy.getCash(ghost, "gems") == 111);
        assertThat(economy.getCash(ghost)).isEqualTo(150);
    }

    @Test
    void aCommandDoesNotOvertakeOneStillWaitingForTheSamePlayer(ServerMock server) {
        dispatch(server, "set Ghost 200");
        // The player comes back, so the name is known now while the first command is still waiting.
        server.addPlayer(new PlayerMock(server, "Ghost", ghost));
        dispatch(server, "give Ghost 100");
        assertThat(economy.getCash(ghost)).isEqualTo(1000);

        until(server, () -> economy.getCash(ghost) == 300);
    }

    @Test
    void knownPlayersAreServedAtOnceWhileAnotherNameIsLookedUp(ServerMock server) {
        dispatch(server, "give Ghost 100");
        var known = server.addPlayer("Known");
        assertThat(economy.setCash(known.getUniqueId(), 0)).isTrue();
        dispatch(server, "give Known 5");
        dispatch(server, "give Known 6");
        assertThat(economy.getCash(known.getUniqueId())).isEqualTo(11);

        until(server, () -> economy.getCash(ghost) == 1100);
    }

    @ParameterizedTest
    @ValueSource(strings = {"give Nobody 100", "take Nobody 100", "set Nobody 100", "check Nobody",
            "give Nobody 100 gems", "take Nobody 100 gems", "set Nobody 100 gems", "check Nobody gems"})
    void aNameNobodyPlayedUnderIsRefused(String command, ServerMock server) {
        dispatch(server, command);
        awaitMessage(server, sender);
        reply("economy.error.player_not_found");
        assertThat(economy.getCash(ghost)).isEqualTo(1000);
    }

    @Test
    void aBlankNameIsRefused(ServerMock server) {
        dispatch(server, "give \"\" 100");
        reply("economy.error.player_not_found");
    }

    @Test
    void commandsWaitingWhenTheirSenderLeavesAreLoggedNotRun(ServerMock server) {
        dispatch(server, "give Ghost 100 gems");
        sender.setOp(false);
        sender.disconnect();
        until(server, () -> !log.isEmpty());

        assertThat(economy.getCash(ghost, "gems")).isEqualTo(100);
        assertThat(log).singleElement().asString().contains("from Operator was not carried out",
                "/eco give Ghost 100 gems", "the sender left");
    }

    /** The first two names are looked up while the directory is down; the third is not. */
    @Test
    void aFailedLookupChangesNothingAndTheNextCommandStillRuns(ServerMock server) {
        var answers = new ArrayDeque<Supplier<OfflinePlayer>>();
        answers.add(() -> {
            throw new IllegalStateException("directory unreachable");
        });
        answers.add(() -> null);
        answers.add(() -> Bukkit.getOfflinePlayer("Ghost"));
        var lookup = new PlayerLookup(module, messages, name -> answers.remove().get());
        for (var amount : List.of(1, 20, 300)) {
            lookup.run(sender, "Ghost", "/eco give Ghost " + amount,
                    player -> economy.addCash(player.getUniqueId(), amount));
        }

        until(server, () -> economy.getCash(ghost) != 1000);
        assertThat(economy.getCash(ghost)).isEqualTo(1300);
        new MessageAssertions(messages).assertMessage(sender, messages.key("economy.error.player_lookup_failed"));
        reply("economy.error.player_lookup_failed");
        assertThat(log).hasSize(2).allMatch(line -> line.contains("could not be looked up"));
        assertThat(log.get(0)).contains("/eco give Ghost 1.");
        assertThat(log.get(1)).contains("/eco give Ghost 20.");
    }

    @Test
    void anErrorAfterTheLookupIsReportedAsUnknownAndTheNextCommandStillRuns(ServerMock server) {
        var lookup = new PlayerLookup(module, messages, Bukkit::getOfflinePlayer);
        lookup.run(sender, "Ghost", "/eco give Ghost 1", player -> {
            throw new IllegalStateException("storage");
        });
        lookup.run(sender, "Ghost", "/eco give Ghost 20", player -> economy.addCash(player.getUniqueId(), 20));

        until(server, () -> economy.getCash(ghost) == 1020);
        reply("economy.error.operation_failed");
        assertThat(log).singleElement().asString().contains("/eco give Ghost 1.", "it is unknown whether");
    }

    /** The console and a shop plugin send payouts one after another within one tick. */
    @Test
    void twoPayoutsFromTheConsoleInOneTickAreBothMade(ServerMock server) {
        server.dispatchCommand(server.getConsoleSender(), "eco give Ghost 100");
        server.dispatchCommand(server.getConsoleSender(), "eco give Ghost 100");
        until(server, () -> economy.getCash(ghost) == 1200);
        assertThat(log).isEmpty();
    }

    private void dispatch(ServerMock server, String arguments) {
        assertThat(server.dispatchCommand(sender, "eco " + arguments)).isTrue();
    }

    private void reply(String key, Arg... arguments) {
        new MessageAssertions(messages).assertMessage(sender, messages.key(key), arguments);
        assertThat(sender.nextComponentMessage()).isNull();
    }

    /** Waits for the next message to {@code player} and leaves it to be read. */
    static void awaitMessage(ServerMock server, PlayerMock player) {
        var received = new ArrayList<Component>();
        until(server, () -> {
            var message = player.nextComponentMessage();
            return message != null && received.add(message);
        });
        assertThat(player.nextComponentMessage()).isNull();
        player.sendMessage(received.getFirst());
    }

    static void until(ServerMock server, BooleanSupplier done) {
        long deadline = System.nanoTime() + 5_000_000_000L;
        while (!done.getAsBoolean()) {
            assertThat(System.nanoTime()).as("still waiting after five seconds").isLessThan(deadline);
            server.getScheduler().performOneTick();
            java.util.concurrent.locks.LockSupport.parkNanos(1_000_000);
        }
        server.getScheduler().performTicks(3);
    }
}
