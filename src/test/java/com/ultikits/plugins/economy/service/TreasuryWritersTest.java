package com.ultikits.plugins.economy.service;

import com.ultikits.plugins.economy.UltiEconomy;
import com.ultikits.plugins.economy.config.EconomyConfig;
import com.ultikits.plugins.economy.entity.PlayerAccountEntity;
import com.ultikits.plugins.economy.entity.TreasuryEntity;
import com.ultikits.plugins.economy.entity.WealthTaxPlayerEntity;
import com.ultikits.plugins.economy.testsupport.LiveEconomy;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.entities.WhereCondition;
import com.ultikits.ultitools.interfaces.DataOperator;
import com.ultikits.ultitools.interfaces.impl.data.sqlite.SQLiteDataOperator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.spy;

/** One server on SQLite: a treasury change is not given up because the wealth tax writes the same row. */
class TreasuryWritersTest extends LiveEconomy {
    @Autowired private UltiEconomy module;
    @Autowired private EconomyService economy;
    @Autowired private WealthTaxService wealthTax;

    @BeforeEach
    void emptyTreasury() {
        var treasury = module.getDataOperator(TreasuryEntity.class);
        treasury.getAll().forEach(row -> treasury.delById(row.getId()));
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void aChangeIsNotInterruptedByAnotherWriter(boolean deposit) throws Exception {
        var config = module.getConfig(EconomyConfig.class);
        DataOperator<TreasuryEntity> storage = module.getDataOperator(TreasuryEntity.class);
        var other = new TaxService(config, storage);
        assertThat(other.depositToTreasury(1000, "coins")).isTrue();
        var watched = spy((SQLiteDataOperator<TreasuryEntity>) storage);
        List<Future<Boolean>> others = new ArrayList<>();
        try (var workers = Executors.newCachedThreadPool()) {
            // Between the read and the write of every attempt, another thread adds 1.
            doAnswer(call -> {
                var write = workers.submit(() -> other.depositToTreasury(1, "coins"));
                others.add(write);
                try {
                    write.get(300, TimeUnit.MILLISECONDS);
                } catch (TimeoutException waiting) {
                    // It waits for this change to finish.
                }
                return call.callRealMethod();
            }).when(watched).updateIf(any(), any(WhereCondition[].class));
            var changing = new TaxService(config, watched);
            assertThat(deposit ? changing.depositToTreasury(50, "coins") : changing.withdrawFromTreasury(50, "coins"))
                    .as("the change was made").isTrue();
            for (var write : others) {
                assertThat(write.get(5, TimeUnit.SECONDS)).isTrue();
            }
        }
        assertThat(other.getTreasuryBalance("coins")).isEqualTo(1000 + (deposit ? 50 : -50) + others.size());
    }

    @Test
    void transfersDuringACollectionLoseNoTaxAndNoPlayerIsSkipped() throws Exception {
        var config = module.getConfig(EconomyConfig.class);
        config.setWealthTaxInactiveDays(-1);
        var accounts = module.getDataOperator(PlayerAccountEntity.class);
        accounts.transaction(() -> {
            for (int i = 0; i < 1500; i++) {
                var id = UUID.randomUUID().toString();
                var row = new PlayerAccountEntity(id, "Rich" + i, 50000, 0);
                row.setId(PrimaryWalletMerge.createdAccountId(id));
                accounts.insert(row);
            }
            return null;
        });
        UUID from = UUID.randomUUID(), to = UUID.randomUUID();
        economy.getOrCreateAccount(from, "From");
        economy.getOrCreateAccount(to, "To");
        assertThat(economy.setCash(from, 9000)).isTrue();
        assertThat(economy.setCash(to, 500)).isTrue();
        var now = new java.util.concurrent.atomic.AtomicLong(1_800_000_000_000L);
        wealthTax.clock = now::get;
        var terms = com.ultikits.plugins.economy.config.WealthTaxTerms.from(config);
        wealthTax.run(terms, java.util.Map.of());
        now.addAndGet(TimeUnit.DAYS.toMillis(1));

        BigDecimal tax = BigDecimal.ZERO;
        int transfers = 0;
        try (var worker = Executors.newSingleThreadExecutor()) {
            var collection = worker.submit(() -> wealthTax.run(terms, java.util.Map.of()));
            while (!collection.isDone()) {
                var receipt = transfers % 2 == 0 ? economy.transferWithReceipt(from, to, 100)
                        : economy.transferWithReceipt(to, from, 10);
                assertThat(receipt.isSuccess()).isTrue();
                tax = tax.add(BigDecimal.valueOf(receipt.getTax()));
                transfers++;
                Thread.sleep(2);
                if (economy.getCash(from) < 200) {
                    assertThat(economy.setCash(from, 9000)).isTrue();
                    assertThat(economy.setCash(to, 500)).isTrue();
                }
            }
            collection.get();
        }
        assertThat(transfers).as("transfers during the collection").isGreaterThan(10);
        assertThat(module.getDataOperator(WealthTaxPlayerEntity.class).getAll()).as("players charged").hasSize(1500);
        assertThat(new TaxService(config, module.getDataOperator(TreasuryEntity.class)).getTreasuryBalance("coins"))
                .isCloseTo(tax.doubleValue() + 1500 * 400, org.assertj.core.data.Offset.offset(0.001));
    }
}
