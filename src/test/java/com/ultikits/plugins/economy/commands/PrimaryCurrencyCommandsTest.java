package com.ultikits.plugins.economy.commands;

import com.ultikits.plugins.economy.UltiEconomy;
import com.ultikits.plugins.economy.entity.CurrencyBalanceEntity;
import com.ultikits.plugins.economy.service.EconomyService;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import com.ultikits.ultitools.testkit.text.MessageAssertions;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.ultitools.text.Messages;
import fixture.economy.vault.VaultPresenceFixture;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import static org.assertj.core.api.Assertions.assertThat;

@UltiToolsTest({VaultPresenceFixture.class, UltiEconomy.class})
class PrimaryCurrencyCommandsTest {
    @Autowired private UltiEconomy module;
    @Autowired private EconomyService economy;

    private PlayerMock player;
    private Messages messages;

    @BeforeEach
    void setUp(ServerMock server) throws Exception {
        player = server.addPlayer();
        player.setOp(true);
        messages = module.getBeanRegistry().getBean(Messages.class);
        var uuid = player.getUniqueId();
        assertThat(economy.setCash(uuid, 700)).isTrue();
        assertThat(economy.setBank(uuid, 300)).isTrue();
        module.getDataOperator(CurrencyBalanceEntity.class).insert(CurrencyBalanceEntity.builder()
                .uuid(uuid.toString()).currencyId("coins").cash(1000).build());
        while (player.nextComponentMessage() != null) {
        }
    }

    @Test
    void moneyByNameShowsTheAccountWallet(ServerMock server) {
        dispatch(server, "money coins");

        message("economy.money.header_currency", Arg.string("currency", "coins"));
        message("economy.money.cash", amount("$700.00"));
        message("economy.money.bank", amount("$300.00"));
        message("economy.money.total", amount("$1,000.00"));
        assertThat(player.nextComponentMessage()).isNull();
        assertLeftoverUntouched();
    }

    @Test
    void noteByNameRoundTripConservesTheAccountWallet(ServerMock server) {
        dispatch(server, "note 100 coins");
        message("economy.note.created", amount("$100.00"));
        assertThat(economy.getCash(player.getUniqueId())).isEqualTo(600);
        assertLeftoverUntouched();

        dispatch(server, "note redeem");
        message("economy.note.redeemed", amount("$100.00"));
        assertThat(player.getInventory().getItemInMainHand().getType()).isEqualTo(Material.AIR);
        assertThat(economy.getCash(player.getUniqueId())).isEqualTo(700);
        assertThat(economy.getBank(player.getUniqueId())).isEqualTo(300);
        assertLeftoverUntouched();
    }

    @Test
    void ecoByNameActsOnTheAccountWallet(ServerMock server) {
        var name = player.getName();
        var uuid = player.getUniqueId();
        dispatch(server, "eco give " + name + " 50 coins");
        message("economy.admin.gave", Arg.string("player", name), amount("$50.00"));
        assertThat(economy.getCash(uuid)).isEqualTo(750);
        dispatch(server, "eco take " + name + " 25 coins");
        message("economy.admin.took", Arg.string("player", name), amount("$25.00"));
        assertThat(economy.getCash(uuid)).isEqualTo(725);
        dispatch(server, "eco set " + name + " 400 coins");
        message("economy.admin.set", Arg.string("player", name), amount("$400.00"));
        assertThat(economy.getCash(uuid)).isEqualTo(400);

        dispatch(server, "eco check " + name + " coins");
        message("economy.admin.header_currency", Arg.string("player", name), Arg.string("currency", "coins"));
        message("economy.admin.check_cash", Arg.string("player", name), amount("$400.00"));
        message("economy.admin.check_bank", Arg.string("player", name), amount("$300.00"));
        message("economy.money.total", amount("$700.00"));
        assertThat(player.nextComponentMessage()).isNull();
        assertLeftoverUntouched();
    }

    private void assertLeftoverUntouched() {
        assertThat(module.getDataOperator(CurrencyBalanceEntity.class).getAll().stream()
                .filter(row -> row.getUuid().equals(player.getUniqueId().toString()) && row.getCurrencyId().equals("coins")))
                .singleElement().satisfies(row -> {
                    assertThat(row.getCash()).isEqualTo(1000);
                    assertThat(row.getBank()).isZero();
                });
    }

    private void dispatch(ServerMock server, String command) {
        assertThat(server.dispatchCommand(player, command)).isTrue();
    }

    private void message(String key, Arg... arguments) {
        new MessageAssertions(messages).assertMessage(player, messages.key(key), arguments);
    }

    private static Arg amount(String value) {
        return Arg.component("amount", Component.text(value));
    }
}
