package com.ultikits.plugins.economy.commands;

import com.ultikits.plugins.economy.text.AmountFormat;

import java.math.BigDecimal;

final class CommandAmount {
    private CommandAmount() {
    }

    static double parse(String input) {
        BigDecimal typed = new BigDecimal(input);
        double amount = typed.doubleValue();
        // Compare the decimal value a balance would keep, ignoring trailing zeros and exponent notation.
        if (!Double.isFinite(amount) || BigDecimal.valueOf(AmountFormat.clean(amount)).compareTo(typed) != 0) {
            throw new NumberFormatException("Amount cannot be represented exactly");
        }
        return amount;
    }
}
