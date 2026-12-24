package com.ultikits.plugins.economy.service;

import com.ultikits.plugins.economy.config.WealthTaxTerms;
import com.ultikits.plugins.economy.entity.CurrencyBalanceEntity;
import com.ultikits.plugins.economy.entity.PlayerAccountEntity;
import com.ultikits.plugins.economy.entity.TreasuryEntity;
import com.ultikits.plugins.economy.testsupport.EconomyFixtures;
import com.ultikits.plugins.economy.testsupport.InMemoryDataOperator;
import com.ultikits.plugins.economy.testsupport.LiveEconomy;
import com.ultikits.plugins.economy.vault.VaultEconomyProvider;
import org.bukkit.OfflinePlayer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** UltiKits/UltiEconomy#120: a rounding tail is neither stored nor counted, and real money is never taken for one. */
class RoundingTailTest extends LiveEconomy {
    /** 0.20 as 0.30 - 0.10 left it in the database of 5.0.0 and earlier. */
    private static final double SHORT = 0.30 - 0.10;
    /** 0.30 as three times 0.10. */
    private static final double LONG = 0.1 * 3;

    private final EconomyTestWorld world = EconomyTestWorld.relational();
    private final UUID id = UUID.randomUUID();
    private final UUID other = UUID.randomUUID();
    private final OfflinePlayer player = mock(OfflinePlayer.class);
    private InMemoryDataOperator<TreasuryEntity> treasury;
    private TaxService taxes;
    private VaultEconomyProvider vault;

    @BeforeEach
    void setUp() {
        assertThat(SHORT).isLessThan(0.20);
        assertThat(LONG).isGreaterThan(0.30);
        world.config.setTaxEnabled(false);
        world.config.setMinDeposit(0);
        treasury = InMemoryDataOperator.relational("treasury", TreasuryEntity.class, world.crash);
        taxes = new TaxService(world.config, treasury);
        world.service.setTaxService(taxes);
        vault = new VaultEconomyProvider(world.service, world.config, world.plugin);
        when(player.getUniqueId()).thenReturn(id);
    }

    @ParameterizedTest
    @ValueSource(strings = {"coins", "gems"})
    void aResultIsStoredWithoutATail(String currency) {
        seed(currency, id, 0.30, 0.30);

        assertThat(world.service.takeCash(id, 0.10, currency)).isTrue();
        assertThat(world.service.takeBank(id, 0.10, currency)).isTrue();
        assertStored(currency, id, 0.2, 0.2);
        assertThat(world.service.addCash(id, 0.10, currency)).isTrue();
        assertThat(world.service.addBank(id, 0.10, currency)).isTrue();
        assertStored(currency, id, 0.3, 0.3);
        assertThat(world.service.setCash(id, SHORT, currency)).isTrue();
        assertThat(world.service.setBank(id, LONG, currency)).isTrue();
        assertStored(currency, id, 0.2, 0.3);
    }

    @ParameterizedTest
    @ValueSource(strings = {"coins", "gems"})
    void aTailStoredByAnEarlierVersionCanBeSpentAndIsNotADebt(String currency) {
        seed(currency, id, SHORT, SHORT);

        assertThat(world.service.takeCash(id, 0.21, currency)).isFalse();
        assertThat(world.service.takeBank(id, 0.21, currency)).isFalse();
        assertThat(world.service.takeCash(id, 0.20, currency)).isTrue();
        assertThat(world.service.takeBank(id, 0.20, currency)).isTrue();
        // isEqualTo tells -0.0 from 0.0.
        assertStored(currency, id, 0.0, 0.0);
    }

    @Test
    void anotherPluginCanSpendTheShownBalance() {
        seed("coins", id, SHORT, 0);

        assertThat(vault.has(player, 0.20)).isTrue();
        assertThat(vault.has(player, 0.21)).isFalse();
        assertThat(vault.getBalance(player)).isEqualTo(0.2);
        var response = vault.withdrawPlayer(player, 0.20);
        assertThat(response.transactionSuccess()).isTrue();
        assertThat(response.amount).isEqualTo(0.2);
        assertThat(response.balance).isEqualTo(0.0);
        assertStored("coins", id, 0.0, 0.0);
    }

