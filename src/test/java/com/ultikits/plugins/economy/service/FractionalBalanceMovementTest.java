package com.ultikits.plugins.economy.service;

import com.ultikits.plugins.economy.entity.TreasuryEntity;
import com.ultikits.plugins.economy.testsupport.InMemoryDataOperator;
import com.ultikits.plugins.economy.testsupport.LiveEconomy;
import com.ultikits.plugins.economy.text.AmountFormat;
import com.ultikits.plugins.economy.vault.VaultEconomyProvider;
import org.bukkit.OfflinePlayer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.withSettings;

/**
 * Wallets whose stored number has a binary tail, such as 956.7399999999998 for 956.74, as ordinary Vault
 * payments left them before #120. Such a wallet must be able to take part in every movement of money.
 */
class FractionalBalanceMovementTest extends LiveEconomy {
    private static final int PLAYERS = 400;
    /** Far below anything a player can see, far above what the movements in these tests can drift. */
    private static final BigDecimal UNSEEN = new BigDecimal("0.000001");

    private final EconomyTestWorld world = EconomyTestWorld.relational();
    private final UUID payer = UUID.randomUUID();
    private final UUID receiver = UUID.randomUUID();
    private final Map<UUID, OfflinePlayer> offline = new HashMap<>();
    private TaxService taxes;

    @BeforeEach
    void setUp() {
        world.config.setTaxEnabled(false);
        world.config.setMinDeposit(0.01);
        taxes = new TaxService(world.config,
                InMemoryDataOperator.relational("treasury", TreasuryEntity.class, world.crash));
        world.service.setTaxService(taxes);
    }

    @ParameterizedTest
    @CsvSource({"coins, false", "coins, true", "gems, false", "gems, true"})
    void ordinaryIncomeAndSpendingNeverBlocksAPayment(String currency, boolean taxed) {
        world.config.setTaxEnabled(taxed);
        Random random = new Random(20261223);
        int refused = 0;
        int tails = 0;
        for (int i = 0; i < PLAYERS; i++) {
            UUID from = wallet(currency, 100000, 0);
            // Plain double arithmetic, as 5.0.0 and earlier stored other plugins' payments.
            double stored = 1000;
            BigDecimal owned = new BigDecimal(1000);
            for (int n = 0; n < 10; n++) {
                BigDecimal in = cents(random, 100, 10000);
                BigDecimal out = cents(random, 1, 100);
                stored = stored + in.doubleValue() - out.doubleValue();
                owned = owned.add(in).subtract(out);
            }
            UUID to = wallet(currency, stored, 0);
            tails += decimal(stored).compareTo(owned) == 0 ? 0 : 1;
            double before = world.service.getCash(to, currency);
            assertThat(decimal(before)).isEqualByComparingTo(owned);
            BigDecimal amount = cents(random, 100, 100000);
            var receipt = world.service.transferWithReceipt(from, to, amount.doubleValue(), currency);
            if (!receipt.isSuccess()) {
                refused++;
                assertThat(world.service.getCash(to, currency)).isEqualTo(before);
                continue;
            }
            BigDecimal net = taxed ? amount.multiply(new BigDecimal("0.95")) : amount;
            assertOwned(world.service.getCash(to, currency), owned.add(net));
            assertOwned(world.service.getCash(from, currency), new BigDecimal(100000).subtract(amount));
        }
        assertThat(tails).as("wallets with a tail").isGreaterThan(PLAYERS / 4);
        assertThat(refused).as("payments refused out of " + PLAYERS).isZero();
    }

    @ParameterizedTest
    @ValueSource(strings = {"coins", "gems"})
    void ordinaryIncomeAndSpendingNeverBlocksADepositOrWithdrawal(String currency) {
        Random random = new Random(20261224);
        int refused = 0;
        for (int i = 0; i < PLAYERS; i++) {
            UUID player = wallet(currency, 1000, 0);
            BigDecimal cash = new BigDecimal(1000);
            BigDecimal bank = BigDecimal.ZERO;
            for (int n = 0; n < 10; n++) {
                BigDecimal in = cents(random, 100, 10000);
                BigDecimal out = cents(random, 1, 100);
                BigDecimal interest = cents(random, 1, 1000);
                income(currency, player, in);
                spend(currency, player, out);
                assertThat(world.service.addBank(player, interest.doubleValue(), currency)).isTrue();
                cash = cash.add(in).subtract(out);
                bank = bank.add(interest);
            }
            BigDecimal deposit = cents(random, 10000, 90000);
            if (world.service.depositToBank(player, deposit.doubleValue(), currency)) {
                cash = cash.subtract(deposit);
                bank = bank.add(deposit);
            } else {
                refused++;
            }
            BigDecimal withdrawal = cents(random, 1, 5);
            if (world.service.withdrawFromBank(player, withdrawal.doubleValue(), currency)) {
                cash = cash.add(withdrawal);
                bank = bank.subtract(withdrawal);
            } else {
                refused++;
            }
            assertOwned(world.service.getCash(player, currency), cash);
            assertOwned(world.service.getBank(player, currency), bank);
        }
        assertThat(refused).as("movements refused out of " + 2 * PLAYERS).isZero();
    }

