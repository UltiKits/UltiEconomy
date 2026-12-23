package com.ultikits.plugins.economy.commands;

import com.ultikits.plugins.economy.UltiEconomy;
import com.ultikits.plugins.economy.entity.TreasuryEntity;
import com.ultikits.plugins.economy.service.EconomyService;
import com.ultikits.plugins.economy.service.EconomyServiceImpl;
import com.ultikits.plugins.economy.service.EconomyTestWorld;
import com.ultikits.plugins.economy.service.TaxService;
import com.ultikits.plugins.economy.testsupport.InMemoryDataOperator;
import com.ultikits.plugins.economy.testsupport.LedgerOverride;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import com.ultikits.ultitools.testkit.beans.BeanOverrides;
import com.ultikits.ultitools.testkit.beans.ConfigureTestBeans;
import com.ultikits.ultitools.testkit.config.ConfigOverride;
import com.ultikits.ultitools.testkit.text.MessageAssertions;
import com.ultikits.ultitools.text.Messages;
import fixture.economy.vault.VaultPresenceFixture;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.economy.EconomyResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;

@UltiToolsTest(value = {VaultPresenceFixture.class, UltiEconomy.class}, config = @ConfigOverride(
        module = UltiEconomy.class, file = "config/currencies.yml", key = "currencies",
        value = "{coins: {display-name: Coins, primary: true}, gems: {display-name: Gems}}"))
class BusyReplyTest {
    private static final String BUSY = "The balance is being changed on another server right now; please try again.";

    @Autowired private UltiEconomy module;
    @Autowired private EconomyService ledger;

    private EconomyTestWorld world;
    private EconomyServiceImpl contended;
    private PlayerMock steve;
    private PlayerMock alex;
    private Messages messages;

    @ConfigureTestBeans
    static void setLedger(BeanOverrides beans) {
        LedgerOverride.install(beans);
    }

    @BeforeEach
    void setUp(ServerMock server) {
        world = EconomyTestWorld.relational();
        LedgerOverride.use(ledger, world.service);
        steve = server.addPlayer();
        alex = server.addPlayer();
        steve.setOp(true);
        steve.setLocale(Locale.US);
        messages = module.getBeanRegistry().getBean(Messages.class);
        assertThat(world.service.setCash(steve.getUniqueId(), 1000)).isTrue();
        assertThat(world.service.setBank(steve.getUniqueId(), 1000)).isTrue();
        assertThat(world.service.setCash(alex.getUniqueId(), 0)).isTrue();
        contended = world.contendedService();
        LedgerOverride.use(ledger, contended);
        while (steve.nextComponentMessage() != null) {
        }
        while (alex.nextComponentMessage() != null) {
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"deposit 200", "withdraw 200", "note 100", "pay %s 100",
            "eco take %s 100", "eco give %s 100"})
    void commandWritesThatExhaustRetriesReportBusy(String template, ServerMock server) {
        var target = template.startsWith("pay") ? alex : steve;
        dispatch(server, template.formatted(target.getName()));

        busy();
        assertThat(contended.isLastChangeBusy()).isTrue();
        assertThat(alex.nextComponentMessage()).isNull();
        assertThat(steve.getInventory().isEmpty()).isTrue();
    }

    @Test
    void treasuryAlsoReportsBusyWithoutClaimingInsufficientFunds() throws Exception {
        var storage = InMemoryDataOperator.relational("economy_treasury", TreasuryEntity.class, world.crash);
        storage.seed(TreasuryEntity.builder().currencyId("coins").balance(500).build());
        var tax = new TaxService(world.config, EconomyTestWorld.contended("economy_treasury", storage));
        var admin = new EcoAdminCommand(module, ledger, messages);
        var field = EcoAdminCommand.class.getDeclaredField("taxService");
        field.setAccessible(true);
        field.set(admin, tax);

        admin.onTreasuryWithdraw(steve, "100");

        busy();
        assertThat(tax.isLastWriteBusy()).isTrue();
        assertThat(storage.getAll()).singleElement().satisfies(row -> assertThat(row.getBalance()).isGreaterThan(500));
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void vaultReturnsBusySynchronously(boolean withdraw, ServerMock server) {
        var vault = vault(server);
        var response = withdraw ? vault.withdrawPlayer(steve, 100) : vault.depositPlayer(steve, 100);

        assertThat(response.type).isEqualTo(EconomyResponse.ResponseType.FAILURE);
        assertThat(response.errorMessage).isEqualTo(BUSY);
        assertThat(response.balance).isEqualTo(world.service.getCash(steve.getUniqueId()));
    }

    @Test
    void busyRedeemKeepsTheSameNote(ServerMock server) {
        var note = hold("coins");
        dispatch(server, "note redeem");
        busy();
        assertThat(steve.getInventory().getItemInMainHand()).isEqualTo(note);
    }

    @ParameterizedTest
    @CsvSource({"coins,en,Operation failed", "gems,en,Operation failed", "coins,zh,操作失败", "gems,zh,操作失败"})
    void missingWalletIsNotBusyAndKeepsTheNote(String currency, String language, String expected, ServerMock server) {
        var empty = EconomyTestWorld.relational();
        LedgerOverride.use(ledger, empty.service);
        steve.setLocale(Locale.forLanguageTag(language));
        var note = hold(currency);

        dispatch(server, "note redeem");

        var key = messages.key("economy.error.operation_failed");
        assertThat(messages.render(key, steve).compact()).isEqualTo(Component.text(expected, NamedTextColor.RED));
        reply("economy.error.operation_failed");
        assertThat(steve.getInventory().getItemInMainHand()).isEqualTo(note);
        assertThat(empty.account(steve.getUniqueId())).isNull();
        assertThat(empty.balanceRows("gems")).isEmpty();
    }

    @Test
    void aLaterRefusalIsNotReportedAsBusy(ServerMock server) {
        assertThat(contended.takeCash(steve.getUniqueId(), 100)).isFalse();
        assertThat(contended.isLastChangeBusy()).isTrue();

        LedgerOverride.use(ledger, world.service);
        dispatch(server, "pay " + alex.getName() + " 5000");
        reply("economy.error.insufficient_balance");

        assertThat(contended.takeCash(steve.getUniqueId(), 100)).isFalse();
        assertThat(world.service.depositToBank(steve.getUniqueId(), -1)).isFalse();
        assertThat(world.service.isLastChangeBusy()).isFalse();

        assertThat(contended.takeCash(steve.getUniqueId(), 100)).isFalse();
        assertThat(vault(server).withdrawPlayer(steve, 5000).errorMessage).doesNotContain(BUSY);
    }

    private Economy vault(ServerMock server) {
        return server.getServicesManager().load(Economy.class);
    }

    private void dispatch(ServerMock server, String command) {
        assertThat(server.dispatchCommand(steve, command)).isTrue();
    }

    private org.bukkit.inventory.ItemStack hold(String currency) {
        var note = module.getMoneyNoteFactory().createNote(currency, 100, steve.getUniqueId(), steve.getName());
        note.setAmount(2);
        steve.getInventory().setItemInMainHand(note);
        return note.clone();
    }

    private void busy() {
        assertThat(messages.render(messages.key("economy.error.busy"), steve).compact())
                .isEqualTo(Component.text(BUSY, NamedTextColor.RED));
        reply("economy.error.busy");
    }

    private void reply(String key) {
        new MessageAssertions(messages).assertMessage(steve, messages.key(key));
        assertThat(steve.nextComponentMessage()).isNull();
    }
}
