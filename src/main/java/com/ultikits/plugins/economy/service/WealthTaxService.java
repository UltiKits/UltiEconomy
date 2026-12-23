package com.ultikits.plugins.economy.service;

import com.ultikits.plugins.economy.UltiEconomy;
import com.ultikits.plugins.economy.config.EconomyConfig;
import com.ultikits.plugins.economy.config.WealthTaxTerms;
import com.ultikits.plugins.economy.entity.PlayerAccountEntity;
import com.ultikits.plugins.economy.entity.TreasuryEntity;
import com.ultikits.plugins.economy.entity.WealthTaxPlayerEntity;
import com.ultikits.plugins.economy.entity.WealthTaxStateEntity;
import com.ultikits.plugins.economy.text.EconomyText;
import com.ultikits.plugins.economy.text.LegacyConfigText;
import com.ultikits.ultitools.abstracts.UltiToolsPlugin;
import com.ultikits.ultitools.annotations.Scheduled;
import com.ultikits.ultitools.annotations.Service;
import com.ultikits.ultitools.entities.WhereCondition;
import com.ultikits.ultitools.exceptions.DataAccessException;
import com.ultikits.ultitools.exceptions.ErrorCode;
import com.ultikits.ultitools.interfaces.DataOperator;
import com.ultikits.ultitools.scheduling.Scheduler;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.ultitools.text.Messages;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.function.LongSupplier;

/**
 * Collects the wealth tax: every {@code wealth-tax.interval} seconds a part of each recently seen player's
 * primary-currency cash and bank goes to the treasury (UltiKits/UltiEconomy#38).
 *
 * <p>When a collection is due is kept in the database ({@link WealthTaxStateEntity}), not in the task's
 * timer, so a restart neither delays nor repeats one, intervals missed while every server was down are
 * collected once, and of the servers sharing a database the first to start a collection runs it.
 *
 * <p>One player's debit, the treasury's credit and the record that this collection charged the player are
 * one storage transaction. Whatever interrupts it, repeating it is safe: it either did all three, and the
 * record says so, or none. That is also why a collection a stopped server left half done can simply be run
 * again, by any server, once its {@code progress_at} is {@link #STALE_MILLIS} old.
 */
@Service
public class WealthTaxService {

    private static final String STATE_ID = "wealth-tax";
    private static final long CHECK_TICKS = 600;
    private static final int MAX_ATTEMPTS = 3;
    private static final long BEAT_MILLIS = TimeUnit.SECONDS.toMillis(20);
    private static final long STALE_MILLIS = TimeUnit.MINUTES.toMillis(2);
    /** A player who stays online is written again this often, for a server that stops without a quit event. */
    private static final long SEEN_AGAIN_MILLIS = TimeUnit.HOURS.toMillis(1);
    private static final int NAMES_LOGGED = 10;

    private final UltiEconomy owner;
    private final EconomyService economyService;
    private final Messages messages;
    private final EconomyConfig config;
    private final DataOperator<PlayerAccountEntity> accounts;
    private final DataOperator<WealthTaxStateEntity> states;
    private final DataOperator<WealthTaxPlayerEntity> players;
    private final TaxService treasury;

    private final ScheduledWork collections = new ScheduledWork();
    private final Map<String, Seen> written = new ConcurrentHashMap<>();
    /** The latest collection this server's online players were told about; used only by the running check. */
    private long announced = -1;
    LongSupplier clock = System::currentTimeMillis;

    private record Seen(boolean exempt, long at) {
    }

    private record Notice(int count, double cash, double bank) {
    }

    /** Another writer changed a row this transaction read; it is rolled back and tried again. */
    private static final class Contended extends RuntimeException {
        private static final long serialVersionUID = 1L;

        Contended(String reason) {
            super(reason);
        }
    }

    public WealthTaxService(UltiToolsPlugin plugin, EconomyService economyService, Messages messages) {
        this.owner = (UltiEconomy) plugin;
        this.economyService = economyService;
        this.messages = messages;
        this.config = plugin.getConfig(EconomyConfig.class);
        this.accounts = plugin.getDataOperator(PlayerAccountEntity.class);
        this.states = plugin.getDataOperator(WealthTaxStateEntity.class);
        this.players = plugin.getDataOperator(WealthTaxPlayerEntity.class);
        this.treasury = new TaxService(config, plugin.getDataOperator(TreasuryEntity.class));
    }