    @ParameterizedTest
    @CsvSource({"coins, 0.05", "gems, 0.05", "coins, 0.0333333333333333", "gems, 0.0333333333333333"})
    void taxOnAWalletWithATailIsTakenOnce(String currency, double rate) throws Exception {
        world.config.setTaxEnabled(true);
        world.config.setTransactionTaxRate(rate);
        seed(currency, payer, 5123.4700000000003, 0);
        seed(currency, receiver, 956.7399999999998, 0);

        var receipt = world.service.transferWithReceipt(payer, receiver, 847.53, currency);

        assertThat(receipt.isSuccess()).isTrue();
        BigDecimal tax = new BigDecimal("847.53").multiply(BigDecimal.valueOf(rate));
        assertOwned(receipt.getTax(), tax);
        assertOwned(taxes.getTreasuryBalance(currency), tax);
        assertOwned(world.service.getCash(payer, currency), new BigDecimal("4275.94"));
        assertOwned(world.service.getCash(receiver, currency), new BigDecimal("1804.27").subtract(tax));
    }

    /** No amount of ordinary use may add up to money a player could see. */
    @ParameterizedTest
    @ValueSource(strings = {"coins", "gems"})
    void manyMovementsDoNotAddUpToAVisibleDifference(String currency) {
        Random random = new Random(20261225);
        UUID[] players = {wallet(currency, 20000, 20000), wallet(currency, 20000, 20000)};
        BigDecimal[] cash = {new BigDecimal(20000), new BigDecimal(20000)};
        BigDecimal[] bank = cash.clone();
        int refused = 0;
        int moved = 0;
        for (int n = 0; n < 50000; n++) {
            int who = random.nextInt(2);
            int other = 1 - who;
            // gems take no deposit under 1.00
            BigDecimal amount = cents(random, 100, 10000);
            double value = amount.doubleValue();
            // One cent is left out of reach: a tail may make the last one unaffordable.
            boolean hasCash = cash[who].subtract(amount).signum() > 0;
            boolean hasBank = bank[who].subtract(amount).signum() > 0;
            switch (random.nextInt(5)) {
                case 0 -> {
                    income(currency, players[who], amount);
                    cash[who] = cash[who].add(amount);
                }
                case 1 -> {
                    if (hasCash) {
                        spend(currency, players[who], amount);
                        cash[who] = cash[who].subtract(amount);
                    }
                }
                case 2 -> {
                    if (hasCash) {
                        moved++;
                        if (world.service.transfer(players[who], players[other], value, currency)) {
                            cash[who] = cash[who].subtract(amount);
                            cash[other] = cash[other].add(amount);
                        } else {
                            refused++;
                        }
                    }
                }
                case 3 -> {
                    if (hasCash) {
                        moved++;
                        if (world.service.depositToBank(players[who], value, currency)) {
                            cash[who] = cash[who].subtract(amount);
                            bank[who] = bank[who].add(amount);
                        } else {
                            refused++;
                        }
                    }
                }
                default -> {
                    if (hasBank) {
                        moved++;
                        if (world.service.withdrawFromBank(players[who], value, currency)) {
                            bank[who] = bank[who].subtract(amount);
                            cash[who] = cash[who].add(amount);
                        } else {
                            refused++;
                        }
                    }
                }
            }
        }
        assertThat(moved).isGreaterThan(20000);
        assertThat(refused).as("movements refused out of " + moved).isZero();
        for (int i = 0; i < 2; i++) {
            assertOwned(world.service.getCash(players[i], currency), cash[i]);
            assertOwned(world.service.getBank(players[i], currency), bank[i]);
        }
    }

    /** A player who types the balance they are shown can move all of it, and is left with nothing, not a debt. */
    @ParameterizedTest
    @ValueSource(strings = {"coins", "gems"})
    void theWholeShownBalanceCanBeMoved(String currency) {
        double stored = 300.4 + 0.7;
        assertThat(stored).isLessThan(301.1);
        assertThat(world.service.formatAmount(stored, currency)).endsWith("301.10");

        seed(currency, payer, stored, 0);
        seed(currency, receiver, 0, 0);
        assertThat(world.service.transfer(payer, receiver, 301.11, currency)).isFalse();
        assertThat(world.service.transfer(payer, receiver, 301.1, currency)).isTrue();
        assertThat(world.service.getCash(payer, currency)).isZero();
        assertThat(world.service.getCash(receiver, currency)).isEqualTo(301.1);

        UUID saver = wallet(currency, stored, stored);
        assertThat(world.service.withdrawFromBank(saver, 301.11, currency)).isFalse();
        assertThat(world.service.withdrawFromBank(saver, 301.1, currency)).isTrue();
        assertThat(world.service.getBank(saver, currency)).isZero();
        assertThat(world.service.setCash(saver, stored, currency)).isTrue();
        assertThat(world.service.depositToBank(saver, 301.11, currency)).isFalse();
        assertThat(world.service.depositToBank(saver, 301.1, currency)).isTrue();
        assertThat(world.service.getCash(saver, currency)).isZero();
    }

