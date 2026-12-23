package com.ultikits.plugins.economy.text;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class AmountFormat {
    private AmountFormat() {
    }

    /**
     * {@code amount} without the tail binary arithmetic leaves, so that 301.09999999999997 is 301.1 (#119).
     * A double holds 15 digits reliably; more than 6 decimals are never needed, and from fewer than 3 a real
     * part of a cent could look like a whole one.
     */
    public static BigDecimal withoutTail(double amount) {
        BigDecimal stored = BigDecimal.valueOf(amount);
        int decimals = 15 - (stored.precision() - stored.scale());
        return stored.setScale(Math.clamp(decimals, 3, 6), RoundingMode.HALF_UP);
    }

    /** Keep fractional cents in storage without displaying them as spendable cents. */
    public static Number truncate(double amount) {
        return Double.isFinite(amount) ? withoutTail(amount).setScale(2, RoundingMode.DOWN) : amount;
    }

    public static String plain(double amount) {
        return String.format("%.2f", truncate(amount));
    }
}