    /** Looks every 30 seconds whether a collection is due. Permissions are read here, on the server thread. */
    @Scheduled(delay = CHECK_TICKS, period = CHECK_TICKS)
    public void check() {
        WealthTaxTerms terms = terms();
        if (terms == null) {
            return;
        }
        Map<String, Boolean> online = new HashMap<>();
        for (Player player : Bukkit.getOnlinePlayers()) {
            online.put(player.getUniqueId().toString(), isExempt(player, terms));
        }
        collections.submit(scheduler().async(), () -> guarded(() -> run(terms, online)));
    }

    /** Tells a returning player what was collected while they were away. */
    public void joined(Player player) {
        String uuid = player.getUniqueId().toString();
        scheduler().async().execute(() -> guarded(() -> tell(uuid, true)));
    }

    /** Records when the player was last online and whether they were exempt then. */
    public void left(Player player) {
        String uuid = player.getUniqueId().toString();
        written.remove(uuid);
        WealthTaxTerms terms = terms();
        if (terms == null) {
            return;
        }
        boolean exempt = isExempt(player, terms);
        long now = clock.getAsLong();
        scheduler().async().execute(() -> guarded(() -> see(uuid, exempt, now)));
    }

    /** @return null while no wealth tax is collected: switched off, or a setting cannot be used */
    private WealthTaxTerms terms() {
        return config.isTaxEnabled() && config.isWealthTaxEnabled() ? WealthTaxTerms.from(config) : null;
    }

    private static boolean isExempt(Player player, WealthTaxTerms terms) {
        return !terms.exemptPermission().isEmpty() && player.hasPermission(terms.exemptPermission());
    }

    private Scheduler scheduler() {
        return owner.getBeanRegistry().getBean(Scheduler.class);
    }

    private void guarded(Runnable work) {
        try {
            work.run();
        } catch (RuntimeException failure) {
            if (!owner.isUnloading()) {
                owner.getLogger().error(EconomyText.plain(messages, "economy.log.wealth_tax.failed",
                        Arg.string("reason", String.valueOf(failure.getMessage()))));
            }
        }
    }

    /** @param online the players on this server and whether each holds the exemption permission */
    void run(WealthTaxTerms terms, Map<String, Boolean> online) {
        long now = clock.getAsLong();
        online.forEach((uuid, exempt) -> {
            Seen last = written.get(uuid);
            if (last == null || last.exempt() != exempt || now - last.at() >= SEEN_AGAIN_MILLIS) {
                see(uuid, exempt, now);
                written.put(uuid, new Seen(exempt, now));
            }
        });
        WealthTaxStateEntity state = states.getById(STATE_ID);
        if (state == null) {
            atomically(() -> startCounting(now));
            return;
        }
        boolean due = now - state.getStartedAt() >= terms.intervalMillis();
        if (state.isFinished()) {
            announce(state.getCycle(), online);
            if (!due) {
                return;
            }
        } else if (now - state.getProgressAt() < STALE_MILLIS) {
            return;
        }
        // An unfinished collection whose successor is already due is replaced by it, not followed by it.
        if (due) {
            state.setCycle(state.getCycle() + 1);
            state.setStartedAt(now);
            state.setFinished(false);
        }
        state.setProgressAt(now);
        // The next check announces it, to those online then: a player may join while this one runs.
        if (save(state)) {
            collect(state, terms, online, now);
        }
    }

    private Void startCounting(long now) {
        if (states.getById(STATE_ID) == null) {
            WealthTaxStateEntity state = new WealthTaxStateEntity();
            state.setId(STATE_ID);
            state.setStartedAt(now);
            state.setProgressAt(now);
            state.setFinished(true);
            states.insert(state);
        }
        return null;
    }

    /** @return false when another server wrote the row since it was read */
    private boolean save(WealthTaxStateEntity state) {
        long read = state.getVersion();
        state.setVersion(read + 1);
        return atomically(() -> states.updateIf(state, where("version", read)));
    }

