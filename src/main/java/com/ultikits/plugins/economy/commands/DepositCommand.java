package com.ultikits.plugins.economy.commands;

import com.ultikits.plugins.economy.text.EconomyText;
import com.ultikits.plugins.economy.text.LegacyConfigText;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.ultitools.text.Messages;
import com.ultikits.plugins.economy.config.EconomyConfig;
import com.ultikits.plugins.economy.model.CurrencyDefinition;
import com.ultikits.plugins.economy.service.EconomyService;
import com.ultikits.ultitools.abstracts.command.BaseCommandExecutor;
import com.ultikits.ultitools.abstracts.UltiToolsPlugin;
import com.ultikits.ultitools.annotations.command.*;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.math.BigDecimal;
import java.math.RoundingMode;

@CmdExecutor(
        permission = "ultieconomy.deposit",
        description = "economy.help.deposit",
        alias = {"deposit", "ck"}
)
public class DepositCommand extends BaseCommandExecutor {

    private final UltiToolsPlugin plugin;
    private final EconomyService economyService;
    private final EconomyConfig config;

    private final Messages messages;

    public DepositCommand(UltiToolsPlugin plugin, EconomyService economyService, EconomyConfig config) {
        this(plugin, economyService, config, EconomyText.messagesFor(plugin));
    }

    public DepositCommand(UltiToolsPlugin plugin, EconomyService economyService, EconomyConfig config, Messages messages) {
        this.messages = messages;
        this.plugin = plugin;
        this.economyService = economyService;
        this.config = config;
    }

    @CmdMapping(format = "<amount>")
    @CmdTarget(CmdTarget.CmdTargetType.PLAYER)
    public void onDeposit(@CmdSender Player player, @CmdParam("amount") String amountStr) {
        deposit(player, amountStr, economyService.getPrimaryCurrencyId(), config.isBankEnabled(), config.getMinDeposit());
    }

    @CmdMapping(format = "<amount> <currency>")
    @CmdTarget(CmdTarget.CmdTargetType.PLAYER)
    public void onDepositCurrency(
            @CmdSender Player player,
            @CmdParam("amount") String amountStr,
            @CmdParam("currency") String currencyId) {
        CurrencyDefinition currency = CurrencyArguments.resolveOrRefuse(plugin, messages, player, currencyId);
        if (currency == null) {
            return;
        }
        if (currency.isPrimary()) {
            // config.yml, not currencies.yml, holds the primary currency's bank settings.
            onDeposit(player, amountStr);
            return;
        }
        deposit(player, amountStr, currency.getId(), currency.isBankEnabled(), currency.getMinDeposit());
    }

    private void deposit(Player player, String amountStr, String currencyId, boolean bankEnabled, double minimum) {
        if (!bankEnabled) {
            EconomyText.send(messages, player, "economy.error.bank_disabled");
            return;
        }

        double amount;
        try {
            amount = CommandAmount.parse(amountStr);
        } catch (NumberFormatException e) {
            EconomyText.send(messages, player, "economy.error.invalid_amount");
            return;
        }

        if (amount <= 0) {
            EconomyText.send(messages, player, "economy.error.amount_not_positive");
            return;
        }

        if (amount < minimum) {
            // A two-decimal suggestion must meet the exact configured minimum.
            double suggested = Double.isFinite(minimum)
                    ? BigDecimal.valueOf(minimum).setScale(2, RoundingMode.CEILING).doubleValue() : minimum;
            String minFormatted = economyService.formatAmount(suggested, currencyId);
            EconomyText.send(messages, player, "economy.deposit.below_minimum", Arg.component("amount", LegacyConfigText.text(minFormatted)));
            return;
        }

        boolean success = economyService.depositToBank(player.getUniqueId(), amount, currencyId);
        if (success) {
            String formatted = economyService.formatAmount(amount, currencyId);
            EconomyText.send(messages, player, "economy.deposit.success", Arg.component("amount", LegacyConfigText.text(formatted)));
        } else if (economyService.isLastChangeInvalid()) {
            EconomyText.send(messages, player, "economy.error.invalid_amount");
        } else if (economyService.isLastChangeBusy()) {
            // Another server kept changing the balance on every attempt (UltiKits/UltiEconomy#41).
            EconomyText.send(messages, player, "economy.error.busy");
        } else if (economyService.isLastChangeBankFull()) {
            EconomyText.send(messages, player, "economy.deposit.bank_full");
        } else {
            EconomyText.send(messages, player, "economy.error.insufficient_balance");
        }
    }

    @Override
    protected void handleHelp(CommandSender sender) {
        EconomyText.send(messages, sender, "economy.help.header.deposit");
        EconomyText.usage(messages, sender, "/deposit <amount>", "economy.help.deposit");
        EconomyText.usage(messages, sender, "/deposit <amount> <currency>", "economy.help.deposit_currency");
    }
}
