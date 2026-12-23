package com.ultikits.plugins.economy;

import com.ultikits.ultitools.testkit.server.RealServer;
import com.ultikits.ultitools.testkit.server.UltiToolsServerTest;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@UltiToolsServerTest(alsoInstall = {"target/paper-plugins/Vault.jar", "target/paper-plugins/PlaceholderAPI-2.12.3.jar",
        "target/paper-plugins/UltiEconomyPaperProbe.jar"})
class UltiEconomyServerIT {
    @Test
    void consoleWritesAreImmediatelyVisibleThroughTheRegisteredVaultProviderAndExpansion(RealServer server) {
        server.assertModuleLoaded("UltiTools-Economy");
        for (String command : new String[]{"money", "bal", "bank", "deposit", "ck", "withdraw", "qk", "pay", "note", "eco"}) {
            server.assertCommandRegistered(command);
            server.assertCommandRegistered("ultitools:" + command);
        }
        assertThat(server.console("version Vault")).contains("1.7.3-b131");
        assertThat(server.console("version PlaceholderAPI")).contains("2.12.3");
        assertThat(server.console("economypaperprobe seed")).contains("Vault=UltiEconomy owner=Vault balance=1000.0 placeholder=1000.00");
        assertThat(server.console("eco give EcoPaperFixture 17.25")).contains("EcoPaperFixture", "$17.25");
        assertThat(server.console("economypaperprobe")).contains("balance=1017.25 placeholder=1017.25");
        assertThat(server.console("eco take EcoPaperFixture 7.25")).contains("EcoPaperFixture", "$7.25");
        assertThat(server.console("eco check EcoPaperFixture")).contains("$1,010.00");
        assertThat(server.console("economypaperprobe")).contains("balance=1010.0 placeholder=1010.00");
        assertThat(server.console("economypaperprobe vault-write"))
                .contains("deposit=SUCCESS/1012.5 withdraw=SUCCESS/1010.0", "balance=1010.0 placeholder=1010.00");
        // The server knows no such name until the player is in its cache, where a login puts it.
        assertThat(server.console("economypaperprobe vault-name EcoPaperFixture"))
                .contains("account=false created=false cash=0.0 deposit=FAILURE/0.0 withdraw=FAILURE/0.0 error=Player not found");
        assertThat(server.console("economypaperprobe cache EcoPaperFixture")).contains("cached=EcoPaperFixture");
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
}
