package com.ultikits.plugins.economy.config;

import com.ultikits.plugins.economy.text.EconomyText;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.ultitools.text.Messages;
import com.ultikits.ultitools.text.Text;
import com.ultikits.ultitools.interfaces.ConfigChangeListener;
import com.ultikits.ultitools.interfaces.impl.logger.PluginLogger;

import java.math.BigDecimal;

/**
 * Keeps configuration values inside the values the module can use. {@code interest.rate} and
 * {@code interest.max-interest} (maintainer decision 2026-09-27, UltiKits/UltiEconomy#29): the rate is
 * a fraction per payment from 0 to 1, and the cap is -1 (no cap) or at least 0. A value outside its range is not used -- a typo
 * such as {@code rate: 3} would pay 300% of every bank balance per payment -- so the declared default
 * is used instead, with a warning that names the key, the value as written and the default. The
 * operator's file is not changed. The check runs when the module loads and again every time the
 * framework reloads the file.
 * <p>
 * The same rule covers {@code tax.transaction-tax.rate}, the fraction of a transfer kept as tax: from 0
 * to 1. A negative rate credited the recipient more than the payer paid, creating money, and a rate
 * above 1 credited the recipient a negative amount.
 * <p>
 * And {@code bank.max-balance}, the primary currency's bank cap: -1 (no cap) or above 0
 * (UltiKits/UltiEconomy#35). Every reader checks the cap as "above 0", so 0 and every other negative
 * used to mean "no cap" silently, while the setting documents only -1.
 */
public final class ConfigRanges {

    private static final String RUNTIME_NAME = "UltiTools-Economy";

    private ConfigRanges() {
    }

    /**
     * Checks every ranged value now and again after every reload of the file.
     *
     * @param config the module's configuration, as the framework loaded it
     * @param logger the module's logger
     * @param messages the module catalogue
     * @return the listener that re-checks after a reload, for the module to remove on unload
     */
    public static ConfigChangeListener watch(EconomyConfig config, PluginLogger logger, Messages messages) {
        return watch(config, logger, messages, "primary");
    }

    public static ConfigChangeListener watch(EconomyConfig config, PluginLogger logger, Messages messages,
                                             String primaryCurrencyId) {
        enforce(config, logger, messages, primaryCurrencyId);
        ConfigChangeListener listener = changed -> enforce(config, logger, messages, primaryCurrencyId);
        config.addChangeListener(listener);
        return listener;
    }

    /**
     * Warns once for each value outside its range. The value is not changed: {@link EconomyConfig}'s
     * getters answer the declared default while the file's value is outside its range, so the module
     * never uses it, and a save of the file writes back what the operator wrote.
     */
    static void enforce(EconomyConfig config, PluginLogger logger, Messages messages) {
        enforce(config, logger, messages, "primary");
    }

    private static void enforce(EconomyConfig config, PluginLogger logger, Messages messages, String primaryCurrencyId) {
        double cash = config.writtenInitialCash();
        if (!EconomyConfig.isUsableInitialCash(cash)) {
            warn(config, logger, messages, "initial-cash (" + primaryCurrencyId + ")", cash,
                    Text.of(messages.key("economy.warn.range_initial_cash")), EconomyConfig.DEFAULT_INITIAL_CASH);
        }
        double rate = config.writtenInterestRate();
        if (!EconomyConfig.isUsableFraction(rate)) {
            warn(config, logger, messages, "interest.rate", rate, Text.of(messages.key("economy.warn.range_interest_rate")),
                    EconomyConfig.DEFAULT_INTEREST_RATE);
        }
        double cap = config.writtenMaxInterest();
        if (!EconomyConfig.isUsableCap(cap)) {
            warn(config, logger, messages, "interest.max-interest", cap, Text.of(messages.key("economy.warn.range_max_interest")),
                    EconomyConfig.DEFAULT_MAX_INTEREST);
        }
        double bankCap = config.writtenMaxBankBalance();
        if (!EconomyConfig.isUsableBankCap(bankCap)) {
            warn(config, logger, messages, "bank.max-balance", bankCap, Text.of(messages.key("economy.warn.range_max_bank_balance")),
                    EconomyConfig.DEFAULT_MAX_BANK_BALANCE);
        }
        double taxRate = config.writtenTransactionTaxRate();
        if (!EconomyConfig.isUsableFraction(taxRate)) {
            warn(config, logger, messages, "tax.transaction-tax.rate", taxRate,
                    Text.of(messages.key("economy.warn.range_transaction_tax_rate")), EconomyConfig.DEFAULT_TRANSACTION_TAX_RATE);
        }
        enforceWealthTax(config, logger, messages);
    }

    /** These settings have no fallback, see {@link WealthTaxTerms}: the tax is not collected until they are corrected. */
    private static void enforceWealthTax(EconomyConfig config, PluginLogger logger, Messages messages) {
        Object interval = config.getWealthTaxInterval();
        if (WealthTaxTerms.interval(interval) == null) {
            warnWealthTax(config, logger, messages, "interval", String.valueOf(interval),
                    Text.of(messages.key("economy.warn.range_wealth_tax_interval")));
        }
        Object days = config.getWealthTaxInactiveDays();
        if (WealthTaxTerms.inactiveDays(days) == null) {
            warnWealthTax(config, logger, messages, "inactive-days", String.valueOf(days),
                    Text.of(messages.key("economy.warn.range_wealth_tax_inactive_days")));
        }
        if (!(config.getWealthTaxExemptPermission() instanceof String)) {
            warnWealthTax(config, logger, messages, "exempt-permission", String.valueOf(config.getWealthTaxExemptPermission()),
                    Text.of(messages.key("economy.warn.range_wealth_tax_exempt_permission")));
        }
        String bracket = WealthTaxTerms.unusableBracket(config.getWealthTaxBrackets());
        if (bracket != null) {
            warnWealthTax(config, logger, messages, "brackets", bracket,
                    Text.of(messages.key("economy.warn.range_wealth_tax_brackets")));
        }
        if (config.isWealthTaxEnabled() && !config.isTaxEnabled()) {
            logger.warn(EconomyText.plain(messages, "economy.warn.wealth_tax_master_off",
                    Arg.string("file", String.valueOf(config.getConfigFilePath())), Arg.string("module", RUNTIME_NAME)));
        }
    }

    private static void warnWealthTax(EconomyConfig config, PluginLogger logger, Messages messages, String key,
                                      String written, Text range) {
        logger.warn(EconomyText.plain(messages, "economy.warn.wealth_tax_unusable",
                Arg.string("setting", "wealth-tax." + key), Arg.string("file", String.valueOf(config.getConfigFilePath())),
                Arg.string("value", written), Arg.text("range", range),
                Arg.string("module", RUNTIME_NAME)));
    }

    private static void warn(EconomyConfig config, PluginLogger logger, Messages messages, String key,
                             double written, Text range, double fallback) {
        logger.warn(EconomyText.plain(messages, "economy.warn.value_out_of_range", Arg.string("setting", String.valueOf(key)), Arg.string("file", String.valueOf(config.getConfigFilePath())), Arg.string("value", String.valueOf(plain(written))), Arg.text("range", range), Arg.string("default", String.valueOf(plain(fallback))), Arg.string("module", String.valueOf(RUNTIME_NAME))));
    }

    /** A number as an operator would write it: no trailing zeros, no exponent. */
    private static String plain(double value) {
        if (Double.isNaN(value) || Double.isInfinite(value)) {
            return String.valueOf(value);
        }
        return BigDecimal.valueOf(value).stripTrailingZeros().toPlainString();
    }
}
