package com.ultikits.plugins.economy;

import com.ultikits.plugins.economy.service.EconomyService;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import com.ultikits.ultitools.testkit.text.MessageAssertions;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.ultitools.text.Messages;
import fixture.economy.vault.VaultPresenceFixture;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.BlockFace;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;

@UltiToolsTest({VaultPresenceFixture.class, UltiEconomy.class})
class NoteIntegrationTest {
    @Autowired
    private UltiEconomy module;

    @Autowired
    private EconomyService economy;

    @Test
    void issueUsesTheCreatorsLocaleButKeepsTheOldNoteData(ServerMock server) {
        var player = server.addPlayer();
        player.setOp(true);
        player.setLocale(Locale.SIMPLIFIED_CHINESE);
        var uuid = player.getUniqueId();
        economy.getOrCreateAccount(uuid, player.getName());
        assertThat(economy.setCash(uuid, 100)).isTrue();
        assertThat(server.dispatchCommand(player, "note 12.50")).isTrue();
        assertThat(economy.getCash(uuid)).isEqualTo(87.5);
        var item = player.getInventory().getItemInMainHand();
        assertThat(item.getType()).isEqualTo(Material.PAPER);
        var meta = item.getItemMeta();
        assertThat(meta.displayName().compact()).isEqualTo(Component.text("[纸币] 12.50 coins", NamedTextColor.GOLD)
                .decoration(TextDecoration.ITALIC, false));
        assertThat(meta.lore()).containsExactly(
                Component.text("货币: coins", NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false),
                Component.text("面额: 12.50", NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false),
                Component.text("创建者: " + player.getName(), NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false));
        var data = meta.getPersistentDataContainer();
        assertThat(data.get(key("currency"), PersistentDataType.STRING)).isEqualTo("coins");
        assertThat(data.get(key("value"), PersistentDataType.DOUBLE)).isEqualTo(12.5);
        assertThat(data.get(key("creator"), PersistentDataType.STRING)).isEqualTo(uuid.toString());
        assertThat(data.get(key("created_at"), PersistentDataType.LONG)).isPositive();
        var messages = module.getBeanRegistry().getBean(Messages.class);
        new MessageAssertions(messages).assertMessage(player, messages.key("economy.note.created"),
                Arg.component("amount", Component.text("$12.50")));
    }

    @Test
    void twoSameTickEventsWithTheSameOldNoteCreditOnlyOnce(ServerMock server) {
        var player = server.addPlayer();
        var uuid = player.getUniqueId();
        economy.getOrCreateAccount(uuid, player.getName());
        assertThat(economy.setCash(uuid, 100)).isTrue();
        var oldNote = new ItemStack(Material.PAPER);
        oldNote.editMeta(meta -> {
            meta.displayName(Component.text("Old note with a different title"));
            var data = meta.getPersistentDataContainer();
            data.set(key("currency"), PersistentDataType.STRING, "coins");
            data.set(key("value"), PersistentDataType.DOUBLE, 12.5);
            data.set(key("creator"), PersistentDataType.STRING, uuid.toString());
            data.set(key("created_at"), PersistentDataType.LONG, 1L);
        });
        player.getInventory().setItemInMainHand(oldNote);
        var first = use(player, oldNote);
        var duplicate = use(player, oldNote.clone());
        server.getPluginManager().callEvent(first);
        assertThat(first.isCancelled()).isTrue();
        assertThat(player.getInventory().getItemInMainHand().getType()).isEqualTo(Material.AIR);
        server.getPluginManager().callEvent(duplicate);
        assertThat(economy.getCash(uuid)).isEqualTo(112.5);
        var messages = module.getBeanRegistry().getBean(Messages.class);
        new MessageAssertions(messages).assertMessage(player, messages.key("economy.note.redeemed"),
                Arg.component("amount", Component.text("$12.50")));
        assertThat(player.nextComponentMessage()).isNull();
    }

    private static NamespacedKey key(String field) {
        return new NamespacedKey("ultitools", "note_" + field);
    }

    private static PlayerInteractEvent use(PlayerMock player, ItemStack eventItem) {
        return new PlayerInteractEvent(player, Action.RIGHT_CLICK_AIR, eventItem, null, BlockFace.SELF,
                EquipmentSlot.HAND);
    }
}
