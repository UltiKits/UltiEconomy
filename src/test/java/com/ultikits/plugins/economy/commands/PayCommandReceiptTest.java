package com.ultikits.plugins.economy.commands;

import com.ultikits.plugins.economy.UltiEconomy;
import com.ultikits.plugins.economy.config.EconomyConfig;
import com.ultikits.plugins.economy.entity.TreasuryEntity;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

@UltiToolsTest(value = {VaultPresenceFixture.class, UltiEconomy.class}, config = {
        @ConfigOverride(module = UltiEconomy.class, entity = EconomyConfig.class, key = "tax.enabled", value = "true"),
        @ConfigOverride(module = UltiEconomy.class, entity = EconomyConfig.class,
                key = "tax.transaction-tax.enabled", value = "true"),
        @ConfigOverride(module = UltiEconomy.class, entity = EconomyConfig.class,
                key = "tax.transaction-tax.rate", value = "0.05"),
        @ConfigOverride(module = UltiEconomy.class, entity = EconomyConfig.class,
                key = "tax.transaction-tax.exempt-permission", value = "server.vip"),
        @ConfigOverride(module = UltiEconomy.class, file = "config/currencies.yml", key = "currencies",
                value = "{coins: {display-name: Coins, primary: true}, gems: {display-name: Gems, symbol: G}}")
})
class PayCommandReceiptTest {
    @Autowired private UltiEconomy module;
    @Autowired private EconomyService economy;

    private PlayerMock alice;
    private PlayerMock bob;

    @BeforeEach
    void setUp(ServerMock server) {
        alice = server.addPlayer();
        bob = server.addPlayer();
        alice.addAttachment(UltiTools.getInstance(), "ultieconomy.pay", true);
        for (String currency : new String[]{"coins", "gems"}) {
            assertThat(economy.setCash(alice.getUniqueId(), 1000, currency)).isTrue();
            assertThat(economy.setCash(bob.getUniqueId(), 0, currency)).isTrue();
        }
        while (alice.nextComponentMessage() != null) {
        }
        while (bob.nextComponentMessage() != null) {
        }
    }

    @ParameterizedTest
    @CsvSource({"coins, '', '$95.00'", "gems, ' gems', 'G95.00'"})
    void bothPlayersSeeTheNetCreditAndTheTaxReachesTheTreasury(String currency, String suffix,
                                                              String formatted, ServerMock server) {
        double previousTax = treasury(currency);
        assertThat(server.dispatchCommand(alice, "pay " + bob.getName() + " 100" + suffix)).isTrue();

        assertTransferMessages(formatted);
        assertThat(economy.getCash(alice.getUniqueId(), currency)).isEqualTo(900);
        assertThat(economy.getCash(bob.getUniqueId(), currency)).isEqualTo(95);
        assertThat(treasury(currency)).isEqualTo(previousTax + 5);
    }

    @ParameterizedTest
    @CsvSource({"coins, '', '$804.65'", "gems, ' gems', 'G804.65'"})
    void aStoredBalanceWithABinaryTailDoesNotBlockThePayment(String currency, String suffix,
                                                             String formatted, ServerMock server) {
        assertThat(economy.setCash(bob.getUniqueId(), 956.7399999999998, currency)).isTrue();
        assertThat(server.dispatchCommand(alice, "pay " + bob.getName() + " 847" + suffix)).isTrue();

        assertTransferMessages(formatted);
        assertThat(economy.getCash(alice.getUniqueId(), currency)).isEqualTo(153);
        assertThat(economy.getCash(bob.getUniqueId(), currency))
                .isCloseTo(1761.39, within(1e-9));
    }

    @Test
    void aPlayerCanPayTheWholeBalanceTheyAreShown(ServerMock server) {
        assertThat(economy.setCash(alice.getUniqueId(), 300.4 + 0.7)).isTrue();
        assertThat(economy.formatAmount(economy.getCash(alice.getUniqueId()))).isEqualTo("$301.10");
        assertThat(server.dispatchCommand(alice, "pay " + bob.getName() + " 301.10")).isTrue();

        assertTransferMessages("$286.04");
        assertThat(economy.getCash(alice.getUniqueId())).isZero();
        assertThat(economy.getCash(bob.getUniqueId())).isEqualTo(286.045);
    }

    @Test
    void onlyTheConfiguredExemptPermissionWaivesTheTax(ServerMock server) {
        alice.addAttachment(UltiTools.getInstance(), "ultieconomy.tax.exempt", true);
        double previousCoinsTax = treasury("coins");
        assertThat(server.dispatchCommand(alice, "pay " + bob.getName() + " 100")).isTrue();
        assertTransferMessages("$95.00");
        assertThat(treasury("coins")).isEqualTo(previousCoinsTax + 5);

        alice.addAttachment(UltiTools.getInstance(), "server.vip", true);
        double previousGemsTax = treasury("gems");
        assertThat(server.dispatchCommand(alice, "pay " + bob.getName() + " 100 gems")).isTrue();
        assertTransferMessages("G100.00");
        assertThat(economy.getCash(bob.getUniqueId(), "gems")).isEqualTo(100);
        assertThat(treasury("gems")).isEqualTo(previousGemsTax);
    }

    private double treasury(String currency) {
        return module.getDataOperator(TreasuryEntity.class).getAll().stream()
                .filter(row -> currency.equals(row.getCurrencyId())).mapToDouble(TreasuryEntity::getBalance).sum();
    }

    private void assertTransferMessages(String amount) {
        var messages = module.getBeanRegistry().getBean(Messages.class);
        var assertion = new MessageAssertions(messages);
        var renderedAmount = Arg.component("amount", Component.text(amount));
        assertion.assertMessage(alice, messages.key("economy.pay.sent"), renderedAmount, Arg.string("player", bob.getName()));
        assertion.assertMessage(bob, messages.key("economy.pay.received"), Arg.string("player", alice.getName()), renderedAmount);
        assertThat(alice.nextComponentMessage()).isNull();
        assertThat(bob.nextComponentMessage()).isNull();
    }
}