    /** Money that is really missing is not forgiven, and a wallet in debt can still be paid. */
    @ParameterizedTest
    @ValueSource(strings = {"coins", "gems"})
    void aRealShortageIsRefusedAndADebtIsKept(String currency) {
        seed(currency, payer, 301.099, 0);
        seed(currency, receiver, -500, 0);
        assertThat(world.service.transfer(payer, receiver, 301.1, currency)).isFalse();
        assertThat(world.service.isLastChangeInvalid()).isFalse();
        assertThat(world.service.transfer(payer, receiver, 100, currency)).isTrue();
        assertThat(world.service.getCash(receiver, currency)).isEqualTo(-400);
    }

    /** What #93 and #102 protect: a wallet that cannot hold the change refuses it, tail or not. */
    @ParameterizedTest
    @CsvSource({
            "coins, 1e20, 0, 101", "gems, 1e20, 0, 101", "coins, 500, 1e18, 101", "gems, 500, 1e18, 101",
            "coins, 1e16, 0, 101.5", "gems, 500, 1e16, 101.5", "coins, 1e15, 0, 100.07", "gems, 500, 1e15, 100.07",
            "coins, 1e13, 0, 100.0011", "gems, 500, 1e13, 100.0011",
            // far too small for an ordinary wallet: it would leave one side as it was
            "coins, 956.74, 0, 1e-14", "gems, 0.5, 956.74, 1e-14",
            // stored as a slightly different amount: more than a hundredth of it would appear or vanish
            "coins, 956.74, 0, 1.23e-12", "gems, 0.5, 956.7399999999998, 1.23e-12"
    })
    void aChangeTheWalletCannotHoldIsStillRefused(String currency, double from, double to, double amount) {
        seed(currency, payer, from, to);
        seed(currency, receiver, to, from);

        var receipt = world.service.transferWithReceipt(payer, receiver, amount, currency);
        assertThat(receipt.isSuccess()).isFalse();
        assertThat(receipt.isInexact()).isTrue();
        world.config.setMinDeposit(1e-15);
        if (!"gems".equals(currency)) {
            assertThat(world.service.depositToBank(payer, amount, currency)).isFalse();
            assertThat(world.service.isLastChangeInvalid()).isTrue();
        }
        assertThat(world.service.withdrawFromBank(receiver, amount, currency)).isFalse();
        assertThat(world.service.isLastChangeInvalid()).isTrue();

        assertThat(world.service.getCash(payer, currency)).isEqualTo(AmountFormat.clean(from));
        assertThat(world.service.getBank(payer, currency)).isEqualTo(AmountFormat.clean(to));
        assertThat(world.service.getCash(receiver, currency)).isEqualTo(AmountFormat.clean(to));
        assertThat(world.service.getBank(receiver, currency)).isEqualTo(AmountFormat.clean(from));
    }

    private void income(String currency, UUID player, BigDecimal amount) {
        if ("coins".equals(currency)) {
            assertThat(vault().depositPlayer(offline(player), amount.doubleValue()).transactionSuccess()).isTrue();
        } else {
            assertThat(world.service.addCash(player, amount.doubleValue(), currency)).isTrue();
        }
    }

    private void spend(String currency, UUID player, BigDecimal amount) {
        if ("coins".equals(currency)) {
            assertThat(vault().withdrawPlayer(offline(player), amount.doubleValue()).transactionSuccess()).isTrue();
        } else {
            assertThat(world.service.takeCash(player, amount.doubleValue(), currency)).isTrue();
        }
    }

    private VaultEconomyProvider vault() {
        return new VaultEconomyProvider(world.service, world.config, world.plugin);
    }

    private OfflinePlayer offline(UUID id) {
        return offline.computeIfAbsent(id, uuid -> {
            OfflinePlayer player = mock(OfflinePlayer.class, withSettings().stubOnly());
            when(player.getUniqueId()).thenReturn(uuid);
            return player;
        });
    }

    private UUID wallet(String currency, double cash, double bank) {
        UUID id = UUID.randomUUID();
        seed(currency, id, cash, bank);
        return id;
    }

    private void seed(String currency, UUID id, double cash, double bank) {
        if ("coins".equals(currency)) {
            world.seedAccount(id, "P", cash, bank);
        } else {
            world.seedBalance(id, currency, cash, bank);
        }
    }

    /** A random amount with two decimals, from {@code low} to {@code high}, both in cents. */
    private static BigDecimal cents(Random random, int low, int high) {
        return BigDecimal.valueOf(low + random.nextInt(high - low + 1), 2);
    }

    private static BigDecimal decimal(double value) {
        return BigDecimal.valueOf(value);
    }

    private static void assertOwned(double stored, BigDecimal owned) {
        assertThat(decimal(stored)).isCloseTo(owned, within(UNSEEN));
        assertThat(decimal(stored).setScale(4, RoundingMode.HALF_UP))
                .isEqualByComparingTo(owned.setScale(4, RoundingMode.HALF_UP));
    }
}
