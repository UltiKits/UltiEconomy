package com.ultikits.plugins.economy.commands;

import com.ultikits.plugins.economy.text.EconomyText;
import com.ultikits.plugins.economy.text.LegacyConfigText;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.ultitools.text.Messages;
import com.ultikits.plugins.economy.UltiEconomy;
import com.ultikits.plugins.economy.config.EconomyConfig;
import com.ultikits.plugins.economy.model.CurrencyDefinition;
import com.ultikits.plugins.economy.service.CurrencyManager;
import com.ultikits.plugins.economy.service.EconomyService;
import com.ultikits.ultitools.abstracts.command.BaseCommandExecutor;
import com.ultikits.ultitools.abstracts.UltiToolsPlugin;
import com.ultikits.ultitools.annotations.command.*;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

@CmdExecutor(
        permission = "ultieconomy.bank",
        description = "economy.help.bank",
        alias = {"bank"}
)
public class BankCommand extends BaseCommandExecutor {

    private UltiToolsPlugin plugin;
    private EconomyService economyService;
    private EconomyConfig config;
    private CurrencyManager currencyManager;

    private final Messages messages;

    public BankCommand(UltiToolsPlugin plugin, EconomyService economyService, EconomyConfig config) {
        this(plugin, economyService, config, EconomyText.messagesFor(plugin));
    }

    public BankCommand(UltiToolsPlugin plugin, EconomyService economyService, EconomyConfig config, Messages messages) {
        this.messages = messages;
        this.plugin = plugin;
        this.economyService = economyService;
        this.config = config;
        this.currencyManager = ((UltiEconomy) plugin).getCurrencyManager();
    }

    @CmdMapping(format = "")
    @CmdTarget(CmdTarget.CmdTargetType.PLAYER)
    public void onBank(@CmdSender Player player) {
        if (!config.isBankEnabled()) {
            EconomyText.send(messages, player, "economy.error.bank_disabled");
            return;
        }

        double bank = economyService.getBank(player.getUniqueId());
        String formatted = economyService.formatAmount(bank);
        EconomyText.send(messages, player, "economy.money.bank", Arg.component("amount", LegacyConfigText.text(formatted)));
    }

    @CmdMapping(format = "<currency>")
    @CmdTarget(CmdTarget.CmdTargetType.PLAYER)
    public void onBankCurrency(@CmdSender Player player, @CmdParam("currency") String currencyId) {
        CurrencyDefinition currency = currencyManager.resolve(currencyId);
        if (currency == null) {
            EconomyText.send(messages, player, "economy.error.currency_not_found");
            return;
        }
        // Another currency's closed bank still pays out, so what is left in it stays visible.
        if (currency.isPrimary() && !config.isBankEnabled()) {
            EconomyText.send(messages, player, "economy.error.bank_disabled");
            return;
        }

        double bank = economyService.getBank(player.getUniqueId(), currency.getId());
        String formatted = economyService.formatAmount(bank, currency.getId());
        EconomyText.send(messages, player, "economy.money.bank", Arg.component("amount", LegacyConfigText.text(formatted)));
    }

    @Override
    protected void handleHelp(CommandSender sender) {
        EconomyText.send(messages, sender, "economy.help.header.bank");
        EconomyText.usage(messages, sender, "/bank", "economy.help.bank");
        EconomyText.usage(messages, sender, "/bank <currency>", "economy.help.bank_currency");
    }
}
