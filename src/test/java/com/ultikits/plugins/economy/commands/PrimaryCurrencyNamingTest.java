package com.ultikits.plugins.economy.commands;

import com.ultikits.plugins.economy.UltiEconomy;
import com.ultikits.plugins.economy.config.EconomyConfig;
import com.ultikits.plugins.economy.config.StartupWarnings;
import com.ultikits.plugins.economy.service.CurrencyManager;
import com.ultikits.plugins.economy.service.EconomyService;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.interfaces.impl.logger.PluginLogger;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import com.ultikits.ultitools.testkit.config.ConfigOverride;
import com.ultikits.ultitools.testkit.text.MessageAssertions;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.ultitools.text.Messages;
import fixture.economy.vault.VaultPresenceFixture;
import net.kyori.adventure.text.Component;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.ServerMock;

import java.io.File;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.assertj.core.api.Assertions.assertThat;

@UltiToolsTest(value = {VaultPresenceFixture.class, UltiEconomy.class}, config = {
        @ConfigOverride(module = UltiEconomy.class, entity = EconomyConfig.class, key = "currency-name", value = "Gold"),
        @ConfigOverride(module = UltiEconomy.class, entity = EconomyConfig.class, key = "currency-symbol", value = "'G$'"),
        @ConfigOverride(module = UltiEconomy.class, file = "config/currencies.yml", key = "currencies",
                value = "{coins: {display-name: Coins, symbol: '$', primary: true}, gems: {display-name: Gems, symbol: G}}")
})
class PrimaryCurrencyNamingTest {
    @Autowired private UltiEconomy module;
    @Autowired private EconomyService economy;

    @Test
    void vaultTreasuryAndCurrencyFormattingUseTheConfigName(ServerMock server) {
        var currencies = module.getCurrencyManager();
        assertThat(currencies.getPrimaryCurrency().getDisplayName()).isEqualTo("Gold");
        assertThat(currencies.getPrimaryCurrency().getSymbol()).isEqualTo("G$");
        assertThat(server.getServicesManager().load(Economy.class).currencyNamePlural()).isEqualTo("Gold");
        assertThat(economy.formatAmount(10, "coins")).isEqualTo("G$10.00");

        var player = server.addPlayer();
        player.setOp(true);
        while (player.nextComponentMessage() != null) {
        }
        assertThat(server.dispatchCommand(player, "eco treasury")).isTrue();
        var messages = module.getBeanRegistry().getBean(Messages.class);
        var assertion = new MessageAssertions(messages);
        assertion.assertMessage(player, messages.key("economy.treasury.balance"),
                Arg.component("currency", Component.text("Gold")), Arg.component("amount", Component.text("G$0.00")));
        assertion.assertMessage(player, messages.key("economy.treasury.balance"),
                Arg.component("currency", Component.text("Gems")), Arg.component("amount", Component.text("G0.00")));
        assertThat(player.nextComponentMessage()).isNull();
    }

    @Test
    void laterConfigReloadIsFollowedWithoutRestart(ServerMock server) throws Exception {
        var currencies = module.getCurrencyManager();
        var path = new File(module.getResourceFolderPath(), "config/config.yml");
        var config = YamlConfiguration.loadConfiguration(path);
        config.set("currency-name", "Crowns");
        config.save(path);
        try {
            assertThat(server.dispatchCommand(server.getConsoleSender(), "ul reload UltiTools-Economy")).isTrue();
            assertThat(currencies.getCurrency("coins").getDisplayName()).isEqualTo("Crowns");
            assertThat(currencies.resolve("coins").getDisplayName()).isEqualTo("Crowns");
            assertThat(currencies.getAllCurrencies()).anySatisfy(def -> assertThat(def.getDisplayName()).isEqualTo("Crowns"));
            assertThat(currencies.getCurrency("gems").getDisplayName()).isEqualTo("Gems");
        } finally {
            config.set("currency-name", "Gold");
            config.save(path);
            assertThat(server.dispatchCommand(server.getConsoleSender(), "ul reload UltiTools-Economy")).isTrue();
        }
    }

    @Test
    void warnsWhenThePrimaryEntryHasACustomConflictingNameOrSymbol() {
        var warnings = warnings("Gold", "Bullion", "B");
        assertThat(warnings).anySatisfy(line -> assertThat(line).contains("display-name", "Bullion", "currency-name", "Gold"));
        assertThat(warnings).anySatisfy(line -> assertThat(line).contains("symbol", "B", "currency-symbol", "$"));
    }

    @Test
    void aShippedNameInAnotherLocaleDoesNotCauseAWarning() {
        assertThat(warnings("金币", "Coins", "$")).noneMatch(line -> line.contains("display-name") || line.contains("symbol"));
    }

    private List<String> warnings(String configuredName, String legacyName, String legacySymbol) {
        var config = new EconomyConfig();
        config.setCurrencyName(configuredName);
        var yaml = YamlConfiguration.loadConfiguration(new StringReader(
                "currencies:\n  coins: {primary: true, display-name: '" + legacyName + "', symbol: '" + legacySymbol + "'}"));
        var warnings = new ArrayList<String>();
        var logger = Logger.getAnonymousLogger();
        logger.setUseParentHandlers(false);
        logger.addHandler(new Handler() {
            @Override public void publish(LogRecord record) { warnings.add(record.getMessage()); }
            @Override public void flush() { }
            @Override public void close() { }
        });
        StartupWarnings.logPrimaryCurrencyConflicts(config, new CurrencyManager(yaml), new PluginLogger("UltiEconomy", logger),
                module.getBeanRegistry().getBean(Messages.class));
        return warnings;
    }
}
