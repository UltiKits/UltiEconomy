package com.ultikits.plugins.economy.service;

import com.ultikits.plugins.economy.UltiEconomy;
import com.ultikits.plugins.economy.config.EconomyConfig;
import com.ultikits.plugins.economy.entity.WealthTaxPlayerEntity;
import com.ultikits.plugins.economy.entity.WealthTaxStateEntity;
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
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.LockSupport;
import java.util.function.BooleanSupplier;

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
        UUID uuid = player.getUniqueId();
        assertThat(economy.setCash(uuid, 1000)).isTrue();
        assertThat(economy.setBank(uuid, 199000)).isTrue();
        drain(player);

        server.getScheduler().performTicks(600);
        until(server, () -> module.getDataOperator(WealthTaxStateEntity.class).getById("wealth-tax") != null);
        assertThat(economy.getTotalWealth(uuid)).isEqualTo(200000);

        now.addAndGet(60_000);
        server.getScheduler().performTicks(600);
        var told = new ArrayList<String>();
        until(server, () -> told.addAll(drain(player)));
        assertThat(told).containsExactly("Wealth tax collected: $2,900.00 (cash $1,000.00, bank $1,900.00)");
        assertThat(economy.getCash(uuid)).isZero();
        assertThat(economy.getBank(uuid)).isEqualTo(197100);

        now.addAndGet(30_000);
        player.disconnect();
        until(server, () -> module.getDataOperator(WealthTaxPlayerEntity.class).getById(uuid.toString())
                .getLastSeen() == now.get());

        now.addAndGet(60_000);
        server.getScheduler().performTicks(600);
        until(server, () -> economy.getBank(uuid) == 194258);
        player.reconnect();
        until(server, () -> drain(player)
                .contains("While you were away, wealth tax was collected 1 time(s): $2,842.00 in total"));
    }

    /**
     * Ticks until the outcome is there. The list of active workers cannot say when work is done: MockBukkit
     * adds a worker only once its thread runs, so the list is also empty just after the work was handed over.
     */
    private static void until(ServerMock server, BooleanSupplier outcome) {
        long deadline = System.nanoTime() + 10_000_000_000L;
        while (!outcome.getAsBoolean()) {
            assertThat(System.nanoTime()).as("the outcome is there within ten seconds").isLessThan(deadline);
            server.getScheduler().performOneTick();
            LockSupport.parkNanos(1_000_000);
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
