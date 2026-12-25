package com.ultikits.plugins.economy.factory;

import com.ultikits.plugins.economy.UltiEconomy;
import com.ultikits.plugins.economy.model.CurrencyDefinition;
import com.ultikits.plugins.economy.text.AmountFormat;
import com.ultikits.plugins.economy.text.EconomyText;
import com.ultikits.ultitools.abstracts.UltiToolsPlugin;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.ultitools.text.Messages;
import net.kyori.adventure.audience.Audience;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

import java.util.List;
import java.util.UUID;

public class MoneyNoteFactory {

    private final Plugin plugin;
    private final UltiToolsPlugin module;
    /** The module's language catalogue, which gives the note its name and lore. */
    private final Messages messages;

    public MoneyNoteFactory(Plugin plugin, UltiToolsPlugin module) {
        this(plugin, module, EconomyText.messagesFor(module));
    }

    public MoneyNoteFactory(Plugin plugin, UltiToolsPlugin module, Messages messages) {
        this.plugin = plugin;
        this.module = module;
        this.messages = messages;
    }

    public ItemStack createNote(String currencyId, double amount, UUID creatorUuid, String creatorName) {
        return createNote(currencyId, amount, creatorUuid, creatorName, Audience.empty());
    }

    public ItemStack createNote(String currencyId, double amount, UUID creatorUuid, String creatorName, Audience recipient) {
        ItemStack item = new ItemStack(Material.PAPER, 1);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            applyNoteData(meta, currencyId, amount, creatorUuid, creatorName, recipient);
            item.setItemMeta(meta);
        }
        return item;
    }

    private void applyNoteData(ItemMeta meta, String currencyId, double amount, UUID creatorUuid, String creatorName,
                               Audience recipient) {
        String formattedAmount = AmountFormat.plain(amount);
        // A note is identified by its persistent data below, never by this text, so a note keeps
        // working when the server's language changes after it was made.
        var currency = currencyName(currencyId, recipient);
        var value = Arg.string("amount", formattedAmount);
        meta.displayName(EconomyText.render(messages, recipient, "economy.note.item_name", value, currency));
        meta.lore(List.of(
                EconomyText.render(messages, recipient, "economy.note.item_currency", currency),
                EconomyText.render(messages, recipient, "economy.note.item_value", value),
                EconomyText.render(messages, recipient, "economy.note.item_creator", Arg.string("player", creatorName))
        ));

        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        pdc.set(new NamespacedKey(plugin, "note_currency"), PersistentDataType.STRING, currencyId);
        pdc.set(new NamespacedKey(plugin, "note_value"), PersistentDataType.DOUBLE, amount);
        pdc.set(new NamespacedKey(plugin, "note_creator"), PersistentDataType.STRING, creatorUuid.toString());
        pdc.set(new NamespacedKey(plugin, "note_created_at"), PersistentDataType.LONG, System.currentTimeMillis());
    }

    /** The display name players know the currency by; the id when it has none (UltiKits/UltiEconomy#133). */
    private Arg currencyName(String currencyId, Audience recipient) {
        CurrencyDefinition currency = ((UltiEconomy) module).getCurrencyManager().getCurrency(currencyId);
        if (currency == null || currency.getDisplayName().isBlank()) {
            return Arg.string("currency", currencyId);
        }
        return EconomyText.currencyName(messages, module, recipient, currency.isPrimary(), currency.getDisplayName());
    }

    public boolean isMoneyNote(ItemStack item) {
        if (item == null || item.getType() != Material.PAPER) {
            return false;
        }
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return false;
        }
        return meta.getPersistentDataContainer().has(
                new NamespacedKey(plugin, "note_value"), PersistentDataType.DOUBLE);
    }

    public double getNoteValue(ItemStack item) {
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return 0.0;
        }
        Double value = meta.getPersistentDataContainer().get(
                new NamespacedKey(plugin, "note_value"), PersistentDataType.DOUBLE);
        return value != null ? value : 0.0;
    }

    public String getNoteCurrency(ItemStack item) {
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return "";
        }
        String currency = meta.getPersistentDataContainer().get(
                new NamespacedKey(plugin, "note_currency"), PersistentDataType.STRING);
        return currency != null ? currency : "";
    }
}
