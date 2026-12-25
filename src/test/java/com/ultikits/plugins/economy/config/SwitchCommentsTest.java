package com.ultikits.plugins.economy.config;

import com.ultikits.plugins.economy.UltiEconomy;
import com.ultikits.plugins.economy.testsupport.LiveEconomy;
import com.ultikits.ultitools.annotations.Autowired;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockbukkit.mockbukkit.ServerMock;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The comments of {@code bank.enabled} and {@code interest.enabled} in the file of the running module
 * (UltiKits/UltiEconomy#132). Each case writes the whole file and reloads it.
 */
class SwitchCommentsTest extends LiveEconomy {
    @Autowired
    private UltiEconomy module;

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
        assertThat(String.join("\n", document.getComments("interest.enabled"))).contains("bank.enabled", "bank-enabled")
                .containsAnyOf("creates money", "凭空产生货币");
        assertThat(document.getBoolean("bank.enabled")).isFalse();
        assertThat(document.getBoolean("interest.enabled")).isTrue();
    }

    @Test
    @DisplayName("the shipped config.yml keeps its bilingual comments, each once, when the module loads it")
    void shippedCommentsAreNotRepeated(ServerMock server) throws Exception {
        String shipped;
        try (var in = UltiEconomy.class.getClassLoader().getResourceAsStream("config/config.yml")) {
            shipped = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        Path file = Path.of(module.getResourceFolderPath(), "config/config.yml");
        Files.writeString(file, shipped);

        assertThat(server.dispatchCommand(server.getConsoleSender(), "ul reload UltiTools-Economy")).isTrue();

        var comments = Files.readString(file).lines().map(String::strip).filter(line -> line.startsWith("#")).toList();
        assertThat(comments).doesNotHaveDuplicates()
                .containsAll(shipped.lines().map(String::strip).filter(line -> line.startsWith("#")).toList());
    }
}