    private void collect(WealthTaxStateEntity state, WealthTaxTerms terms, Map<String, Boolean> online, long now) {
        Map<String, WealthTaxPlayerEntity> records = new HashMap<>();
        for (WealthTaxPlayerEntity player : WalletScan.read(players, owner::isUnloading)) {
            records.put(player.getId(), player);
        }
        List<String> failed = new ArrayList<>();
        String reason = null;
        for (PlayerAccountEntity account : WalletScan.read(accounts, owner::isUnloading)) {
            if (owner.isUnloading()) {
                return;
            }
            if (clock.getAsLong() - state.getProgressAt() >= BEAT_MILLIS) {
                state.setProgressAt(clock.getAsLong());
                if (!save(state)) {
                    return;
                }
            }
            if (!isTaxable(records.get(account.getUuid()), online.get(account.getUuid()), terms, now)
                    || terms.tax(account.getCash(), account.getBank()).signum() <= 0) {
                continue;
            }
            try {
                atomically(() -> charge(account.getId(), state.getCycle(), terms));
            } catch (RuntimeException failure) {
                failed.add(account.getPlayerName());
                reason = reason == null ? String.valueOf(failure.getMessage()) : reason;
            }
        }
        // A scan stopped by an unload is incomplete; the next start finishes the collection.
        if (owner.isUnloading()) {
            return;
        }
        state.setFinished(true);
        if (save(state)) {
            logResult(state.getCycle(), failed, reason);
        }
    }

    private static boolean isTaxable(WealthTaxPlayerEntity record, Boolean exemptOnline, WealthTaxTerms terms, long now) {
        if (exemptOnline != null) {
            return !exemptOnline;
        }
        if (record == null) {
            return terms.inactiveMillis() < 0;
        }
        return !record.isExempt()
                && (terms.inactiveMillis() < 0 || now - record.getLastSeen() <= terms.inactiveMillis());
    }

    /** One player's share of a collection; runs in a transaction and does nothing when already charged. */
    private Void charge(String accountId, long cycle, WealthTaxTerms terms) throws IllegalAccessException {
        PlayerAccountEntity account = accounts.getById(accountId);
        if (account == null) {
            return null;
        }
        WealthTaxPlayerEntity record = players.getById(account.getUuid());
        double cash = account.getCash();
        double bank = account.getBank();
        BigDecimal tax = terms.tax(cash, bank);
        if (record != null && record.getTaxedCycle() >= cycle || tax.signum() <= 0) {
            return null;
        }
        BigDecimal fromCash = tax.min(BigDecimal.valueOf(Math.max(cash, 0)));
        BigDecimal fromBank = tax.subtract(fromCash);
        account.setCash(BigDecimal.valueOf(cash).subtract(fromCash).doubleValue());
        account.setBank(BigDecimal.valueOf(bank).subtract(fromBank).doubleValue());
        if (!accounts.updateIf(account, where("cash", cash), where("bank", bank))) {
            throw new Contended(contended());
        }
        change(account.getUuid(), record, row -> {
            row.setTaxedCycle(cycle);
            row.setTaxedAmount(tax.doubleValue());
            row.setNoticeCount(row.getNoticeCount() + 1);
            row.setNoticeCash(add(row.getNoticeCash(), fromCash.doubleValue()));
            row.setNoticeBank(add(row.getNoticeBank(), fromBank.doubleValue()));
        });
        if (!treasury.depositToTreasury(tax.doubleValue(), owner.getCurrencyManager().getPrimaryCurrencyId())) {
            throw new Contended(treasury.isLastWriteBusy() ? contended()
                    : EconomyText.plain(messages, "economy.error.invalid_amount"));
        }
        return null;
    }

    /** Adds up what the players' records say, so the line is right for a collection finished after a restart. */
    private void logResult(long cycle, List<String> failed, String reason) {
        int count = 0;
        BigDecimal total = BigDecimal.ZERO;
        for (WealthTaxPlayerEntity player : WalletScan.read(players, owner::isUnloading)) {
            if (player.getTaxedCycle() == cycle) {
                count++;
                total = total.add(BigDecimal.valueOf(player.getTaxedAmount()));
            }
        }
        owner.getLogger().info(EconomyText.plain(messages, "economy.log.wealth_tax.collected",
                Arg.string("players", String.valueOf(count)), money("amount", total.doubleValue())));
        if (!failed.isEmpty()) {
            String names = String.join(", ", failed.subList(0, Math.min(failed.size(), NAMES_LOGGED)));
            owner.getLogger().error(EconomyText.plain(messages, "economy.log.wealth_tax.players_failed",
                    Arg.string("players", String.valueOf(failed.size())),
                    Arg.string("names", failed.size() > NAMES_LOGGED ? names + ", ..." : names),
                    Arg.string("reason", reason)));
        }
    }

