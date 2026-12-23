package com.ultikits.plugins.economy.paper;

import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.UUID;
import java.util.zip.GZIPOutputStream;

import me.clip.placeholderapi.PlaceholderAPI;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.java.JavaPlugin;

public final class EconomyPaperProbe extends JavaPlugin {
    private static final String PLAYER_NAME = "EcoPaperFixture";

    // No API adds to the player cache and no real client joins this test, so call what a login calls.
    private void rememberAsLoginDoes(UUID id, String name) throws ReflectiveOperationException {
        var nameAndId = Class.forName("net.minecraft.server.players.NameAndId");
        var minecraft = getServer().getClass().getMethod("getServer").invoke(getServer());
        var services = minecraft.getClass().getMethod("services").invoke(minecraft);
        var cache = services.getClass().getMethod("nameToIdCache").invoke(services);
        Class.forName("net.minecraft.server.players.UserNameToIdResolver").getMethod("add", nameAndId)
                .invoke(cache, nameAndId.getConstructor(UUID.class, String.class).newInstance(id, name));
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] arguments) {
        var vault = getServer().getServicesManager().getRegistration(Economy.class);
        if (vault == null || !"UltiEconomy".equals(vault.getProvider().getName())) {
            throw new IllegalStateException("UltiEconomy is not the selected Vault economy");
        }
        var provider = vault.getProvider();
        var player = getServer().getOfflinePlayer(PLAYER_NAME);
        if (arguments.length == 1 && arguments[0].equals("unload")) {
            var manager = getServer().getPluginManager();
            var framework = manager.getPlugin("UltiTools");
            manager.disablePlugin(framework);
            var stillRegistered = getServer().getServicesManager().getRegistrations(Economy.class).stream()
                    .anyMatch(registration -> registration.getProvider() == provider);
            sender.sendMessage("UltiTools=" + framework.isEnabled()
                    + " Vault=" + manager.isPluginEnabled("Vault")
                    + " PlaceholderAPI=" + manager.isPluginEnabled("PlaceholderAPI")
                    + " economyRegistered=" + stillRegistered
                    + " placeholder=" + PlaceholderAPI.setPlaceholders(player, "%ultieconomy_cash%"));
            return true;
        }
        if (arguments.length == 1 && arguments[0].equals("vault-write")) {
            var credit = provider.depositPlayer(player, 2.5);
            var debit = provider.withdrawPlayer(player, 2.5);
            sender.sendMessage("deposit=" + credit.type + "/" + credit.balance
                    + " withdraw=" + debit.type + "/" + debit.balance);
        }
        if (arguments.length == 2 && arguments[0].equals("cache")) {
            var name = arguments[1];
            try {
                if (!name.equals(PLAYER_NAME)) {
                    // Two players whose names differ only in letter case exist only in offline mode.
                    var minecraft = getServer().getClass().getMethod("getServer").invoke(getServer());
                    minecraft.getClass().getMethod("setUsesAuthentication", boolean.class).invoke(minecraft, false);
                }
                rememberAsLoginDoes(name.equals(PLAYER_NAME) ? player.getUniqueId()
                        : UUID.nameUUIDFromBytes(("OfflinePlayer:" + name).getBytes(StandardCharsets.UTF_8)), name);
            } catch (ReflectiveOperationException exception) {
                throw new IllegalStateException("Cannot add the fixture to the player cache", exception);
            }
            sender.sendMessage("cached=" + getServer().getOfflinePlayerIfCached(PLAYER_NAME).getName()
                    + " online-mode=" + getServer().getOnlineMode());
            return true;
        }
        if (arguments.length == 2 && arguments[0].equals("vault-name")) {
            var name = arguments[1];
            var credit = provider.depositPlayer(name, 2.5);
            var debit = provider.withdrawPlayer(name, "world", 2.5);
            sender.sendMessage("account=" + provider.hasAccount(name) + " created=" + provider.createPlayerAccount(name)
                    + " cash=" + provider.getBalance(name) + " deposit=" + credit.type + "/" + credit.balance
                    + " withdraw=" + debit.type + "/" + debit.balance + " error=" + credit.errorMessage);
            return true;
        }
        if (arguments.length == 1 && arguments[0].equals("seed")) {
            try {
                var directory = getServer().getWorldContainer().toPath().resolve(getServer().getWorlds().getFirst().getName())
                        .resolve("players/data");
                Files.createDirectories(directory);
                try (var data = new DataOutputStream(new GZIPOutputStream(
                        Files.newOutputStream(directory.resolve(player.getUniqueId() + ".dat"))))) {
                    data.writeByte(10);
                    data.writeUTF("");
                    data.writeByte(3);
                    data.writeUTF("DataVersion");
                    data.writeInt(getServer().getUnsafe().getDataVersion());
                    data.writeByte(0);
                }
            } catch (IOException exception) {
                throw new IllegalStateException("Cannot stage the offline player", exception);
            }
            if (!player.hasPlayedBefore() || !provider.createPlayerAccount(player)) {
                throw new IllegalStateException("Paper did not recognize the fixture account");
            }
        }
        sender.sendMessage("Vault=" + provider.getName() + " owner=" + vault.getPlugin().getName()
                + " balance=" + provider.getBalance(player)
                + " placeholder=" + PlaceholderAPI.setPlaceholders(player, "%ultieconomy_cash%"));
        return true;
    }
}
