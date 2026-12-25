package com.ultikits.plugins.economy.factory;

import com.ultikits.plugins.economy.UltiEconomy;
import com.ultikits.plugins.economy.config.EconomyConfig;
import com.ultikits.plugins.economy.service.EconomyService;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import com.ultikits.ultitools.testkit.config.ConfigOverride;
import fixture.economy.vault.VaultPresenceFixture;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockbukkit.mockbukkit.ServerMock;

import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;

/** UltiKits/UltiEconomy#133: a note shows the currency's display name and still stores its id. */
@UltiToolsTest(value = {VaultPresenceFixture.class, UltiEconomy.class}, config = {
        @ConfigOverride(module = UltiEconomy.class, entity = EconomyConfig.class, key = "currency-name", value = "Gold"),
        @ConfigOverride(module = UltiEconomy.class, file = "config/currencies.yml", key = "currencies", value = """
                {coins: {display-name: Unused, primary: true}, gems: {display-name: '&bShiny Gems', symbol: G},
                 dust: {display-name: '', symbol: D}}
                """)
})
class MoneyNoteDisplayNameTest {
    @Autowired private UltiEconomy module;
    @Autowired private EconomyService economy;

    @ParameterizedTest
    @CsvSource({"gems, Shiny Gems", "coins, Gold", "dust, dust", "removed, removed"})
    void showsTheDisplayNameAndStoresTheId(String id, String shown, ServerMock server) {
        var player = server.addPlayer();
        player.setLocale(Locale.US);
        var meta = module.getMoneyNoteFactory().createNote(id, 5, player.getUniqueId(), "Mint", player).getItemMeta();

        assertThat(plain(meta.displayName())).isEqualTo("[Money Note] 5.00 " + shown);
        assertThat(plain(meta.lore().get(0))).isEqualTo("Currency: " + shown);
        assertThat(meta.getPersistentDataContainer().get(new NamespacedKey("ultitools", "note_currency"),
                PersistentDataType.STRING)).isEqualTo(id);
    }

    @Test
    void aColourInTheDisplayNameIsApplied(ServerMock server) {
        var player = server.addPlayer();
        player.setLocale(Locale.US);
        var meta = module.getMoneyNoteFactory().createNote("gems", 5, player.getUniqueId(), "Mint", player).getItemMeta();
        assertThat(meta.lore().get(0).compact()).isEqualTo(Component.text("Currency: ", NamedTextColor.GRAY)
                .append(Component.text("Shiny Gems", NamedTextColor.AQUA)).decoration(TextDecoration.ITALIC, false).compact());
    }

    @Test
    void aNoteMadeBeforeTheChangeIsStillRedeemed(ServerMock server) {
        var player = server.addPlayer();
        player.setOp(true);
        var old = new ItemStack(Material.PAPER);
        old.editMeta(meta -> {
            meta.displayName(Component.text("[Money Note] 5.00 gems"));
            var data = meta.getPersistentDataContainer();
            data.set(new NamespacedKey("ultitools", "note_currency"), PersistentDataType.STRING, "gems");
            data.set(new NamespacedKey("ultitools", "note_value"), PersistentDataType.DOUBLE, 5.0);
        });
        player.getInventory().setItemInMainHand(old);
        assertThat(server.dispatchCommand(player, "note redeem")).isTrue();
        assertThat(economy.getCash(player.getUniqueId(), "gems")).isEqualTo(5);
        assertThat(player.getInventory().getItemInMainHand().getType()).isEqualTo(Material.AIR);
    }

    private static String plain(Component text) {
        return PlainTextComponentSerializer.plainText().serialize(text);
    }
}