    /** Tells this server's online players about a collection, whichever server ran it. */
    private void announce(long cycle, Map<String, Boolean> online) {
        if (announced == cycle) {
            return;
        }
        for (String uuid : online.keySet()) {
            tell(uuid, false);
        }
        announced = cycle;
    }

    private void tell(String uuid, boolean returning) {
        WealthTaxPlayerEntity pending = players.getById(uuid);
        if (pending == null || pending.getNoticeCount() == 0 || owner.isUnloading()) {
            return;
        }
        // Taken before it is shown, so that two servers or two events cannot both show it.
        Notice notice = atomically(() -> {
            WealthTaxPlayerEntity row = players.getById(uuid);
            Notice taken = new Notice(row.getNoticeCount(), row.getNoticeCash(), row.getNoticeBank());
            change(uuid, row, r -> {
                r.setNoticeCount(0);
                r.setNoticeCash(0);
                r.setNoticeBank(0);
            });
            return taken;
        });
        if (notice.count() == 0) {
            return;
        }
        try {
            scheduler().global().execute(() -> {
                Player player = Bukkit.getPlayer(UUID.fromString(uuid));
                if (player != null) {
                    show(player, notice, returning);
                } else {
                    // Left meanwhile: keep it for the next login.
                    scheduler().async().execute(() -> guarded(() -> giveBack(uuid, notice)));
                }
            });
        } catch (RejectedExecutionException unloading) {
            giveBack(uuid, notice);
        }
    }

    private void show(Player player, Notice notice, boolean returning) {
        double total = add(notice.cash(), notice.bank());
        if (returning || notice.count() > 1) {
            EconomyText.send(messages, player, "economy.wealth_tax.collected_offline",
                    Arg.string("count", String.valueOf(notice.count())), money("amount", total));
        } else {
            EconomyText.send(messages, player, "economy.wealth_tax.collected",
                    money("amount", total), money("cash", notice.cash()), money("bank", notice.bank()));
        }
    }

    private void giveBack(String uuid, Notice notice) {
        atomically(() -> change(uuid, players.getById(uuid), row -> {
            row.setNoticeCount(row.getNoticeCount() + notice.count());
            row.setNoticeCash(add(row.getNoticeCash(), notice.cash()));
            row.setNoticeBank(add(row.getNoticeBank(), notice.bank()));
        }));
    }

    private void see(String uuid, boolean exempt, long at) {
        atomically(() -> change(uuid, players.getById(uuid), row -> {
            row.setLastSeen(Math.max(row.getLastSeen(), at));
            row.setExempt(exempt);
        }));
    }

    /** Writes {@code read} (null: a new row) as {@code change} leaves it, if nobody else wrote it since. */
    private Void change(String uuid, WealthTaxPlayerEntity read, Consumer<WealthTaxPlayerEntity> change) {
        if (read == null) {
            WealthTaxPlayerEntity row = new WealthTaxPlayerEntity();
            row.setId(uuid);
            change.accept(row);
            players.insert(row);
            return null;
        }
        long version = read.getVersion();
        change.accept(read);
        read.setVersion(version + 1);
        if (!players.updateIf(read, where("version", version))) {
            throw new Contended(contended());
        }
        return null;
    }

    /**
     * Runs {@code work} in one storage transaction, again when it fails: a new transaction reads the rows
     * afresh, and every caller decides from what it reads, so a commit that reported an error but was
     * stored is not repeated.
     */
    private <R> R atomically(Callable<R> work) {
        for (int attempt = 1; ; attempt++) {
            try (var ignored = SqliteWrites.acquire(accounts)) {
                return players.transaction(work);
            } catch (Exception failure) {
                if (attempt >= MAX_ATTEMPTS) {
                    throw failure instanceof RuntimeException unchecked ? unchecked
                            : new DataAccessException(ErrorCode.TRANSACTION_FAILED, failure.getMessage(), failure);
                }
            }
        }
    }

    private String contended() {
        return EconomyText.plain(messages, "economy.log.write_contended");
    }

    private Arg money(String name, double amount) {
        return Arg.component(name, LegacyConfigText.text(economyService.formatAmount(amount)));
    }

    private static double add(double a, double b) {
        return BigDecimal.valueOf(a).add(BigDecimal.valueOf(b)).doubleValue();
    }

    private static WhereCondition where(String column, Object value) {
        return WhereCondition.builder().column(column).value(value).build();
    }
}
