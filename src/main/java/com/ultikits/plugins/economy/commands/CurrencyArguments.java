package com.ultikits.plugins.economy.commands;

import com.ultikits.plugins.economy.text.EconomyText;
import com.ultikits.plugins.economy.UltiEconomy;
import com.ultikits.plugins.economy.model.CurrencyDefinition;
import com.ultikits.ultitools.abstracts.UltiToolsPlugin;
import com.ultikits.ultitools.text.Messages;
import org.bukkit.command.CommandSender;

/**
 * Resolves a currency identifier typed on a command line before any balance is read or written,
 * through the module's one validation point, {@code CurrencyManager#resolve}.
 */
final class CurrencyArguments {

    private CurrencyArguments() {
    }

    /**
     * Resolves {@code rawId}, or tells the sender that no such currency exists.
     * <p>
     * A write command refuses an unknown currency before calling the economy service, and passes
     * the canonical identifier on: the service's write paths would otherwise run under whatever the
     * sender typed (UltiKits/UltiEconomy#13).
     *
     * @param plugin the module
     * @param messages the module catalogue
     * @param sender who typed the command
     * @param rawId  the identifier as typed
     * @return the currency, or {@code null} after the refusal was sent
     */
    static CurrencyDefinition resolveOrRefuse(UltiToolsPlugin plugin, Messages messages, CommandSender sender, String rawId) {
        CurrencyDefinition currency = ((UltiEconomy) plugin).getCurrencyManager().resolve(rawId);
        if (currency == null) {
            EconomyText.send(messages, sender, "economy.error.currency_not_found");
        }
        return currency;
    }
}
