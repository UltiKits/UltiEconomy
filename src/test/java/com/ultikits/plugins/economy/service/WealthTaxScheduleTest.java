package com.ultikits.plugins.economy.service;

import com.ultikits.plugins.economy.UltiEconomy;
import com.ultikits.plugins.economy.config.EconomyConfig;
import com.ultikits.plugins.economy.entity.WealthTaxPlayerEntity;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.testkit.config.ConfigOverride;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import fixture.economy.vault.VaultPresenceFixture;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;

/** The loaded module: its schedule, its listener, its configuration file and a player's chat. */
@UltiToolsTest(value = {VaultPresenceFixture.class, UltiEconomy.class}, config = {
        @ConfigOverride(module = UltiEconomy.class, entity = EconomyConfig.class, key = "wealth-tax.enabled", value = "true"),
        @ConfigOverride(module = UltiEconomy.class, entity = EconomyConfig.class, key = "wealth-tax.interval", value = "60")
})
class WealthTaxScheduleTest {
    @Autowired private UltiEconomy module;
    @Autowired private EconomyService economy;
    @Autowired private WealthTaxService wealthTax;

    @Test
    void collectsFromAPlayerOnlineAndAwayAndTellsThemBothTimes(ServerMock server) {
        var now = new AtomicLong(1_800_000_000_000L);
        wealthTax.clock = now::get;
        PlayerMock player = server.addPlayer();
        assertThat(economy.setCash(player.getUniqueId(), 1000)).isTrue();
        assertThat(economy.setBank(player.getUniqueId(), 199000)).isTrue();
        drain(player);

        ticks(server, 600);
        assertThat(economy.getTotalWealth(player.getUniqueId())).isEqualTo(200000);
        now.addAndGet(60_000);
        ticks(server, 600);
        assertThat(economy.getCash(player.getUniqueId())).isZero();
        assertThat(economy.getBank(player.getUniqueId())).isEqualTo(197100);
        assertThat(drain(player)).containsExactly("Wealth tax collected: $2,900.00 (cash $1,000.00, bank $1,900.00)");

        now.addAndGet(30_000);
        player.disconnect();
        ticks(server, 2);
        assertThat(module.getDataOperator(WealthTaxPlayerEntity.class).getById(player.getUniqueId().toString()).getLastSeen())
                .isEqualTo(now.get());
        now.addAndGet(60_000);
        ticks(server, 600);
        assertThat(economy.getBank(player.getUniqueId())).isEqualTo(194258);
        player.reconnect();
        ticks(server, 3);
        assertThat(drain(player)).contains("While you were away, wealth tax was collected 1 time(s): $2,842.00 in total");
    }

    private static void ticks(ServerMock server, int count) {
        for (int i = 0; i < count; i++) {
            server.getScheduler().performOneTick();
            if (i % 100 == 0 || i > count - 3) {
                idle(server);
            }
        }
        // A finished worker leaves its messages to the server thread.
        server.getScheduler().performOneTick();
        idle(server);
        server.getScheduler().performOneTick();
    }

    private static void idle(ServerMock server) {
        long deadline = System.nanoTime() + 5_000_000_000L;
        while (!server.getScheduler().getActiveWorkers().isEmpty()) {
            assertThat(System.nanoTime()).as("scheduled work finished within five seconds").isLessThan(deadline);
            java.util.concurrent.locks.LockSupport.parkNanos(1_000_000);
        }
    }

    private static List<String> drain(PlayerMock player) {
        var lines = new ArrayList<String>();
        for (var line = player.nextComponentMessage(); line != null; line = player.nextComponentMessage()) {
            lines.add(PlainTextComponentSerializer.plainText().serialize(line));
        }
        return lines;
    }
}
