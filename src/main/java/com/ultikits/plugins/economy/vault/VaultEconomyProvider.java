package com.ultikits.plugins.economy.vault;

import com.ultikits.plugins.economy.text.AmountFormat;
import com.ultikits.plugins.economy.text.EconomyText;
import com.ultikits.ultitools.text.Messages;
import com.ultikits.plugins.economy.config.EconomyConfig;
import com.ultikits.plugins.economy.service.EconomyService;
import com.ultikits.ultitools.abstracts.UltiToolsPlugin;
import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.economy.EconomyResponse;
import net.milkbowl.vault.economy.EconomyResponse.ResponseType;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;

import java.util.Collections;
import java.util.List;

/**
 * Vault Economy adapter that delegates all operations to EconomyService.
 * Implements Economy directly (not AbstractEconomy) since our service is UUID-based.
 * The deprecated name-based methods act on the player the server already knows under that name (online,
 * or in its player cache) and refuse any other name: Bukkit's full lookup may ask Mojang and block the
 * calling thread, and in offline mode it makes up an identity for any name (UltiKits/UltiEconomy#75).
 * Vault's "bank" methods (shared/guild banks) are NOT_IMPLEMENTED — UltiEconomy's
 * bank feature is per-player, exposed through our own commands, not through Vault.
 * <p>
 * A failed response's error message is looked up in the module's catalogue: shop and sign plugins
 * show it to the player, so it follows the server's language.
 */
public class VaultEconomyProvider implements Economy {

    private final EconomyService economyService;
    private final EconomyConfig config;
    private final Messages messages;

    public VaultEconomyProvider(EconomyService economyService, EconomyConfig config, UltiToolsPlugin plugin) {
        this(economyService, config, EconomyText.messagesFor(plugin));
    }

    public VaultEconomyProvider(EconomyService economyService, EconomyConfig config, Messages messages) {
        this.economyService = economyService;
        this.config = config;
        this.messages = messages;
    }

    @Override
    public boolean isEnabled() {
        return true;
    }

    @Override
    public String getName() {
        return "UltiEconomy";
    }

    @Override
    public boolean hasBankSupport() {
        // Vault "bank" = shared/guild banks, not our per-player bank
        return false;
    }

    @Override
    public int fractionalDigits() {
        return 2;
    }

    @Override
    public String format(double amount) {
        return economyService.formatAmount(amount);
    }

    @Override
    public String currencyNamePlural() {
        return EconomyText.primaryCurrencyName(messages, config);
    }

    @Override
    public String currencyNameSingular() {
        return EconomyText.primaryCurrencyName(messages, config);
    }

    /**
     * The player the server already knows as {@code playerName}, without a network request; null when none.
     * The server's lookup ignores letter case. In offline mode {@code Steve} and {@code STEVE} are two players
     * with two accounts, so there the name must match exactly.
     */
    private static OfflinePlayer known(String playerName) {
        if (playerName == null || playerName.isBlank()) {
            return null;
        }
        OfflinePlayer player = Bukkit.getOfflinePlayerIfCached(playerName);
        return player == null || Bukkit.getOnlineMode() || playerName.equals(player.getName()) ? player : null;
    }

    private EconomyResponse unknownPlayer() {
        return new EconomyResponse(0, 0, ResponseType.FAILURE, EconomyText.plain(messages, "economy.error.player_not_found"));
    }

    // ========================
    // Account operations
    // ========================

    @Override
    public boolean hasAccount(OfflinePlayer player) {
        return economyService.hasAccount(player.getUniqueId());
    }

    @Override
    public boolean hasAccount(OfflinePlayer player, String worldName) {
        return hasAccount(player);
    }

    @Override
    public boolean hasAccount(String playerName) {
        OfflinePlayer player = known(playerName);
        return player != null && hasAccount(player);
    }

    @Override
    public boolean hasAccount(String playerName, String worldName) {
        return hasAccount(playerName);
    }

    @Override
    public boolean createPlayerAccount(OfflinePlayer player) {
        try {
            return economyService.createAccountIfAbsent(player.getUniqueId(), player.getName());
        } catch (EconomyService.InvalidInitialCashException ignored) {
            return false;
        }
    }

    @Override
    public boolean createPlayerAccount(OfflinePlayer player, String worldName) {
        return createPlayerAccount(player);
    }

    @Override
    public boolean createPlayerAccount(String playerName) {
        OfflinePlayer player = known(playerName);
        return player != null && createPlayerAccount(player);
    }

    @Override
    public boolean createPlayerAccount(String playerName, String worldName) {
        return createPlayerAccount(playerName);
    }

    // ========================
    // Balance operations
    // ========================

    @Override
    public double getBalance(OfflinePlayer player) {
        return economyService.getCash(player.getUniqueId());
    }

    @Override
    public double getBalance(OfflinePlayer player, String world) {
        return getBalance(player);
    }

    @Override
    public double getBalance(String playerName) {
        OfflinePlayer player = known(playerName);
        return player == null ? 0 : getBalance(player);
    }

    @Override
    public double getBalance(String playerName, String world) {
        return getBalance(playerName);
    }

    @Override
    public boolean has(OfflinePlayer player, double amount) {
        // An amount too small for any balance is refused by the withdrawal, so has() must not promise it.
        return (amount < 0 || AmountFormat.isUsable(amount)) && getBalance(player) >= AmountFormat.clean(amount);
    }

    @Override
    public boolean has(OfflinePlayer player, String worldName, double amount) {
        return has(player, amount);
    }