    @ParameterizedTest
    @ValueSource(strings = {"coins", "gems"})
    void anAmountWithATailIsTheAmountItStandsFor(String currency) {
        seed(currency, id, 0.30, 0.30);

        assertThat(world.service.takeCash(id, LONG, currency)).isTrue();
        assertThat(world.service.takeBank(id, LONG, currency)).isTrue();
        assertStored(currency, id, 0.0, 0.0);
        assertThat(world.service.addCash(id, LONG, currency)).isTrue();
        assertStored(currency, id, 0.3, 0.0);
        assertThat(world.service.depositToBank(id, LONG, currency)).isEqualTo(!"gems".equals(currency));
        seed(currency, other, 0, 0);
        UUID payer = UUID.randomUUID();
        seed(currency, payer, 0.30, 0);
        assertThat(world.service.transfer(payer, other, LONG, currency)).isTrue();
        assertStored(currency, payer, 0.0, 0.0);
        assertStored(currency, other, 0.3, 0.0);
    }

    @Test
    void anotherPluginCanUseAnAmountWithATail() {
        seed("coins", id, 0.30, 0);

        assertThat(vault.has(player, LONG)).isTrue();
        var response = vault.withdrawPlayer(player, LONG);
        assertThat(response.transactionSuccess()).isTrue();
        assertThat(response.amount).isEqualTo(0.3);
        assertThat(vault.depositPlayer(player, LONG).amount).isEqualTo(0.3);
        assertStored("coins", id, 0.3, 0.0);
    }

    @ParameterizedTest
    @CsvSource({"coins, 0.196, 0.20", "gems, 0.196, 0.20", "coins, 301.099, 301.10", "gems, 301.099, 301.10",
            "coins, 0.199999, 0.20", "gems, 0.199999, 0.20"})
    void aRealShortageIsStillRefused(String currency, double balance, double amount) throws Exception {
        seed(currency, id, balance, balance);
        seed(currency, other, 0, 0);
        treasury.seed(TreasuryEntity.builder().currencyId(currency).balance(balance).build());

        assertThat(world.service.takeCash(id, amount, currency)).isFalse();
        assertThat(world.service.takeBank(id, amount, currency)).isFalse();
        assertThat(world.service.transfer(id, other, amount, currency)).isFalse();
        assertThat(world.service.withdrawFromBank(id, amount, currency)).isFalse();
        assertThat(taxes.withdrawFromTreasury(amount, currency)).isFalse();
        if ("coins".equals(currency)) {
            assertThat(vault.has(player, amount)).isFalse();
            assertThat(vault.withdrawPlayer(player, amount).transactionSuccess()).isFalse();
        }
        assertStored(currency, id, balance, balance);
        assertThat(taxes.getTreasuryBalance(currency)).isEqualTo(balance);
    }

    @ParameterizedTest
    @ValueSource(strings = {"coins", "gems"})
    void realPartsOfACentAddUp(String currency) {
        seed(currency, id, 0, 0);
        for (int i = 0; i < 10; i++) {
            assertThat(world.service.addCash(id, 0.003, currency)).isTrue();
            assertThat(world.service.addBank(id, 0.003, currency)).isTrue();
        }
        assertStored(currency, id, 0.03, 0.03);
    }

    @ParameterizedTest
    @ValueSource(strings = {"coins", "gems"})
    void interestOfPartOfACentAddsUp(String currency) {
        world.config.setInterestRate(0.03);
        world.config.setMaxInterest(0.003);
        seed(currency, id, 0, 0.1);
        for (int i = 0; i < 10; i++) {
            payInterest();
        }
        assertStored(currency, id, 0, 0.13);
    }

    @Test
    void interestIsPaidOnABankBalanceWithATailUpToTheCap() {
        world.config.setInterestRate(1);
        world.config.setMaxInterest(-1);
        world.config.setMaxBankBalance(0.3);
        seed("coins", id, 0, SHORT);
        payInterest();
        assertStored("coins", id, 0, 0.3);
        payInterest();
        assertStored("coins", id, 0, 0.3);
    }

