package com.ultikits.plugins.economy;

import com.ultikits.plugins.economy.config.EconomyConfig;
import com.ultikits.plugins.economy.service.EconomyService;
import com.ultikits.plugins.economy.vault.VaultEconomyProvider;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import fixture.economy.vault.VaultPresenceFixture;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.plugin.ServicePriority;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.ServerMock;

import static org.assertj.core.api.Assertions.assertThat;

@UltiToolsTest({VaultPresenceFixture.class, UltiEconomy.class})
class UltiEconomyLifecycleTest {
    @Autowired private UltiEconomy module;
    @Autowired private EconomyService economy;

    @Test
    void unloadingRemovesOnlyTheProviderThatActuallyRegistered(ServerMock server) {
        var vault = server.getPluginManager().getPlugin("Vault");
        var services = server.getServicesManager();
        var active = services.load(Economy.class);
        assertThat(active).isInstanceOf(VaultEconomyProvider.class);
        var otherProvider = new VaultEconomyProvider(economy, module.getConfig(EconomyConfig.class), module);
        services.register(Economy.class, otherProvider, vault, ServicePriority.Low);

        new UltiEconomy().onUnregister();
        assertThat(services.load(Economy.class)).isSameAs(active);
        assertThat(services.getRegistrations(Economy.class)).hasSize(2);

        UltiEconomy.getPluginManager().unregister(module);
        assertThat(services.load(Economy.class)).isSameAs(otherProvider);
        assertThat(services.getRegistrations(Economy.class)).hasSize(1);
    }
}
