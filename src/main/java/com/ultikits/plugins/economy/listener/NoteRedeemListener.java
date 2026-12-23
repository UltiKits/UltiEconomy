package com.ultikits.plugins.economy.listener;

import com.ultikits.plugins.economy.text.EconomyText;
import com.ultikits.plugins.economy.text.LegacyConfigText;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.ultitools.text.Messages;
import com.ultikits.plugins.economy.UltiEconomy;
import com.ultikits.plugins.economy.factory.MoneyNoteFactory;
import com.ultikits.plugins.economy.service.EconomyService;
import com.ultikits.ultitools.abstracts.UltiToolsPlugin;
import com.ultikits.ultitools.annotations.EventListener;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import java.math.BigDecimal;

@EventListener
public class NoteRedeemListener implements Listener {

    private UltiToolsPlugin plugin;
    private EconomyService economyService;
    private MoneyNoteFactory noteFactory;

    private final Messages messages;

    public NoteRedeemListener(UltiToolsPlugin plugin, EconomyService economyService) {
        this(plugin, economyService, EconomyText.messagesFor(plugin));
    }

    public NoteRedeemListener(UltiToolsPlugin plugin, EconomyService economyService, Messages messages) {
        this.messages = messages;
        this.plugin = plugin;
        this.economyService = economyService;
        this.noteFactory = ((UltiEconomy) plugin).getMoneyNoteFactory();
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) {
            return;
        }

        Player player = event.getPlayer();
        ItemStack held = player.getInventory().getItemInMainHand();
        if (!noteFactory.isMoneyNote(held)) {
            return;
        }
        if (event.getHand() != EquipmentSlot.HAND) {
            // One click on a plain block fires an event for each hand; only the hand with the note redeems.
            event.setCancelled(true);
            return;
        }

        double value = noteFactory.getNoteValue(held);
        String currencyId = noteFactory.getNoteCurrency(held);
        if (!currencyId.equals(economyService.getPrimaryCurrencyId()) && !isConfigured(currencyId)) {
            refuseRemovedCurrency(plugin, messages, player, value, currencyId);
            event.setCancelled(true);
            return;
        }

        boolean success;
        try {
            if (currencyId.equals(economyService.getPrimaryCurrencyId())) {
                success = economyService.addCash(player.getUniqueId(), value);
            } else {
                success = economyService.addCash(player.getUniqueId(), value, currencyId);
            }
        } catch (RuntimeException e) {
            reportUnknown(plugin, messages, player, true, value, currencyId, e);
            event.setCancelled(true);
            return;
        }

        if (success) {
            if (held.getAmount() > 1) {
                held.setAmount(held.getAmount() - 1);
            } else {
                player.getInventory().setItemInMainHand(null);
            }
            String formatted = economyService.formatAmount(value, currencyId);
            EconomyText.send(messages, player, "economy.note.redeemed", Arg.component("amount", LegacyConfigText.text(formatted)));
        } else {
            // Failed credits keep the note, whether busy or refused for another reason (#45).
            EconomyText.send(messages, player, economyService.isLastChangeInvalid()
                    ? "economy.error.invalid_amount" : economyService.isLastChangeBusy()
                    ? "economy.error.busy" : "economy.error.operation_failed");
        }

        event.setCancelled(true);
    }

    /** Whether {@code currencyId} is still a currency of {@code currencies.yml}. */
    private boolean isConfigured(String currencyId) {
        com.ultikits.plugins.economy.service.CurrencyManager currencies = ((UltiEconomy) plugin).getCurrencyManager();
        return currencies != null && currencies.hasCurrency(currencyId);
    }

    /**
     * Refuses a money note whose currency an operator removed from {@code currencies.yml}
     * (UltiKits/UltiEconomy#37, maintainer decision 2026-10-04): nothing is credited and the note is
     * kept, the player is told the currency no longer exists, and an operator-facing line names it.
     * Without this a player who still had a wallet row for that currency redeemed the note into a
     * wallet no command shows. Shared with {@code /note redeem}.
     *
     * @param plugin     the module, for its catalogue and logger
     * @param player     the player holding the note
     * @param value      the note's face value
     * @param currencyId the note's currency, no longer configured
     */
    public static void refuseRemovedCurrency(UltiToolsPlugin plugin, Player player, double value, String currencyId) {
        refuseRemovedCurrency(plugin, EconomyText.messagesFor(plugin), player, value, currencyId);
    }

    public static void refuseRemovedCurrency(UltiToolsPlugin plugin, Messages messages, Player player, double value, String currencyId) {
        EconomyText.send(messages, player, "economy.note.currency_removed", Arg.string("currency", String.valueOf(currencyId)));
        plugin.getLogger().warn(EconomyText.plain(messages, "economy.log.note_currency_removed", Arg.string("player", String.valueOf(player.getName())), Arg.string("amount", String.valueOf(value)), Arg.string("currency", String.valueOf(currencyId))));
    }

    /**
     * Reports a note whose cash write ended in an error (UltiKits/UltiEconomy#109). The write may have
     * been stored all the same, so neither the player nor the log is told that it failed. Money and
     * notes are left as they are. Shared with {@code /note}.
     *
     * @param redeeming true when the note was being redeemed, false when it was being created
     */
    public static void reportUnknown(UltiToolsPlugin plugin, Messages messages, Player player, boolean redeeming,
                                     double value, String currencyId, RuntimeException failure) {
        // The framework's message names the operation; its cause says what went wrong, often on several lines.
        String reason = failure.getCause() == null ? String.valueOf(failure.getMessage())
                : failure.getMessage() + ": " + failure.getCause().getMessage();
        plugin.getLogger().error(EconomyText.plain(messages, redeeming
                        ? "economy.log.note_redeem_unknown" : "economy.log.note_create_unknown",
                Arg.string("player", player.getName() + " (" + player.getUniqueId() + ")"),
                Arg.string("amount", BigDecimal.valueOf(value).toPlainString()), Arg.string("currency", currencyId),
                Arg.string("reason", reason.replaceAll("\\s+", " "))));
        EconomyText.send(messages, player, redeeming ? "economy.note.redeem_unknown" : "economy.note.create_unknown");
    }
}