    @Test
    void theTreasuryFollowsTheSameRules() throws Exception {
        assertThat(taxes.depositToTreasury(0.30, "coins")).isTrue();
        assertThat(taxes.withdrawFromTreasury(0.10, "coins")).isTrue();
        assertThat(taxes.getTreasuryBalance("coins")).isEqualTo(0.2);
        assertThat(taxes.depositToTreasury(0.10, "coins")).isTrue();
        assertThat(taxes.getTreasuryBalance("coins")).isEqualTo(0.3);
        assertThat(taxes.withdrawFromTreasury(LONG, "coins")).isTrue();
        assertThat(taxes.getTreasuryBalance("coins")).isEqualTo(0.0);

        treasury.seed(TreasuryEntity.builder().currencyId("gems").balance(SHORT).build());
        assertThat(taxes.withdrawFromTreasury(0.21, "gems")).isFalse();
        assertThat(taxes.withdrawFromTreasury(0.20, "gems")).isTrue();
        assertThat(taxes.getTreasuryBalance("gems")).isEqualTo(0.0);
    }

    /** What the payer loses is what the receiver and the treasury gain, whatever the rate leaves behind the cent. */
    @ParameterizedTest
    @CsvSource({"coins, 0.05, 1000", "gems, 0.05, 1000", "coins, 0.0333333333333333, 1000",
            "gems, 0.0333333333333333, 1000", "coins, 0.0333333333333333, 90000000", "coins, 1, 1000"})
    void aTaxedTransferConservesMoney(String currency, double rate, int most) {
        world.config.setTaxEnabled(true);
        world.config.setTransactionTaxRate(rate);
        Random random = new Random(20261226);
        for (int i = 0; i < 300; i++) {
            UUID from = UUID.randomUUID();
            UUID to = UUID.randomUUID();
            BigDecimal amount = BigDecimal.valueOf(1 + random.nextInt(most), 2);
            seed(currency, from, most, 0);
            seed(currency, to, 0, 0);
            BigDecimal before = decimal(taxes.getTreasuryBalance(currency));

            var receipt = world.service.transferWithReceipt(from, to, amount.doubleValue(), currency);

            assertThat(receipt.isSuccess()).isTrue();
            BigDecimal credited = decimal(receipt.getCredited());
            BigDecimal tax = decimal(receipt.getTax());
            assertThat(credited.add(tax)).isEqualByComparingTo(amount);
            assertThat(BigDecimal.valueOf(most).subtract(decimal(cash(currency, from)))).isEqualByComparingTo(amount);
            assertThat(decimal(cash(currency, to))).isEqualByComparingTo(credited);
            assertThat(decimal(taxes.getTreasuryBalance(currency)).subtract(before)).isEqualByComparingTo(tax);
        }
    }

    /** An amount below what a balance keeps is refused: nobody gets anything for it, and nothing changes. */
    @ParameterizedTest
    @CsvSource({"coins, 5", "gems, 5", "coins, 0", "gems, 0"})
    void anAmountTooSmallToKeepIsRefused(String currency, double balance) throws Exception {
        double tiny = 0.0000001;
        seed(currency, id, balance, balance);
        seed(currency, other, balance, 0);
        treasury.seed(TreasuryEntity.builder().currencyId(currency).balance(balance).build());

        assertThat(world.service.takeCash(id, tiny, currency)).isFalse();
        assertThat(world.service.isLastChangeInvalid()).isTrue();
        assertThat(world.service.takeBank(id, tiny, currency)).isFalse();
        assertThat(world.service.addCash(id, tiny, currency)).isFalse();
        assertThat(world.service.isLastChangeInvalid()).isTrue();
        assertThat(world.service.addBank(id, tiny, currency)).isFalse();
        assertThat(world.service.setCash(id, tiny, currency)).isFalse();
        assertThat(world.service.setBank(id, tiny, currency)).isFalse();
        assertThat(world.service.depositToBank(id, tiny, currency)).isFalse();
        assertThat(world.service.withdrawFromBank(id, tiny, currency)).isFalse();
        assertThat(world.service.transfer(id, other, tiny, currency)).isFalse();
        assertThat(world.service.isLastChangeInvalid()).isTrue();
        assertThat(taxes.withdrawFromTreasury(tiny, currency)).isFalse();
        if ("coins".equals(currency)) {
            assertThat(vault.withdrawPlayer(player, tiny).transactionSuccess()).isFalse();
            assertThat(vault.depositPlayer(player, tiny).transactionSuccess()).isFalse();
        }
        assertStored(currency, id, balance, balance);
        assertStored(currency, other, balance, 0);
        assertThat(taxes.getTreasuryBalance(currency)).isEqualTo(balance);
    }

