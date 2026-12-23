package com.ultikits.plugins.economy.commands;

import com.ultikits.plugins.economy.UltiEconomy;
import com.ultikits.plugins.economy.config.EconomyConfig;
import com.ultikits.plugins.economy.service.EconomyService;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import com.ultikits.ultitools.testkit.config.ConfigOverride;
import com.ultikits.ultitools.testkit.text.MessageAssertions;
import com.ultikits.ultitools.text.Messages;
import fixture.economy.vault.VaultPresenceFixture;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.command.MessageTarget;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;

@UltiToolsTest(value = {VaultPresenceFixture.class, UltiEconomy.class}, config = {
        @ConfigOverride(module = UltiEconomy.class, entity = EconomyConfig.class, key = "tax.enabled", value = "false"),
        @ConfigOverride(module = UltiEconomy.class, entity = EconomyConfig.class, key = "bank.max-balance", value = "-1")
})
class EconomyLanguageTest {
    @Autowired
    private UltiEconomy module;
    @Autowired
    private EconomyService economy;
    @Autowired
    private BankCommand bank;
    @Autowired
    private DepositCommand deposit;
    @Autowired
    private WithdrawCommand withdraw;
    @Autowired
    private PayCommand pay;
    @Autowired
    private NoteCommand note;
    @Autowired
    private EcoAdminCommand admin;

    @Test
    void moneyFollowsEachPlayersLocale(ServerMock server) {
        var english = player(server, "EnglishBalance", Locale.US);
        var chinese = player(server, "ChineseBalance", Locale.SIMPLIFIED_CHINESE);
        seed(english);
        seed(chinese);
        dispatch(server, english, "money");
        dispatch(server, chinese, "money");

        assertThat(read(english)).containsExactly(
                ChatColor.GOLD + "=== Economy System ===",
                ChatColor.YELLOW + "Your balance: $1,500.00",
                ChatColor.YELLOW + "Your bank balance: $3,000.00",
                ChatColor.GREEN + "Total wealth: $4,500.00");
        assertThat(read(chinese)).containsExactly(
                ChatColor.GOLD + "=== 经济系统 ===",
                ChatColor.YELLOW + "你的余额: $1,500.00",
                ChatColor.YELLOW + "你的银行存款: $3,000.00",
                ChatColor.GREEN + "总资产: $4,500.00");
    }

    @Test
    void payNotifiesBothPlayersOfTheActualCredit(ServerMock server) {
        var alice = player(server, "Alice", Locale.US);
        var bob = player(server, "Bob", Locale.US);
        assertThat(economy.setCash(alice.getUniqueId(), 1000)).isTrue();
        assertThat(economy.setCash(bob.getUniqueId(), 0)).isTrue();
        dispatch(server, alice, "pay Bob 500");

        assertThat(read(alice)).containsExactly(ChatColor.GREEN + "Successfully transferred $500.00 to Bob");
        assertThat(read(bob)).containsExactly(ChatColor.GREEN + "Alice transferred $500.00 to you");
        assertThat(economy.getCash(alice.getUniqueId())).isEqualTo(500);
        assertThat(economy.getCash(bob.getUniqueId())).isEqualTo(500);
    }

    @Test
    void payingYourselfIsNotAnInvalidAmount(ServerMock server) {
        var alice = player(server, "AliceSelf", Locale.US);
        dispatch(server, alice, "pay AliceSelf 10");
        assertThat(read(alice)).containsExactly(ChatColor.RED + "You cannot pay yourself");

        dispatch(server, alice, "pay AliceSelf 10");
        var messages = module.getBeanRegistry().getBean(Messages.class);
        new MessageAssertions(messages).assertMessage(alice, messages.key("economy.pay.self"));
        assertThat(read(alice)).isEmpty();
    }

    @Test
    void ecoCheckAndTakeUseEnglishWordOrder(ServerMock server) {
        var steve = player(server, "Steve", Locale.US);
        seed(steve);
        var console = server.getConsoleSender();
        read(console);
        dispatch(server, console, "eco check Steve");
        dispatch(server, console, "eco take Steve 500");

        assertThat(read(console)).containsExactly(
                ChatColor.GOLD + "=== Steve ===",
                ChatColor.YELLOW + "Steve's balance: $1,500.00",
                ChatColor.YELLOW + "Steve's bank balance: $3,000.00",
                ChatColor.GREEN + "Total wealth: $4,500.00",
                ChatColor.GREEN + "Took $500.00 from Steve");
        assertThat(economy.getCash(steve.getUniqueId())).isEqualTo(1000);
    }

    @Test
    void bankHelpKeepsEnglishUsageAndStyles(ServerMock server) {
        var player = player(server, "English", Locale.US);
        bank.handleHelp(player);
        assertThat(read(player)).containsExactly(
                ChatColor.GOLD + "=== UltiEconomy Bank ===",
                ChatColor.YELLOW + "/bank" + ChatColor.GRAY + " - View bank balance",
                ChatColor.YELLOW + "/bank <currency>" + ChatColor.GRAY + " - View bank balance (specific currency)");
    }

    @Test
    void helpHeadersAreChineseForChinesePlayers(ServerMock server) {
        var player = player(server, "Chinese", Locale.SIMPLIFIED_CHINESE);
        for (Consumer<CommandSender> help : List.<Consumer<CommandSender>>of(
                bank::handleHelp, deposit::handleHelp, withdraw::handleHelp, pay::handleHelp,
                note::handleHelp, admin::handleHelp)) {
            help.accept(player);
            assertThat(read(player).getFirst()).matches(".*\\p{IsHan}.*");
        }
    }

    private void seed(PlayerMock player) {
        assertThat(economy.setCash(player.getUniqueId(), 1500)).isTrue();
        assertThat(economy.setBank(player.getUniqueId(), 3000)).isTrue();
    }

    private PlayerMock player(ServerMock server, String name, Locale locale) {
        var player = server.addPlayer(name);
        player.setOp(true);
        player.setLocale(locale);
        economy.getOrCreateAccount(player.getUniqueId(), name);
        read(player);
        return player;
    }

    private static void dispatch(ServerMock server, CommandSender sender, String command) {
        assertThat(server.dispatchCommand(sender, command)).isTrue();
    }

    private static List<String> read(MessageTarget target) {
        var lines = new ArrayList<String>();
        for (var message = target.nextComponentMessage(); message != null; message = target.nextComponentMessage()) {
            lines.add(LegacyComponentSerializer.legacySection().serialize(message));
        }
        return lines;
    }
}
