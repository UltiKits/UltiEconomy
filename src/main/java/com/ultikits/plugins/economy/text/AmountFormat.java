package com.ultikits.plugins.economy.text;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class AmountFormat {
    /** From here on a double has too few reliable decimals to tell a tail from money. */
    private static final double VERY_LARGE = 100_000_000_000.0;

    private AmountFormat() {
    }

    /**
     * {@code amount} without the tail binary arithmetic leaves, so that 301.09999999999997 is 301.1 (#119).
     * A double holds 15 digits reliably; more than 6 decimals are never needed, and from fewer than 3 a real
     * part of a cent could look like a whole one.
     */
    public static BigDecimal withoutTail(double amount) {
        return rounded(BigDecimal.valueOf(amount), RoundingMode.HALF_UP);
    }

    private static BigDecimal rounded(BigDecimal amount, RoundingMode mode) {
        return amount.setScale(Math.clamp(15 - (amount.precision() - amount.scale()), 3, 6), mode);
    }

    /**
     * What a stored balance or an incoming amount stands for (UltiKits/UltiEconomy#120): {@link #withoutTail}
     * below 100 billion, the number itself from there on. Every sum and comparison of money uses this, so a
     * balance stored with a tail by an earlier version needs no migration.
     */
    public static double clean(double amount) {
        return Math.abs(amount) < VERY_LARGE ? withoutTail(amount).doubleValue() : amount;
    }

    /**
     * The sum of two clean amounts; not finite when the plain sum is not. Decimals a balance of that size does
     * not keep are rounded down: rounding to the nearest would create money when it is moved back and forth.
     */
    public static double sum(double a, double b) {
        double plain = a + b;
        if (!Double.isFinite(plain)) {
            return plain;
        }
        BigDecimal exact = BigDecimal.valueOf(clean(a)).add(BigDecimal.valueOf(clean(b)));
        double nearest = exact.doubleValue();
        return Math.abs(nearest) < VERY_LARGE ? rounded(exact, RoundingMode.FLOOR).doubleValue() : nearest;
    }

    /** Whether {@code amount} is a number that is 0 only when written so, not because a balance cannot keep it. */
    public static boolean isUsable(double amount) {
        return Double.isFinite(amount) && (amount == 0 || clean(amount) != 0);
    }

    /** Whether {@code balance} is really less than {@code amount}, not just by a tail. */
    public static boolean isLess(double balance, double amount) {
        return clean(balance) < clean(amount);
    }

    /** Keep fractional cents in storage without displaying them as spendable cents. */
    public static Number truncate(double amount) {
        return Double.isFinite(amount) ? withoutTail(amount).setScale(2, RoundingMode.DOWN) : amount;
    }

    public static String plain(double amount) {
        return String.format("%.2f", truncate(amount));
    }
}
