package com.ultikits.plugins.economy;

import com.ultikits.plugins.economy.config.EconomyConfig;
import com.ultikits.plugins.economy.service.EconomyService;
import com.ultikits.plugins.economy.service.InterestService;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.annotations.Scheduled;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import com.ultikits.ultitools.testkit.config.ConfigOverride;
import com.ultikits.ultitools.testkit.time.TestTime;
import fixture.economy.vault.VaultPresenceFixture;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockbukkit.mockbukkit.ServerMock;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** {@code bank.enabled} and the scheduled interest payment of the running module (UltiKits/UltiEconomy#132). */
@UltiToolsTest(value = {VaultPresenceFixture.class, UltiEconomy.class}, config = {
        @ConfigOverride(module = UltiEconomy.class, entity = EconomyConfig.class, key = "bank.enabled", value = "false"),
        @ConfigOverride(module = UltiEconomy.class, entity = EconomyConfig.class, key = "interest.enabled", value = "true"),
        @ConfigOverride(module = UltiEconomy.class, entity = EconomyConfig.class, key = "interest.interval", value = "1"),
        @ConfigOverride(module = UltiEconomy.class, file = "config/currencies.yml", key = "currencies",
                value = "{coins: {display-name: Coins, primary: true, bank-enabled: true},"
                        + " gems: {display-name: Gems, symbol: G, bank-enabled: true}}")
})
class InterestBankSwitchTest {
    @Autowired
    private UltiEconomy module;

    @Autowired
    private EconomyService economy;

    @Test
    @DisplayName("no interest while the bank is off; turned on by a reload it resumes in the same cycle and pays one round only")
    void primaryInterestFollowsTheBankSwitch(ServerMock server) throws Exception {
        var saver = UUID.randomUUID();
        economy.getOrCreateAccount(saver, "Saver");
        economy.getOrCreateBalance(saver, "Saver", "gems");
        assertThat(economy.setBank(saver, 10000)).isTrue();
        assertThat(economy.setBank(saver, 1000, "gems")).isTrue();
        var clock = new TestTime(server);
        var interest = InterestService.class.getMethod("payInterestIfEnabled").getAnnotation(Scheduled.class);

        // Two payments with the bank off. The other currency shows that each one really ran.
        clock.advanceTicksFor(20, interest);
        WorkerTicks.finish(server, () -> economy.getBank(saver, "gems") == 1030);
        assertThat(economy.getBank(saver)).isEqualTo(10000);
        clock.advanceTicksFor(18, interest);
        WorkerTicks.finish(server, () -> economy.getBank(saver, "gems") == 1060.9);
        assertThat(economy.getBank(saver)).isEqualTo(10000);

        setBankEnabled(server, true);
        clock.advanceTicksFor(17, interest);
        assertThat(economy.getBank(saver)).isEqualTo(10000);
        assertThat(economy.getBank(saver, "gems")).isEqualTo(1060.9);
        clock.advanceTicksFor(1, interest);
        WorkerTicks.finish(server, () -> economy.getBank(saver, "gems") == 1092.727);
        assertThat(economy.getBank(saver)).as("one round, nothing for the two that were skipped").isEqualTo(10300);

        setBankEnabled(server, false);
        clock.advanceTicksFor(18, interest);
        WorkerTicks.finish(server, () -> economy.getBank(saver, "gems") == 1125.50881);
        assertThat(economy.getBank(saver)).isEqualTo(10300);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "Enable bank feature | Enable interest",
            "Enable bank feature / 启用银行功能 | Enable interest / 启用利息",
            "启用银行功能 | 每隔 interest.interval 秒发放银行利息；每次发放前读取此开关",
            "Enable bank feature | Pay bank interest every interest.interval seconds; read at each payment",
            "Enable bank feature / 启用银行功能 | Pay bank interest (creates money) / 发放银行利息（会凭空产生货币）"})
    @DisplayName("a comment an earlier version wrote on either switch is replaced; the values and the operator's own notes stay")
    void commentsOfEarlierVersionsAreReplaced(String bankComment, String interestComment, ServerMock server) throws Exception {
        Path file = Path.of(module.getResourceFolderPath(), "config/config.yml");
        String before = "bank:\n  # my note\n  # " + bankComment + "\n  enabled: false\n"
                + "interest:\n  # " + interestComment + "\n  enabled: true\n  interval: 1\n";
        Files.writeString(file, before);

        assertThat(server.dispatchCommand(server.getConsoleSender(), "ul reload UltiTools-Economy")).isTrue();

        String after = Files.readString(file);
        assertThat(after.lines().map(String::strip)).contains("# my note")
                .doesNotContain("# " + bankComment, "# " + interestComment);
        var document = YamlConfiguration.loadConfiguration(file.toFile());
        assertThat(String.join("\n", document.getComments("bank.enabled"))).containsAnyOf("earn no interest", "不产生利息");
        assertThat(String.join("\n", document.getComments("interest.enabled"))).contains("bank.enabled", "bank-enabled");
        assertThat(document.getBoolean("bank.enabled")).isFalse();
        assertThat(document.getBoolean("interest.enabled")).isTrue();
    }

    private void setBankEnabled(ServerMock server, boolean enabled) throws Exception {
        Path file = Path.of(module.getResourceFolderPath(), "config/config.yml");
        var document = YamlConfiguration.loadConfiguration(file.toFile());
        document.set("bank.enabled", enabled);
        document.save(file.toFile());
        assertThat(server.dispatchCommand(server.getConsoleSender(), "ul reload UltiTools-Economy")).isTrue();
        assertThat(module.getConfig(EconomyConfig.class).isBankEnabled()).isEqualTo(enabled);
    }
}
