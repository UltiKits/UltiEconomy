package com.ultikits.plugins.economy.commands;

import com.ultikits.plugins.economy.UltiEconomy;
import com.ultikits.plugins.economy.config.EconomyConfig;
import com.ultikits.plugins.economy.service.EconomyService;
import com.ultikits.ultitools.UltiTools;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import com.ultikits.ultitools.testkit.config.ConfigOverride;
import fixture.economy.vault.VaultPresenceFixture;
import org.bukkit.Bukkit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;

import static org.assertj.core.api.Assertions.assertThat;

/** Unloading the module while /eco still waits for a player's name. The only test here, as it leaves no commands. */
@UltiToolsTest(value = {VaultPresenceFixture.class, UltiEconomy.class}, config = {
        @ConfigOverride(module = UltiEconomy.class, entity = EconomyConfig.class, key = "tax.enabled", value = "false"),
        @ConfigOverride(module = UltiEconomy.class, file = "config/currencies.yml", key = "currencies",
                value = "{coins: {display-name: Coins, primary: true}, gems: {display-name: Gems, symbol: G}}")
})
class EcoUnloadTest {
    @Autowired private UltiEconomy module;
    @Autowired private EconomyService economy;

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
    void commandsWaitingAtUnloadAreLoggedNotRun(ServerMock server) throws Exception {
        dispatch(server, "give Ghost 100");
        dispatch(server, "take Ghost 50 gems");
        dispatch(server, "set Other 7");
        module.unregisterSelf();
        // Long enough for all three lookups; without the unload they are done within a few ticks.
        for (int tick = 0; tick < 40; tick++) {
            server.getScheduler().performOneTick();
            Thread.sleep(5);
        }

        assertThat(economy.getCash(ghost)).isEqualTo(1000);
        assertThat(economy.getCash(ghost, "gems")).isEqualTo(100);
        assertThat(sender.nextComponentMessage()).isNull();
        assertThat(log).hasSize(3).allMatch(line -> line.contains("UltiEconomy was unloaded or the server stopped"));
        assertThat(log.get(0)).contains("/eco give Ghost 100 coins.");
        assertThat(log.get(1)).contains("/eco take Ghost 50 gems.");
        assertThat(log.get(2)).contains("/eco set Other 7 coins.");
    }

    private void dispatch(ServerMock server, String arguments) {
        assertThat(server.dispatchCommand(sender, "eco " + arguments)).isTrue();
    }
}
