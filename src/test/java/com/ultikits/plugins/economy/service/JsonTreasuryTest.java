package com.ultikits.plugins.economy.service;

import com.ultikits.plugins.economy.config.EconomyConfig;
import com.ultikits.plugins.economy.entity.TreasuryEntity;
import com.ultikits.ultitools.interfaces.impl.data.json.SimpleJsonDataOperator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class JsonTreasuryTest {
    @Test
    void concurrentFirstDepositsKeepBothPayments(@TempDir Path directory) throws Exception {
        var storage = spy(new SimpleJsonDataOperator<>(directory.resolve("treasury").toString(), TreasuryEntity.class));
        var service = new TaxService(new EconomyConfig(), storage);
        var inserts = new CountDownLatch(2);
        doAnswer(call -> {
            // Let both empty reads finish before inserting. With a transaction only one insert arrives.
            inserts.countDown();
            inserts.await(2, TimeUnit.SECONDS);
            return call.callRealMethod();
        }).when(storage).insert(any(TreasuryEntity.class));

        var start = new CyclicBarrier(2);
        try (var pool = Executors.newFixedThreadPool(2)) {
            var first = pool.submit(() -> {
                start.await(5, TimeUnit.SECONDS);
                return service.depositToTreasury(3, "coins");
            });
            var second = pool.submit(() -> {
                start.await(5, TimeUnit.SECONDS);
                return service.depositToTreasury(7, "coins");
            });
            assertThat(first.get(10, TimeUnit.SECONDS)).isTrue();
            assertThat(second.get(10, TimeUnit.SECONDS)).isTrue();
        }
        assertThat(storage.getAll()).hasSize(1);
        assertThat(service.getTreasuryBalance("coins")).isEqualTo(10);
        assertThat(directory.resolveSibling(directory.getFileName() + ".ultitools-journal")).doesNotExist();
    }
}