    @Override
    public boolean has(String playerName, double amount) {
        OfflinePlayer player = known(playerName);
        return player != null && has(player, amount);
    }

    @Override
    public boolean has(String playerName, String worldName, double amount) {
        return has(playerName, amount);
    }

    private EconomyResponse unchangedBalance(OfflinePlayer player) {
        var account = economyService.getAccount(player.getUniqueId());
        if (account == null) {
            return unknownPlayer();
        }
        return new EconomyResponse(0, AmountFormat.clean(account.getCash()), ResponseType.SUCCESS, "");
    }

    // ========================
    // Withdraw operations
    // ========================

    private EconomyResponse invalidAmount(double balance) {
        return new EconomyResponse(0, balance, ResponseType.FAILURE, EconomyText.plain(messages, "economy.error.invalid_amount"));
    }

    @Override
    public EconomyResponse withdrawPlayer(OfflinePlayer player, double amount) {
        if (!Double.isFinite(amount)) {
            return invalidAmount(getBalance(player));
        }
        if (amount == 0) {
            return unchangedBalance(player);
        }
        if (amount < 0) {
            return new EconomyResponse(amount, 0, ResponseType.FAILURE, EconomyText.plain(messages, "economy.vault.negative_withdraw"));
        }
        var written = economyService.takeCashWithBalance(player.getUniqueId(), amount);
        if (written.isPresent()) {
            return new EconomyResponse(AmountFormat.clean(amount), written.getAsDouble(), ResponseType.SUCCESS, "");
        }
        double balance = economyService.getCash(player.getUniqueId());
        if (economyService.isLastChangeInvalid()) {
            return invalidAmount(balance);
        }
        return new EconomyResponse(amount, balance, ResponseType.FAILURE, EconomyText.plain(messages,
                economyService.isLastChangeBusy() ? "economy.error.busy" : "economy.vault.insufficient_funds"));
    }

    @Override
    public EconomyResponse withdrawPlayer(OfflinePlayer player, String worldName, double amount) {
        return withdrawPlayer(player, amount);
    }

    @Override
    public EconomyResponse withdrawPlayer(String playerName, double amount) {
        OfflinePlayer player = known(playerName);
        return player == null ? unknownPlayer() : withdrawPlayer(player, amount);
    }

    @Override
    public EconomyResponse withdrawPlayer(String playerName, String worldName, double amount) {
        return withdrawPlayer(playerName, amount);
    }

    // ========================
    // Deposit operations
    // ========================

    @Override
    public EconomyResponse depositPlayer(OfflinePlayer player, double amount) {
        if (!Double.isFinite(amount)) {
            return invalidAmount(getBalance(player));
        }
        if (amount == 0) {
            return unchangedBalance(player);
        }
        if (amount < 0) {
            return new EconomyResponse(amount, 0, ResponseType.FAILURE, EconomyText.plain(messages, "economy.vault.negative_deposit"));
        }
        var written = economyService.addCashWithBalance(player.getUniqueId(), amount);
        if (written.isPresent()) {
            return new EconomyResponse(AmountFormat.clean(amount), written.getAsDouble(), ResponseType.SUCCESS, "");
        }
        double balance = economyService.getCash(player.getUniqueId());
        if (economyService.isLastChangeInvalid()) {
            return invalidAmount(balance);
        }
        return new EconomyResponse(amount, balance, ResponseType.FAILURE, EconomyText.plain(messages,
                economyService.isLastChangeBusy() ? "economy.error.busy" : "economy.vault.deposit_failed"));
    }

    @Override
    public EconomyResponse depositPlayer(OfflinePlayer player, String worldName, double amount) {
        return depositPlayer(player, amount);
    }

    @Override
    public EconomyResponse depositPlayer(String playerName, double amount) {
        OfflinePlayer player = known(playerName);
        return player == null ? unknownPlayer() : depositPlayer(player, amount);
    }

    @Override
    public EconomyResponse depositPlayer(String playerName, String worldName, double amount) {
        return depositPlayer(playerName, amount);
    }

    // ========================
    // Vault shared bank operations — NOT SUPPORTED
    // UltiEconomy's "bank" is per-player, not shared/guild banks.
    // ========================

    private EconomyResponse notImplemented() {
        return new EconomyResponse(0, 0, ResponseType.NOT_IMPLEMENTED, EconomyText.plain(messages, "economy.vault.no_shared_banks"));
    }

    @Override
    public EconomyResponse createBank(String name, String player) {
        return notImplemented();
    }

    @Override
    public EconomyResponse createBank(String name, OfflinePlayer player) {
        return notImplemented();
    }

    @Override
    public EconomyResponse deleteBank(String name) {
        return notImplemented();
    }

    @Override
    public EconomyResponse bankBalance(String name) {
        return notImplemented();
    }

    @Override
    public EconomyResponse bankHas(String name, double amount) {
        return notImplemented();
    }

    @Override
    public EconomyResponse bankWithdraw(String name, double amount) {
        return notImplemented();
    }

    @Override
    public EconomyResponse bankDeposit(String name, double amount) {
        return notImplemented();
    }

    @Override
    public EconomyResponse isBankOwner(String name, String playerName) {
        return notImplemented();
    }

    @Override
    public EconomyResponse isBankOwner(String name, OfflinePlayer player) {
        return notImplemented();
    }

    @Override
    public EconomyResponse isBankMember(String name, String playerName) {
        return notImplemented();
    }

    @Override
    public EconomyResponse isBankMember(String name, OfflinePlayer player) {
        return notImplemented();
    }

    @Override
    public List<String> getBanks() {
        return Collections.emptyList();
    }
}
