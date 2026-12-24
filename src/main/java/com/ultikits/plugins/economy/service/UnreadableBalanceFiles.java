package com.ultikits.plugins.economy.service;

import com.ultikits.plugins.economy.entity.CurrencyBalanceEntity;
import com.ultikits.plugins.economy.entity.PlayerAccountEntity;
import com.ultikits.plugins.economy.entity.TreasuryEntity;
import com.ultikits.plugins.economy.text.EconomyText;
import com.ultikits.ultitools.UltiTools;
import com.ultikits.ultitools.abstracts.UltiToolsPlugin;
import com.ultikits.ultitools.abstracts.data.BaseDataEntity;
import com.ultikits.ultitools.annotations.Table;
import com.ultikits.ultitools.interfaces.Cached;
import com.ultikits.ultitools.interfaces.DataOperator;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.ultitools.text.Messages;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * Keeps the module from starting on JSON storage while a file holding a player's balance or a treasury cannot
 * be read. The framework skips such a file, so its owner looks like a player without an account and would get a
 * second one with the starting balance (UltiKits/UltiEconomy#112), and the next tax would start a second
 * treasury from zero when the file was created by 2.0.0, which used random ids (UltiKits/UltiEconomy#116).
 *
 * <p>The framework has no call that names the rows it skipped. This compares the files in the documented
 * folder, {@code plugins/UltiTools/data/<module name>/<table>/<id>.json}, with the rows that were loaded.
 * The framework reads the files once per server start, so a repaired file counts from the next start on.
 */
public final class UnreadableBalanceFiles {

    private static final int LISTED = 20;

    private final UltiToolsPlugin plugin;
    private final Messages messages;

    public UnreadableBalanceFiles(UltiToolsPlugin plugin, Messages messages) {
        this.plugin = plugin;
        this.messages = messages;
    }

    /**
     * Looks for unreadable files, changing nothing.
     *
     * @return true, after logging the files and what to do, when there are any: the caller must not start
     */
    public boolean found(DataOperator<PlayerAccountEntity> accounts, DataOperator<CurrencyBalanceEntity> balances,
                         DataOperator<TreasuryEntity> treasury) {
        List<Path> files = new ArrayList<>(
                unreadable(PlayerAccountEntity.class, accounts, row -> row.getUuid() != null));
        files.addAll(unreadable(CurrencyBalanceEntity.class, balances,
                row -> row.getUuid() != null && row.getCurrencyId() != null));
        files.addAll(unreadable(TreasuryEntity.class, treasury, row -> row.getCurrencyId() != null));
        if (files.isEmpty()) {
            return false;
        }
        String listed = files.stream().limit(LISTED).map(Path::toString).collect(Collectors.joining("\n"));
        if (files.size() > LISTED) {
            listed += "\n" + EconomyText.plain(messages, "economy.log.unreadable_files.more",
                    Arg.string("count", String.valueOf(files.size() - LISTED)));
        }
        plugin.getLogger().error(EconomyText.plain(messages, "economy.log.unreadable_files.refused",
                Arg.string("count", String.valueOf(files.size())), Arg.string("files", listed)));
        return true;
    }

    /** The table's files without a loaded row, or whose row does not say whose balance it is, such as <code>{}</code>. */
    private <T extends BaseDataEntity<String>> List<Path> unreadable(
            Class<T> entity, DataOperator<T> rows, Predicate<T> hasOwner) {
        List<Path> files = new ArrayList<>();
        // Of the framework's backends only JSON is cached; a database reports a row it cannot read as an error.
        if (!(rows instanceof Cached)) {
            return files;
        }
        Path folder = UltiTools.getInstance().getDataFolder().toPath()
                .resolve("data").resolve(plugin.getPluginName()).resolve(entity.getAnnotation(Table.class).value());
        if (Files.notExists(folder)) {
            return files;
        }
        try (DirectoryStream<Path> stored = Files.newDirectoryStream(folder, "*.json")) {
            for (Path file : stored) {
                // The framework ignores folders. It ignores links too, but a link may stand for a balance.
                if (Files.isDirectory(file, LinkOption.NOFOLLOW_LINKS)) {
                    continue;
                }
                String name = file.getFileName().toString();
                T row = rows.getById(name.substring(0, name.length() - ".json".length()));
                if (row == null || !hasOwner.test(row)) {
                    files.add(file);
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        files.sort(null);
        return files;
    }
}
