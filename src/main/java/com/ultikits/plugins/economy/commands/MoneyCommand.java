package com.ultikits.plugins.economy.commands;

import com.ultikits.plugins.economy.text.EconomyText;
import com.ultikits.plugins.economy.text.LegacyConfigText;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.ultitools.text.Messages;
import com.ultikits.plugins.economy.UltiEconomy;
import com.ultikits.plugins.economy.model.CurrencyDefinition;
import com.ultikits.plugins.economy.service.CurrencyManager;
import com.ultikits.plugins.economy.service.EconomyService;
import com.ultikits.ultitools.abstracts.command.BaseCommandExecutor;
import com.ultikits.ultitools.abstracts.UltiToolsPlugin;
import com.ultikits.ultitools.annotations.command.*;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

@CmdExecutor(
        permission = "ultieconomy.money",
        description = "economy.help.money",
        alias = {"money", "bal"}
)
public class MoneyCommand extends BaseCommandExecutor {

    private UltiToolsPlugin plugin;
    private EconomyService economyService;
    private CurrencyManager currencyManager;

    private final Messages messages;

    public MoneyCommand(UltiToolsPlugin plugin, EconomyService economyService) {
        this(plugin, economyService, EconomyText.messagesFor(plugin));
    }

    public MoneyCommand(UltiToolsPlugin plugin, EconomyService economyService, Messages messages) {
        this.messages = messages;
        this.plugin = plugin;
        this.economyService = economyService;
        this.currencyManager = ((UltiEconomy) plugin).getCurrencyManager();
    }

    @CmdMapping(format = "")
    @CmdTarget(CmdTarget.CmdTargetType.PLAYER)
    public void onBalance(@CmdSender Player player) {
        double cash = economyService.getCash(player.getUniqueId());
        double bank = economyService.getBank(player.getUniqueId());
        double total = economyService.getTotalWealth(player.getUniqueId());

        String formattedCash = economyService.formatAmount(cash);
        String formattedBank = economyService.formatAmount(bank);
        String formattedTotal = economyService.formatAmount(total);

        EconomyText.send(messages, player, "economy.money.header");
        EconomyText.send(messages, player, "economy.money.cash", Arg.component("amount", LegacyConfigText.text(formattedCash)));
        EconomyText.send(messages, player, "economy.money.bank", Arg.component("amount", LegacyConfigText.text(formattedBank)));
        EconomyText.send(messages, player, "economy.money.total", Arg.component("amount", LegacyConfigText.text(formattedTotal)));
    }

    @CmdMapping(format = "<currency>")
    @CmdTarget(CmdTarget.CmdTargetType.PLAYER)
    public void onCurrencyBalance(@CmdSender Player player, @CmdParam("currency") String currencyId) {
        CurrencyDefinition currency = currencyManager.resolve(currencyId);
        if (currency == null) {
            EconomyText.send(messages, player, "economy.error.currency_not_found");
            return;
        }
        String resolvedId = currency.getId();

        double cash = economyService.getCash(player.getUniqueId(), resolvedId);
        double bank = economyService.getBank(player.getUniqueId(), resolvedId);
        double total = economyService.getTotalWealth(player.getUniqueId(), resolvedId);

        String formattedCash = economyService.formatAmount(cash, resolvedId);
        String formattedBank = economyService.formatAmount(bank, resolvedId);
        String formattedTotal = economyService.formatAmount(total, resolvedId);

        EconomyText.send(messages, player, "economy.money.header_currency", Arg.string("currency", resolvedId));
        EconomyText.send(messages, player, "economy.money.cash", Arg.component("amount", LegacyConfigText.text(formattedCash)));
        EconomyText.send(messages, player, "economy.money.bank", Arg.component("amount", LegacyConfigText.text(formattedBank)));
        EconomyText.send(messages, player, "economy.money.total", Arg.component("amount", LegacyConfigText.text(formattedTotal)));
    }

    @Override
    protected void handleHelp(CommandSender sender) {
        EconomyText.send(messages, sender, "economy.help.header.money");
        EconomyText.usage(messages, sender, "/money", "economy.help.money");
        EconomyText.usage(messages, sender, "/money <currency>", "economy.help.money_currency");
    }
}