    /** The write is conditional on the row as stored, tail included; it would otherwise never apply. */
    @Test
    void aBalanceWithATailCanAlwaysBeWritten() throws Exception {
        seed("coins", id, SHORT, LONG);
        treasury.seed(TreasuryEntity.builder().currencyId("coins").balance(SHORT).build());

        assertThat(world.service.addCash(id, 1)).isTrue();
        assertThat(world.service.isLastChangeBusy()).isFalse();
        assertStored("coins", id, 1.2, LONG);
        assertThat(world.service.depositToBank(id, 1)).isTrue();
        assertStored("coins", id, 0.2, 1.3);
        assertThat(taxes.depositToTreasury(1, "coins")).isTrue();
        assertThat(taxes.getTreasuryBalance("coins")).isEqualTo(1.2);
    }

    @Test
    void wealthTaxCountsATailAsTheMoneyItStandsFor() {
        var terms = new WealthTaxTerms(TimeUnit.DAYS.toMillis(1), -1, "",
                List.of(new WealthTaxTerms.Bracket(BigDecimal.ZERO, BigDecimal.ONE)));
        assertThat(terms.tax(SHORT, 0)).isEqualByComparingTo("0.20");
        assertThat(terms.tax(0.196, 0)).isEqualByComparingTo("0.19");
        assertThat(terms.tax(SHORT, SHORT)).isEqualByComparingTo("0.40");
    }

    @Test
    void theTotalOfTwoBalancesHasNoTail() {
        assertThat(PlayerAccountEntity.builder().cash(0.1).bank(0.2).build().getTotalWealth()).isEqualTo(0.3);
        assertThat(CurrencyBalanceEntity.builder().cash(0.1).bank(0.2).build().getTotalWealth()).isEqualTo(0.3);
    }

    /** Below 100 billion every payment 5.0.0 accepted still goes through, and moves the same on both sides. */
    @ParameterizedTest
    @CsvSource({"coins, 1000000000", "coins, 10000000000", "coins, 99000000000", "gems, 99000000000"})
    void paymentsBetweenLargeBalancesAreAccepted(String currency, long size) {
        world.config.setTaxEnabled(true);
        Random random = new Random(size);
        for (int i = 0; i < 1000; i++) {
            UUID from = UUID.randomUUID();
            UUID to = UUID.randomUUID();
            double fromBefore = size + random.nextInt(100000) / 100.0;
            double toBefore = size + random.nextInt(100000) / 100.0;
            seed(currency, from, fromBefore, 0);
            seed(currency, to, toBefore, 0);
            BigDecimal amount = BigDecimal.valueOf(1 + random.nextInt(100_000_000), 2);

            var receipt = world.service.transferWithReceipt(from, to, amount.doubleValue(), currency);

            assertThat(receipt.isSuccess()).as("%s from %s to %s", amount, fromBefore, toBefore).isTrue();
            assertThat(decimal(receipt.getCredited()).add(decimal(receipt.getTax()))).isEqualByComparingTo(amount);
            assertThat(decimal(cash(currency, from))).isEqualByComparingTo(decimal(fromBefore).subtract(amount));
            assertThat(decimal(cash(currency, to))).isCloseTo(
                    decimal(toBefore).add(decimal(receipt.getCredited())), within(new BigDecimal("0.0001")));
        }
    }

