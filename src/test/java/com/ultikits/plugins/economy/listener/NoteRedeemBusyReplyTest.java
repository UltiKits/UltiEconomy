package com.ultikits.plugins.economy.listener;

import com.ultikits.plugins.economy.UltiEconomy;
import com.ultikits.plugins.economy.service.EconomyService;
import com.ultikits.plugins.economy.service.EconomyTestWorld;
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
import org.bukkit.block.BlockFace;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;

@UltiToolsTest(value = {VaultPresenceFixture.class, UltiEconomy.class}, config = @ConfigOverride(
        module = UltiEconomy.class, file = "config/currencies.yml", key = "currencies",
        value = "{coins: {display-name: Coins, primary: true}, gems: {display-name: Gems, bank-enabled: true}}"))
class NoteRedeemBusyReplyTest {
    @Autowired
    private UltiEconomy module;
    @Autowired
    private EconomyService service;
    private EconomyTestWorld world;
    private PlayerMock player;

    @ConfigureTestBeans
    static void bindLedger(BeanOverrides beans) {
        LedgerOverride.install(beans);
    }

    @BeforeEach
    void setup(ServerMock server) {
        world = EconomyTestWorld.relational();
        LedgerOverride.use(service, world.service);
        player = server.addPlayer();
        while (player.nextComponentMessage() != null) {
        }
    }

    @ParameterizedTest
    @CsvSource({"coins,en,Operation failed", "gems,en,Operation failed", "coins,zh,操作失败", "gems,zh,操作失败"})
    void missingWalletRedeemReportsFailureAndKeepsTheNote(String currency, String language, String expected,
                                                          ServerMock server) {
        world = EconomyTestWorld.relational();
        LedgerOverride.use(service, world.service);
        player.setLocale(Locale.forLanguageTag(language));
        refuseRedeem(server, currency, "economy.error.operation_failed", expected);
        assertThat(world.account(player.getUniqueId())).isNull();
        assertThat(world.balanceRows("gems")).isEmpty();
    }

    @Test
    void repeatedLedgerContentionReportsBusyAndKeepsTheNote(ServerMock server) {
        assertThat(world.service.setCash(player.getUniqueId(), 1000)).isTrue();
        var contended = world.contendedService();
        LedgerOverride.use(service, contended);
        player.setLocale(Locale.US);
        refuseRedeem(server, "coins", "economy.error.busy", "The balance is being changed on another server right now; please try again.");
        assertThat(contended.isLastChangeBusy()).isTrue();
        assertThat(world.account(player.getUniqueId()).getCash()).isLessThan(1100);
    }

    private void refuseRedeem(ServerMock server, String currency, String messageKey, String expected) {
        var held = module.getMoneyNoteFactory().createNote(currency, 100, player.getUniqueId(), player.getName());
        held.setAmount(2);
        var original = held.clone();
        player.getInventory().setItemInMainHand(held);
        var event = new PlayerInteractEvent(player, Action.RIGHT_CLICK_AIR, held, null, BlockFace.SELF, EquipmentSlot.HAND);
        server.getPluginManager().callEvent(event);

        assertThat(event.isCancelled()).isTrue();
        assertThat(player.getInventory().getItemInMainHand()).isEqualTo(original);
        var messages = module.getBeanRegistry().getBean(Messages.class);
        var key = messages.key(messageKey);
        assertThat(messages.render(key, player).compact()).isEqualTo(Component.text(expected, NamedTextColor.RED));
        new MessageAssertions(messages).assertMessage(player, key);
        assertThat(player.nextComponentMessage()).isNull();
    }

}
