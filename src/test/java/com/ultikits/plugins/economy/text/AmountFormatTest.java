package com.ultikits.plugins.economy.text;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.util.Random;

import static org.assertj.core.api.Assertions.assertThat;

class AmountFormatTest {

    @ParameterizedTest
    @CsvSource({
            // a tail is not a missing cent
            "301.09999999999997, 301.10", "0.19999999999999998, 0.20", "956.7399999999998, 956.74",
            "1000.3000000000001, 1000.30", "-0.19999999999999998, -0.20", "0, 0.00",
            // a part of a cent is never shown as a whole one (#77)
            "301.099, 301.09", "0.196, 0.19", "0.1999, 0.19", "999999999.999, 999999999.99",
            "1000000000000.099, 1000000000000.09", "1e20, 100000000000000000000.00"
    })
    void showsWholeCentsOnly(double stored, String shown) {
        assertThat(AmountFormat.truncate(stored).toString()).isEqualTo(shown);
    }

    /** Binary income and spending, as Vault callers cause them, must not hide a cent the player owns. */
    @ParameterizedTest
    @ValueSource(longs = {1_000, 100_000, 10_000_000, 1_000_000_000L, 10_000_000_000L, 100_000_000_000L})
    void ordinaryIncomeAndSpendingHidesNoCent(long start) {
        Random random = new Random(start);
        int wrong = 0;
        for (int i = 0; i < 2000; i++) {
            BigDecimal owned = BigDecimal.valueOf(start * 100 + random.nextInt(100000), 2);
            double stored = owned.doubleValue();
            for (int n = 0; n < 10; n++) {
                BigDecimal in = BigDecimal.valueOf(1 + random.nextInt(9999), 2);
                BigDecimal out = BigDecimal.valueOf(1 + random.nextInt(5000), 2);
                stored = stored + in.doubleValue() - out.doubleValue();
                owned = owned.add(in).subtract(out);
            }
            wrong += AmountFormat.truncate(stored).equals(owned) ? 0 : 1;
        }
        assertThat(wrong).as("balances shown with a wrong cent out of 2000").isZero();
    }

    @Test
    void nonFiniteAmountsAreLeftAlone() {
        assertThat(AmountFormat.truncate(Double.POSITIVE_INFINITY)).isEqualTo(Double.POSITIVE_INFINITY);
        assertThat(AmountFormat.truncate(Double.NaN)).isEqualTo(Double.NaN);
    }
}
