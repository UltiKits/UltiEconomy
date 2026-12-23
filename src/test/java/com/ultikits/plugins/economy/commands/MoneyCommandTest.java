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

@UltiToolsTest(value = {VaultPresenceFixture.class, UltiEconomy.class}, config = {
        @ConfigOverride(module = UltiEconomy.class, entity = EconomyConfig.class, key = "initial-cash", value = "0"),
        @ConfigOverride(module = UltiEconomy.class, file = "config/currencies.yml", key = "currencies",
                value = "{coins: {display-name: Coins, primary: true, symbol: '$', initial-cash: 0},"
                        + " gems: {display-name: Gems, symbol: G, bank-enabled: true, initial-cash: 0}}")
})
class MoneyCommandTest {
    @Autowired private UltiEconomy module;
    @Autowired private MoneyCommand command;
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
    void showsCashBankAndTotalWealth(ServerMock server) {
        assertThat(economy.setCash(player.getUniqueId(), 1500)).isTrue();
        assertThat(economy.setBank(player.getUniqueId(), 3000)).isTrue();

        assertThat(server.dispatchCommand(player, "money")).isTrue();

        message("economy.money.header");
        balances("$1,500.00", "$3,000.00", "$4,500.00");
    }

    @Test
    void showsZeroBalancesForNewPlayer(ServerMock server) {
        assertThat(server.dispatchCommand(player, "money")).isTrue();

        message("economy.money.header");
        balances("$0.00", "$0.00", "$0.00");
    }

    @Test
    void resolvesASeparateWalletThroughTheModuleCurrencyManager(ServerMock server) {
        assertThat(economy.setCash(player.getUniqueId(), 250, "gems")).isTrue();
        assertThat(economy.setCash(player.getUniqueId(), 10)).isTrue();

        assertThat(server.dispatchCommand(player, "money gems")).isTrue();
        gems();
        command.onCurrencyBalance(player, " gems ");
        gems();
        new MoneyCommand(module, economy).onCurrencyBalance(player, "gems");
        gems();
    }

    @ParameterizedTest
    @ValueSource(strings = {"bogus", "   "})
    void refusesAnUnknownOrBlankCurrencyWithoutCreatingAWallet(String currency) {
        var storage = module.getDataOperator(CurrencyBalanceEntity.class);
        var count = storage.getAll().size();

        command.onCurrencyBalance(player, currency);

        message("economy.error.currency_not_found");
        assertThat(player.nextComponentMessage()).isNull();
        assertThat(storage.getAll()).hasSize(count);
    }

    @Test
    void helpListsBothCommandForms() {
        command.handleHelp(player);

        message("economy.help.header.money");
        message("economy.help.usage", Arg.string("command", "/money"),
                Arg.text("description", Text.of(messages.key("economy.help.money"))));
        message("economy.help.usage", Arg.string("command", "/money <currency>"),
                Arg.text("description", Text.of(messages.key("economy.help.money_currency"))));
        assertThat(player.nextComponentMessage()).isNull();
    }

    private void gems() {
        message("economy.money.header_currency", Arg.string("currency", "gems"));
        balances("G250.00", "G0.00", "G250.00");
    }

    private void balances(String cash, String bank, String total) {
        message("economy.money.cash", Arg.component("amount", Component.text(cash)));
        message("economy.money.bank", Arg.component("amount", Component.text(bank)));
        message("economy.money.total", Arg.component("amount", Component.text(total)));
        assertThat(player.nextComponentMessage()).isNull();
    }

    private void message(String key, Arg... arguments) {
        new MessageAssertions(messages).assertMessage(player, messages.key(key), arguments);
    }
}
