package com.ultikits.plugins.economy;

import com.ultikits.ultitools.testkit.server.RealServer;
import com.ultikits.ultitools.testkit.server.UltiToolsServerTest;
import org.junit.jupiter.api.Test;

import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

@UltiToolsServerTest(alsoInstall = {"target/paper-plugins/Vault.jar", "target/paper-plugins/PlaceholderAPI-2.12.3.jar",
        "target/paper-plugins/UltiEconomyPaperProbe.jar"})
class UltiEconomyServerIT {
    @Test
    void consoleWritesAreVisibleThroughTheRegisteredVaultProviderAndExpansion(RealServer server) throws Exception {
        server.assertModuleLoaded("UltiTools-Economy");
        for (String command : new String[]{"money", "bal", "bank", "deposit", "ck", "withdraw", "qk", "pay", "note", "eco"}) {
            server.assertCommandRegistered(command);
            server.assertCommandRegistered("ultitools:" + command);
        }
        assertThat(server.console("version Vault")).contains("1.7.3-b131");
        assertThat(server.console("version PlaceholderAPI")).contains("2.12.3");
        assertThat(server.console("economypaperprobe seed")).contains("Vault=UltiEconomy owner=Vault balance=1000.0 placeholder=1000.00");
        // The server has not cached this name: the commands wait for the lookup and give 1010 only in this order.
        server.console("eco set EcoPaperFixture 500");
        server.console("eco give EcoPaperFixture 517.25");
        server.console("eco take EcoPaperFixture 7.25");
        awaitBalance(server, "balance=1010.0 placeholder=1010.00");
        assertThat(server.console("economypaperprobe vault-write"))
                .contains("deposit=SUCCESS/1012.5 withdraw=SUCCESS/1010.0", "balance=1010.0 placeholder=1010.00");
        // The server knows no such name until the player is in its cache, where a login puts it.
        assertThat(server.console("economypaperprobe vault-name EcoPaperFixture"))
                .contains("account=false created=false cash=0.0 deposit=FAILURE/0.0 withdraw=FAILURE/0.0 error=Player not found");
        assertThat(server.console("economypaperprobe cache EcoPaperFixture")).contains("cached=EcoPaperFixture");
        // A cached name is served at once, reply included.
        assertThat(server.console("eco give EcoPaperFixture 17.25")).contains("EcoPaperFixture", "$17.25");
        assertThat(server.console("economypaperprobe")).contains("balance=1027.25 placeholder=1027.25");
        assertThat(server.console("eco take EcoPaperFixture 17.25")).contains("EcoPaperFixture", "$17.25");
        assertThat(server.console("eco check EcoPaperFixture")).contains("$1,010.00");
        assertThat(server.console("economypaperprobe vault-name EcoPaperFixture"))
                .contains("account=true created=false cash=1010.0 deposit=SUCCESS/1012.5 withdraw=SUCCESS/1010.0");
        assertThat(server.console("economypaperprobe")).contains("balance=1010.0 placeholder=1010.00");
        // In offline mode a later player with the same letters in other case takes over the server's lookup.
        assertThat(server.console("economypaperprobe cache ECOPAPERFIXTURE"))
                .contains("cached=ECOPAPERFIXTURE online-mode=false");
        assertThat(server.console("economypaperprobe vault-name EcoPaperFixture"))
                .contains("account=false created=false cash=0.0 deposit=FAILURE/0.0 withdraw=FAILURE/0.0 error=Player not found");
        assertThat(server.console("economypaperprobe vault-name ECOPAPERFIXTURE")).contains("created=true cash=1000.0");
        assertThat(server.console("economypaperprobe")).contains("balance=1010.0 placeholder=1010.00");
        assertThat(server.console("economypaperprobe unload"))
                .contains("UltiTools=false Vault=true PlaceholderAPI=true economyRegistered=false placeholder=%ultieconomy_cash%");
        server.assertNoErrors();
    }

    private static void awaitBalance(RealServer server, String expected) throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(20);
        String seen = server.console("economypaperprobe");
        while (!seen.contains(expected) && System.nanoTime() < deadline) {
            Thread.sleep(100);
            seen = server.console("economypaperprobe");
        }
        assertThat(seen).contains(expected);
    }
}