    /** From 100 billion on a balance is left as it is: too few reliable decimals to tell a tail from money. */
    @ParameterizedTest
    @CsvSource({"coins, 100000000000.0004", "gems, 100000000000.0004", "coins, 250000000000.12344",
            "gems, 3000000000000.0005"})
    void aVeryLargeBalanceIsNotRounded(String currency, double balance) {
        seed(currency, id, balance, balance);

        assertThat(world.service.takeCash(id, balance + 0.001, currency)).isFalse();
        assertThat(world.service.addCash(id, 100.5, currency)).isTrue();
        assertThat(world.service.takeCash(id, 100.5, currency)).isTrue();
        assertThat(world.service.addBank(id, 0.0005, currency)).isTrue();
        assertThat(decimal(cash(currency, id))).isCloseTo(decimal(balance), within(ulps(balance, 2)));
        assertThat(decimal(bank(currency, id))).isCloseTo(
                decimal(balance).add(new BigDecimal("0.0005")), within(ulps(balance, 2)));
        assertThat(world.service.takeCash(id, cash(currency, id), currency)).isTrue();
        assertThat(cash(currency, id)).isEqualTo(0.0);
    }

    /** Ten thousand random movements against exact decimal books, in amounts with up to six decimals. */
    @ParameterizedTest
    @ValueSource(strings = {"coins", "gems"})
    void noTailEverAppears(String currency) {
        Random random = new Random(20261227);
        seed(currency, id, 0, 0);
        BigDecimal cash = BigDecimal.ZERO;
        for (int i = 0; i < 10000; i++) {
            BigDecimal amount = new BigDecimal(BigInteger.valueOf(1 + random.nextInt(1_000_000_000)), random.nextInt(5) + 2);
            if (random.nextBoolean()) {
                assertThat(world.service.addCash(id, amount.doubleValue(), currency)).isTrue();
                cash = cash.add(amount);
            } else {
                boolean affordable = cash.compareTo(amount) >= 0;
                assertThat(world.service.takeCash(id, amount.doubleValue(), currency)).isEqualTo(affordable);
                cash = affordable ? cash.subtract(amount) : cash;
            }
            if (cash.compareTo(new BigDecimal("900000000")) > 0) {
                assertThat(world.service.takeCash(id, cash.doubleValue(), currency)).isTrue();
                cash = BigDecimal.ZERO;
            }
            assertThat(cash(currency, id)).isEqualTo(cash.setScale(6, RoundingMode.UNNECESSARY).doubleValue());
        }
    }

    /**
     * Rounding never adds money: every change of a balance ends at the exact result or less than one last kept
     * decimal below it, and below one billion exactly at it.
     */
    @ParameterizedTest
    @ValueSource(doubles = {1_000, 500_000_000, 999_999_000, 1_000_000_000, 9_999_999_000.0, 10_000_000_000.0,
            20_000_000_000.0, 90_000_000_000.0})
    void movingMoneyBackAndForthNeverGainsAnything(double size) throws Exception {
        world.config.setTaxEnabled(false);
        BigDecimal unit = unit(size);
        Random random = new Random((long) size);
        for (String currency : new String[]{"coins", "gems"}) {
            UUID a = UUID.randomUUID();
            UUID b = UUID.randomUUID();
            seed(currency, a, size, size);
            seed(currency, b, size, size);
            TreasuryEntity chest = treasury.seed(TreasuryEntity.builder().currencyId(currency).balance(size).build());
            when(player.getUniqueId()).thenReturn(a);
            for (int i = 0; i < 400; i++) {
                double amount = amount(random, unit);
                switch (i % 5) {
                    case 0 -> {
                        // gems take no deposit under 1.00
                        double deposit = "gems".equals(currency) ? 1 + amount : amount;
                        step(currency, unit, a, b, () -> world.service.depositToBank(a, deposit, currency));
                        step(currency, unit, a, b, () -> world.service.withdrawFromBank(a, deposit, currency));
                    }
                    case 1 -> {
                        step(currency, unit, a, b, () -> world.service.transfer(a, b, amount, currency));
                        step(currency, unit, a, b, () -> world.service.transfer(b, a, amount, currency));
                    }
                    case 2 -> {
                        BigDecimal before = decimal(cash(currency, a));
                        assertThat(world.service.takeCash(a, amount, currency)).isTrue();
                        assertRounded(decimal(cash(currency, a)), before.subtract(decimal(amount)), unit);
                        before = decimal(cash(currency, a));
                        assertThat(world.service.addCash(a, amount, currency)).isTrue();
                        assertRounded(decimal(cash(currency, a)), before.add(decimal(amount)), unit);
                    }
                    case 3 -> {
                        if ("coins".equals(currency)) {
                            BigDecimal before = decimal(cash(currency, a));
                            assertThat(vault.withdrawPlayer(player, amount).transactionSuccess()).isTrue();
                            assertRounded(decimal(vault.getBalance(player)), before.subtract(decimal(amount)), unit);
                            before = decimal(vault.getBalance(player));
                            assertThat(vault.depositPlayer(player, amount).transactionSuccess()).isTrue();
                            assertRounded(decimal(vault.getBalance(player)), before.add(decimal(amount)), unit);
                        }
                    }
                    default -> {
                        BigDecimal before = decimal(taxes.getTreasuryBalance(currency));
                        assertThat(taxes.withdrawFromTreasury(amount, currency)).isTrue();
                        assertRounded(decimal(taxes.getTreasuryBalance(currency)), before.subtract(decimal(amount)), unit);
                        before = decimal(taxes.getTreasuryBalance(currency));
                        assertThat(taxes.depositToTreasury(amount, currency)).isTrue();
                        assertRounded(decimal(taxes.getTreasuryBalance(currency)), before.add(decimal(amount)), unit);
                    }
                }
            }
            assertThat(total(currency, a, b).add(decimal(taxes.getTreasuryBalance(currency))))
                    .isLessThanOrEqualTo(decimal(size).multiply(BigDecimal.valueOf(5)));
            treasury.delById(chest.getId());
        }
    }

