package com.ultikits.plugins.economy.commands;

import com.ultikits.plugins.economy.UltiEconomy;
import com.ultikits.plugins.economy.config.EconomyConfig;
import com.ultikits.plugins.economy.entity.CurrencyBalanceEntity;
import com.ultikits.plugins.economy.service.EconomyService;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import com.ultikits.ultitools.testkit.config.ConfigOverride;
import com.ultikits.ultitools.testkit.text.MessageAssertions;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.ultitools.text.Messages;
import com.ultikits.ultitools.text.Text;
import fixture.economy.vault.VaultPresenceFixture;
import net.kyori.adventure.text.Component;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;

@UltiToolsTest(value = {VaultPresenceFixture.class, UltiEconomy.class}, config = @ConfigOverride(
        module = UltiEconomy.class, file = "config/currencies.yml", key = "currencies",
        value = "{coins: {display-name: Coins, primary: true}, gems: {display-name: Gems, symbol: G, bank-enabled: true}}"))
class BankCommandTest {
    @Autowired private UltiEconomy module;
    @Autowired private BankCommand command;
    @Autowired private EconomyService economy;

    private Messages messages;
    private PlayerMock player;

    @BeforeEach
    void setUp(ServerMock server) {
        messages = module.getBeanRegistry().getBean(Messages.class);
        player = server.addPlayer();
        player.setLocale(Locale.SIMPLIFIED_CHINESE);
        player.setOp(true);
        while (player.nextComponentMessage() != null) {
        }
    }

    @Test
    void showsPrimaryBalanceWhenBankIsEnabled(ServerMock server) {
        assertThat(economy.setBank(player.getUniqueId(), 5000)).isTrue();
        assertThat(server.dispatchCommand(player, "bank")).isTrue();
        assertBalance("$5,000.00");
    }

    @Test
    void showsTheNamedWalletFromTheModuleCurrencyManager(ServerMock server) {
        assertThat(economy.setBank(player.getUniqueId(), 300, "gems")).isTrue();
        assertThat(server.dispatchCommand(player, "bank gems")).isTrue();
        assertBalance("G300.00");

        var direct = new BankCommand(module, economy, module.getConfig(EconomyConfig.class));
        direct.onBankCurrency(player, "gems");
        assertBalance("G300.00");
    }

    @ParameterizedTest
    @ValueSource(strings = {"bogus", "   "})
    void refusesAnUnknownOrBlankCurrencyWithoutCreatingAWallet(String currency) {
        var storage = module.getDataOperator(CurrencyBalanceEntity.class);
        var count = storage.getAll().size();
        command.onBankCurrency(player, currency);
        assertMessage("economy.error.currency_not_found");
        assertThat(player.nextComponentMessage()).isNull();
        assertThat(storage.getAll()).hasSize(count);
    }

    @Test
    void helpListsBothForms() {
        command.handleHelp(player);

        assertMessage("economy.help.header.bank");
        assertMessage("economy.help.usage", Arg.string("command", "/bank"),
                Arg.text("description", Text.of(messages.key("economy.help.bank"))));
        assertMessage("economy.help.usage", Arg.string("command", "/bank <currency>"),
                Arg.text("description", Text.of(messages.key("economy.help.bank_currency"))));
        assertThat(player.nextComponentMessage()).isNull();
    }

    private void assertBalance(String amount) {
        assertMessage("economy.money.bank", Arg.component("amount", Component.text(amount)));
        assertThat(player.nextComponentMessage()).isNull();
    }

    private void assertMessage(String key, Arg... arguments) {
        new MessageAssertions(messages).assertMessage(player, messages.key(key), arguments);
    }
}
