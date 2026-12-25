package com.ultikits.plugins.placeholderapi.economy;

import com.ultikits.plugins.economy.text.AmountFormat;
import com.ultikits.plugins.economy.service.CurrencyManager;
import com.ultikits.plugins.economy.service.EconomyService;
import com.ultikits.plugins.economy.service.LeaderboardService;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;

/**
 * UltiEconomy's PlaceholderAPI expansion ({@code %ultieconomy_...%}).
 * <p>
 * This class lives outside {@code com.ultikits.plugins.economy} on purpose. At load the framework's
 * component scan loads every class under the module's scan package, and a class extending
 * {@link PlaceholderExpansion} cannot be loaded on a server without PlaceholderAPI, which left a
 * class-load error in the boot log of every such server. Here it is loaded only when
 * {@code UltiEconomy#registerSelf} creates it, after checking that PlaceholderAPI is installed
 * (UltiKits/UltiEconomy#20).
 */
public class EconomyPlaceholderExpansion extends PlaceholderExpansion {

    private static final List<String> CURRENCY_TYPES = List.of("cash", "bank", "total", "cash_formatted", "rank");

    private final EconomyService economyService;
    private final LeaderboardService leaderboardService;
    private final CurrencyManager currencyManager;

    public EconomyPlaceholderExpansion(EconomyService economyService,
                                      LeaderboardService leaderboardService,
                                      CurrencyManager currencyManager) {
        this.economyService = economyService;
        this.leaderboardService = leaderboardService;
        this.currencyManager = currencyManager;
    }

    public EconomyPlaceholderExpansion(EconomyService economyService,
                                      LeaderboardService leaderboardService) {
        this(economyService, leaderboardService, null);
    }

    @Override
    public @NotNull String getIdentifier() {
        return "ultieconomy";
    }

    @Override
    public @NotNull String getAuthor() {
        return "wisdomme";
    }

    @Override
    public @NotNull String getVersion() {
        return "1.0.0";
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public @Nullable String onRequest(OfflinePlayer player, @NotNull String params) {
        if (player == null) {
            return "";
        }

        // Check for currency-prefixed placeholders: <currencyId>_<type>. The type is read from the end, because
        // an id may contain underscores itself. No type ends in "_" and another type, so there is one reading.
        if (currencyManager != null) {
            for (String type : CURRENCY_TYPES) {
                int idLength = params.length() - type.length() - 1;
                if (idLength > 0 && params.charAt(idLength) == '_'
                        && params.regionMatches(true, idLength + 1, type, 0, type.length())) {
                    String currencyId = configuredId(params.substring(0, idLength));
                    if (currencyId != null) {
                        return handleCurrencyPlaceholder(player, currencyId, type);
                    }
                }
            }
        }

        String param = params.toLowerCase(Locale.ROOT);
        switch (param) {
            case "cash":
                return AmountFormat.plain(economyService.getCash(player.getUniqueId()));
            case "bank":
                return AmountFormat.plain(economyService.getBank(player.getUniqueId()));
            case "total":
                return AmountFormat.plain(economyService.getTotalWealth(player.getUniqueId()));
            case "cash_formatted":
                return economyService.formatAmount(economyService.getCash(player.getUniqueId()));
            case "rank":
                int rank = leaderboardService.getPlayerRank(player.getUniqueId());
                return rank > 0 ? String.valueOf(rank) : "-";
            default:
                return handleTopPlaceholder(param);
        }
    }

    /** The exact id; else the lowercase one, so that any spelling of a lowercase id works. Null when neither exists. */
    private String configuredId(String typed) {
        if (currencyManager.hasCurrency(typed)) {
            return typed;
        }
        String lowercase = typed.toLowerCase(Locale.ROOT);
        return currencyManager.hasCurrency(lowercase) ? lowercase : null;
    }

    private String handleCurrencyPlaceholder(OfflinePlayer player, String currencyId, String type) {
        switch (type) {
            case "cash":
                return AmountFormat.plain(economyService.getCash(player.getUniqueId(), currencyId));
            case "bank":
                return AmountFormat.plain(economyService.getBank(player.getUniqueId(), currencyId));
            case "total":
                return AmountFormat.plain(economyService.getTotalWealth(player.getUniqueId(), currencyId));
            case "cash_formatted":
                return economyService.formatAmount(economyService.getCash(player.getUniqueId(), currencyId), currencyId);
            case "rank":
                int rank = leaderboardService.getPlayerRank(player.getUniqueId(), currencyId);
                return rank > 0 ? String.valueOf(rank) : "-";
            default:
                return null;
        }
    }

    private String handleTopPlaceholder(String param) {
        if (param.startsWith("top_name_")) {
            return getTopName(param.substring("top_name_".length()));
        }
        if (param.startsWith("top_balance_")) {
            return getTopBalance(param.substring("top_balance_".length()));
        }
        return null;
    }

    private String getTopName(String indexStr) {
        int index = parseIndex(indexStr);
        if (index < 1) {
            return "-";
        }
        List<LeaderboardService.LeaderboardEntry> top = leaderboardService.getTopPlayers(index);
        if (top.size() < index) {
            return "-";
        }
        return top.get(index - 1).getPlayerName();
    }

    private String getTopBalance(String indexStr) {
        int index = parseIndex(indexStr);
        if (index < 1) {
            return "0.00";
        }
        List<LeaderboardService.LeaderboardEntry> top = leaderboardService.getTopPlayers(index);
        if (top.size() < index) {
            return "0.00";
        }
        return AmountFormat.plain(top.get(index - 1).getTotalWealth());
    }

    private int parseIndex(String str) {
        try {
            return Integer.parseInt(str);
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}