    /** Payer, receiver and treasury together never hold more after a taxed payment than before it. */
    @ParameterizedTest
    @ValueSource(doubles = {1_000_000, 2_000_000_000.0, 20_000_000_000.0, 90_000_000_000.0})
    void aTaxedPaymentBetweenLargeBalancesCreatesNoMoney(double size) {
        world.config.setTaxEnabled(true);
        world.config.setTransactionTaxRate(0.05);
        BigDecimal unit = unit(size);
        Random random = new Random((long) size);
        treasury.seed(TreasuryEntity.builder().currencyId("coins").balance(size).build());
        seed("coins", id, size, 0);
        seed("coins", other, size, 0);
        for (int i = 0; i < 500; i++) {
            BigDecimal before = total("coins", id, other).add(decimal(taxes.getTreasuryBalance("coins")));
            double amount = 0.02 + amount(random, unit);
            boolean forth = i % 2 == 0;
            assertThat(world.service.transfer(forth ? id : other, forth ? other : id, amount)).isTrue();
            assertRounded(total("coins", id, other).add(decimal(taxes.getTreasuryBalance("coins"))), before,
                    unit.multiply(BigDecimal.valueOf(3)));
        }
    }

    /** Interest and tax in cents, and their usual parts of a cent, reach a large balance undiminished. */
    @Test
    void largeBalancesKeepTheInterestAndTaxTheyAreOwed() throws Exception {
        world.config.setInterestRate(0.03);
        world.config.setMaxInterest(-1);
        seed("coins", id, 0, 2_000_000_000.13);
        payInterest();
        assertStored("coins", id, 0, 2_060_000_000.1339);

        treasury.seed(TreasuryEntity.builder().currencyId("coins").balance(90_000_000_000.0).build());
        for (int i = 0; i < 100; i++) {
            assertThat(taxes.depositToTreasury(0.0005, "coins")).isTrue();
        }
        assertThat(taxes.getTreasuryBalance("coins")).isEqualTo(90_000_000_000.05);
    }

