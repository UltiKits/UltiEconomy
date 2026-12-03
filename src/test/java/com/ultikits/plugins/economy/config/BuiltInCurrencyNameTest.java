package com.ultikits.plugins.economy.config;

import com.ultikits.plugins.economy.UltiEconomy;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import com.ultikits.ultitools.testkit.config.ConfigOverride;
import com.ultikits.ultitools.testkit.text.MessageAssertions;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.ultitools.text.Messages;
import fixture.economy.vault.VaultPresenceFixture;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockbukkit.mockbukkit.ServerMock;

import java.io.File;
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;

@UltiToolsTest(value = {VaultPresenceFixture.class, UltiEconomy.class}, config = {
        @ConfigOverride(module = UltiEconomy.class, entity = EconomyConfig.class,
                key = "currency-name", value = "'&aOp <red>{literal}'")
})
class BuiltInCurrencyNameTest {
    @Autowired
    private UltiEconomy module;

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"Coins", "金币"})
    void knownDefaultsUseTheRecipientsLocaleWithoutReplacingConfiguredText(String configuredName, ServerMock server)
            throws Exception {
        var config = configFile();
        var before = YamlConfiguration.loadConfiguration(config);
        before.set("currency-name", configuredName);
        before.save(config);
        assertThat(server.dispatchCommand(server.getConsoleSender(), "ul reload UltiTools-Economy")).isTrue();
        assertThat(YamlConfiguration.loadConfiguration(config).getString("currency-name"))
                .isEqualTo(configuredName);

        var messages = module.getContext().getBean(Messages.class);
        for (var locale : new Locale[]{Locale.US, Locale.SIMPLIFIED_CHINESE}) {
            var player = server.addPlayer();
            player.setOp(true);
            player.setLocale(locale);
            assertThat(server.dispatchCommand(player, "eco treasury")).isTrue();
            new MessageAssertions(messages).assertMessage(player, messages.key("economy.treasury.balance"),
                    Arg.component("currency", Component.text(locale.equals(Locale.US) ? "Coins" : "金币")),
                    Arg.component("amount", Component.text("$0.00")));
        }
    }

    @Test
    void customisedNameKeepsLegacyColourAndLiteralMarkupAfterReload(ServerMock server) {
        var player = server.addPlayer();
        player.setOp(true);
        player.setLocale(Locale.SIMPLIFIED_CHINESE);
        var config = configFile();
        var expected = "&aOp <red>{literal}";
        assertThat(module.getConfig(EconomyConfig.class).getCurrencyName()).isEqualTo(expected);
        assertThat(YamlConfiguration.loadConfiguration(config).getString("currency-name")).isEqualTo(expected);
        assertThat(server.dispatchCommand(server.getConsoleSender(), "ul reload UltiTools-Economy")).isTrue();
        assertThat(YamlConfiguration.loadConfiguration(config).getString("currency-name")).isEqualTo(expected);
        assertThat(server.dispatchCommand(player, "eco treasury")).isTrue();
        var messages = module.getContext().getBean(Messages.class);
        var name = Component.text("Op <red>{literal}", NamedTextColor.GREEN);
        new MessageAssertions(messages).assertMessage(player, messages.key("economy.treasury.balance"),
                Arg.component("currency", name), Arg.component("amount", Component.text("$0.00")));
        assertThat(module.getConfig(EconomyConfig.class).getCurrencyName()).isEqualTo(expected);
    }

    private File configFile() {
        return new File(module.getResourceFolderPath(), module.getConfig(EconomyConfig.class).getConfigFilePath());
    }
}
