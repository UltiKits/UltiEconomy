package com.ultikits.plugins.economy.config;

import com.ultikits.plugins.economy.text.AmountFormat;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * The {@code wealth-tax.*} settings as one collection uses them. Unlike the module's other settings an
 * unusable value has no fallback: taking money by a rate the operator did not write is worse than not
 * collecting, so {@link #from} returns null and {@link ConfigRanges} names the setting.
 *
 * @param intervalMillis time between two collections
 * @param inactiveMillis how long after a player was last online they are still taxed; -1 for always
 * @param exemptPermission who holds it is not taxed; empty for nobody
 * @param brackets       ascending; each rate applies to the wealth between its {@code above} and the next
 */
public record WealthTaxTerms(long intervalMillis, long inactiveMillis, String exemptPermission, List<Bracket> brackets) {

    static final int MIN_INTERVAL_SECONDS = 60;

    /** The part of a player's wealth above {@code above} is taxed at {@code rate}, up to the next bracket. */
    public record Bracket(BigDecimal above, BigDecimal rate) {
    }

    /** @return the terms, or null when any setting cannot be used as written */
    public static WealthTaxTerms from(EconomyConfig config) {
        Long interval = interval(config.getWealthTaxInterval());
        Long days = inactiveDays(config.getWealthTaxInactiveDays());
        List<Bracket> brackets = new ArrayList<>();
        if (interval == null || days == null || !(config.getWealthTaxExemptPermission() instanceof String exempt)
                || readBrackets(config.getWealthTaxBrackets(), brackets) != null) {
            return null;
        }
        return new WealthTaxTerms(TimeUnit.SECONDS.toMillis(interval),
                days == -1 ? -1 : TimeUnit.DAYS.toMillis(days), exempt, List.copyOf(brackets));
    }

    /** @return the seconds, or null when {@code written} cannot be used */
    static Long interval(Object written) {
        Long seconds = whole(written);
        return seconds != null && seconds >= MIN_INTERVAL_SECONDS ? seconds : null;
    }

    /** @return the days, or null when {@code written} cannot be used */
    static Long inactiveDays(Object written) {
        Long days = whole(written);
        return days != null && (days == -1 || days >= 1) ? days : null;
    }

    private static Long whole(Object written) {
        try {
            return new BigDecimal(String.valueOf(written)).longValueExact();
        } catch (ArithmeticException | NumberFormatException notWhole) {
            return null;
        }
    }

    /** @return the first part of {@code written} that cannot be used, as text; null when all of it can */
    static String unusableBracket(Object written) {
        return readBrackets(written, new ArrayList<>());
    }

    private static String readBrackets(Object written, List<Bracket> into) {
        if (!(written instanceof List<?> entries) || entries.isEmpty()) {
            return String.valueOf(written);
        }
        for (Object entry : entries) {
            if (!(entry instanceof Map<?, ?> values) || values.size() != 2
                    || !(values.get("above") instanceof Number above) || !(values.get("rate") instanceof Number rate)
                    || !(above.doubleValue() >= 0) || Double.isInfinite(above.doubleValue())
                    || !EconomyConfig.isUsableFraction(rate.doubleValue())) {
                return String.valueOf(entry);
            }
            Bracket bracket = new Bracket(new BigDecimal(above.toString()), new BigDecimal(rate.toString()));
            if (!into.isEmpty() && bracket.above().compareTo(into.getLast().above()) <= 0) {
                return String.valueOf(entry);
            }
            into.add(bracket);
        }
        return null;
    }

    /** The tax on one wallet, rounded down to 0.01; never more than {@code cash + bank}. */
    public BigDecimal tax(double cash, double bank) {
        BigDecimal tax = BigDecimal.ZERO;
        if (Double.isFinite(cash) && Double.isFinite(bank)) {
            BigDecimal wealth = BigDecimal.valueOf(AmountFormat.clean(cash)).add(BigDecimal.valueOf(AmountFormat.clean(bank)));
            for (int i = 0; i < brackets.size() && wealth.compareTo(brackets.get(i).above()) > 0; i++) {
                Bracket bracket = brackets.get(i);
                BigDecimal top = i + 1 < brackets.size() ? wealth.min(brackets.get(i + 1).above()) : wealth;
                tax = tax.add(top.subtract(bracket.above()).multiply(bracket.rate()));
            }
        }
        return tax.setScale(2, RoundingMode.DOWN);
    }
}