    /** What another plugin is told it can take, it can take. */
    @Test
    void hasAgreesWithTheWithdrawal() {
        Random random = new Random(20261228);
        for (int i = 0; i < 3000; i++) {
            double balance = i % 7 == 0 ? 0 : random.nextInt(1_000_000) / Math.pow(10, 1 + random.nextInt(6));
            double amount = i % 2 == 0 ? random.nextInt(20) / 1e7 : random.nextDouble() * balance * 2;
            UUID who = UUID.randomUUID();
            when(player.getUniqueId()).thenReturn(who);
            seed("coins", who, balance, 0);
            boolean has = vault.has(player, amount);
            assertThat(vault.withdrawPlayer(player, amount).transactionSuccess())
                    .as("%s from %s", amount, balance).isEqualTo(has);
        }
        assertThat(vault.has(player, -1)).isTrue();
        assertThat(vault.has(player, -0.0000001)).isTrue();
        assertThat(vault.has(player, Double.NaN)).isFalse();
        assertThat(vault.has(player, Double.POSITIVE_INFINITY)).isFalse();
    }

    /** One movement inside a player's or between two players' wallets; it may be refused, but then changes nothing. */
    private void step(String currency, BigDecimal unit, UUID a, UUID b, java.util.function.BooleanSupplier movement) {
        BigDecimal before = total(currency, a, b);
        if (movement.getAsBoolean()) {
            assertRounded(total(currency, a, b), before, unit.multiply(BigDecimal.TWO));
        } else {
            assertThat(world.service.isLastChangeBusy()).isFalse();
            assertThat(total(currency, a, b)).isEqualByComparingTo(before);
        }
    }

    private BigDecimal total(String currency, UUID a, UUID b) {
        return decimal(cash(currency, a)).add(decimal(bank(currency, a)))
                .add(decimal(cash(currency, b))).add(decimal(bank(currency, b)));
    }

    private static void assertRounded(BigDecimal stored, BigDecimal exact, BigDecimal allowed) {
        BigDecimal lost = exact.subtract(stored);
        assertThat(lost).as("money created").isGreaterThanOrEqualTo(BigDecimal.ZERO);
        if (allowed.signum() == 0) {
            assertThat(lost).isZero();
        } else {
            assertThat(lost).isLessThan(allowed);
        }
    }

    /** The last decimal a balance around {@code size} keeps; 0 while six decimals hold every amount in these tests. */
    private static BigDecimal unit(double size) {
        return size < 999_000_000 ? BigDecimal.ZERO : new BigDecimal(size < 9_999_000_000.0 ? "0.00001" : "0.0001");
    }

    /** With two to six decimals, from below the last kept decimal up to thousands. */
    private static double amount(Random random, BigDecimal unit) {
        int scale = 2 + random.nextInt(5);
        long most = (long) Math.pow(10, 1 + random.nextInt(scale + 1));
        BigDecimal amount = BigDecimal.valueOf(1 + random.nextLong(most), scale);
        // Half of the last kept decimal, where the direction of rounding matters most.
        return (random.nextInt(3) == 0 && unit.signum() > 0
                ? amount.setScale(2, RoundingMode.UP).add(unit.divide(BigDecimal.TWO)) : amount).doubleValue();
    }

    private void payInterest() {
        EconomyFixtures.interest(world.plugin, world.service, world.config, world.accounts, world.balances,
                world.currencies).distributeInterest();
    }

    private void seed(String currency, UUID who, double cash, double bank) {
        if ("coins".equals(currency)) {
            world.seedAccount(who, "P", cash, bank);
        } else {
            world.seedBalance(who, currency, cash, bank);
        }
    }

    /** The number in the row, not what the service makes of it. */
    private double cash(String currency, UUID who) {
        return "coins".equals(currency) ? world.account(who).getCash() : row(currency, who).getCash();
    }

    private double bank(String currency, UUID who) {
        return "coins".equals(currency) ? world.account(who).getBank() : row(currency, who).getBank();
    }

    private CurrencyBalanceEntity row(String currency, UUID who) {
        return world.balanceRows(currency).stream()
                .filter(row -> who.toString().equals(row.getUuid())).findFirst().orElseThrow();
    }

    private void assertStored(String currency, UUID who, double cash, double bank) {
        assertThat(Map.of("cash", cash(currency, who), "bank", bank(currency, who)))
                .isEqualTo(Map.of("cash", cash, "bank", bank));
    }

    private static BigDecimal decimal(double value) {
        return BigDecimal.valueOf(value);
    }

    private static BigDecimal ulps(double value, int count) {
        return new BigDecimal(Math.ulp(value)).multiply(BigDecimal.valueOf(count));
    }
}
