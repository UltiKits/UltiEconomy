package com.ultikits.plugins.economy.commands;

import com.ultikits.plugins.economy.text.EconomyText;
import com.ultikits.ultitools.abstracts.UltiToolsPlugin;
import com.ultikits.ultitools.scheduling.Scheduler;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.ultitools.text.Messages;
import com.ultikits.ultitools.text.Text;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Runs a command on the player a typed name belongs to, without the server thread waiting for a network request
 * (UltiKits/UltiEconomy#129).
 *
 * <p>A player who is online or in the server's name cache is served at once. Any other name joins one queue: it is
 * looked up on a worker thread, and the command then runs on the server thread. The queue takes one name at a time,
 * and a command for a name still in it waits behind the earlier ones, so commands for one player keep their order.
 *
 * <p>An asynchronous command with an {@code OfflinePlayer} parameter does not fit here: the framework accepts one such
 * command per sender at a time, known names included, so the second of two payouts from the console would be refused.
 */
final class PlayerLookup {

    private record Waiting(CommandSender sender, String name, String command, Consumer<OfflinePlayer> action) {
    }

    private final UltiToolsPlugin plugin;
    private final Messages messages;
    private final Function<String, OfflinePlayer> server;
    /** Used on the server thread only. The first entry is the one being looked up. */
    private final Deque<Waiting> queue = new ArrayDeque<>();

    PlayerLookup(UltiToolsPlugin plugin, Messages messages, Function<String, OfflinePlayer> server) {
        this.plugin = plugin;
        this.messages = messages;
        this.server = server;
    }

    /**
     * @param command the whole command, named in the log when it is not carried out
     * @param action  what to do with the player, who may never have played here; called on the server thread
     */
    void run(CommandSender sender, String name, String command, Consumer<OfflinePlayer> action) {
        if (name.isBlank()) {
            EconomyText.send(messages, sender, "economy.error.player_not_found");
            return;
        }
        if (queue.stream().noneMatch(earlier -> earlier.name.equalsIgnoreCase(name))) {
            OfflinePlayer known = known(name);
            if (known != null) {
                action.accept(known);
                return;
            }
        }
        queue.add(new Waiting(sender, name, command, action));
        if (queue.size() == 1) {
            lookUpFirst();
        }
    }

    /**
     * The player for {@code name} when no request is needed. In offline mode names that differ only in letter case
     * are two players, but the cache ignores the case, so there a cached name must match exactly.
     */
    private static OfflinePlayer known(String name) {
        Player online = Bukkit.getPlayerExact(name);
        if (online != null) {
            return online;
        }
        OfflinePlayer cached = Bukkit.getOfflinePlayerIfCached(name);
        return cached == null || Bukkit.getOnlineMode() || name.equals(cached.getName()) ? cached : null;
    }

    private void lookUpFirst() {
        Waiting first = queue.peek();
        if (first == null) {
            return;
        }
        Scheduler scheduler = plugin.getBeanRegistry().getBean(Scheduler.class);
        scheduler.async().supply(() -> server.apply(first.name))
                .whenCompleteAsync((player, failure) -> finish(first, player, failure), scheduler.global());
    }

    private void finish(Waiting done, OfflinePlayer player, Throwable failure) {
        if (queue.peek() != done) {
            return; // discarded meanwhile
        }
        queue.remove();
        try {
            if (failure != null || player == null) {
                notCarriedOut(done, "economy.log.command_dropped_reason.lookup_failed");
                EconomyText.send(messages, done.sender, "economy.error.player_lookup_failed");
            } else if (done.sender instanceof Player typed && !typed.isOnline()) {
                notCarriedOut(done, "economy.log.command_dropped_reason.sender_left");
            } else {
                done.action.accept(player);
            }
        } catch (RuntimeException e) {
            // Nobody else is told: the command itself returned long ago.
            plugin.getLogger().error(e, EconomyText.plain(messages, "economy.log.command_unknown",
                    Arg.string("command", done.command), Arg.string("sender", done.sender.getName())));
            EconomyText.send(messages, done.sender, "economy.error.operation_failed");
        } finally {
            lookUpFirst();
        }
    }

    /** Drops every waiting command, each with a line in the log. Called when the module unloads. */
    void discard() {
        for (Waiting waiting; (waiting = queue.poll()) != null; ) {
            notCarriedOut(waiting, "economy.log.command_dropped_reason.unloading");
        }
    }

    private void notCarriedOut(Waiting waiting, String reason) {
        plugin.getLogger().error(EconomyText.plain(messages, "economy.log.command_dropped",
                Arg.string("command", waiting.command), Arg.string("sender", waiting.sender.getName()),
                Arg.text("reason", Text.of(messages.key(reason)))));
    }
}
