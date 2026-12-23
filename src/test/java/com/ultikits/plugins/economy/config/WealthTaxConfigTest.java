package com.ultikits.plugins.economy.config;

import com.ultikits.plugins.economy.UltiEconomy;
import com.ultikits.plugins.economy.i18n.CatalogueText;
import com.ultikits.plugins.economy.testsupport.LiveEconomy;
import com.ultikits.ultitools.abstracts.UltiToolsPlugin;
import com.ultikits.ultitools.interfaces.impl.logger.PluginLogger;
import com.ultikits.ultitools.text.Messages;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

/** {@code wealth-tax.*} through the framework's own reading and writing of an operator's file. */
class WealthTaxConfigTest extends LiveEconomy {
    @TempDir Path folder;

    private EconomyConfig load(String yaml) throws Exception {
        Path file = folder.resolve("config/config.yml");
        Files.createDirectories(file.getParent());
        Files.writeString(file, yaml);
        var module = new UltiEconomy();
        module.setResourceFolderPath(folder.toString());
        var config = new EconomyConfig();
        config.init(module);
        return config;
    }

    private YamlConfiguration onDisk() {
        return YamlConfiguration.loadConfiguration(folder.resolve("config/config.yml").toFile());
    }

    private static List<String> warnings(EconomyConfig config) {
        UltiToolsPlugin plugin = mock(UltiToolsPlugin.class);
        CatalogueText.bind(plugin, "en");
        var logger = mock(PluginLogger.class);
        ConfigRanges.enforce(config, logger, plugin.getBeanRegistry().getBean(Messages.class));
        var lines = ArgumentCaptor.forClass(String.class);
        verify(logger, atLeast(0)).warn(lines.capture());
        return lines.getAllValues();
    }

    @Test
    void aFirstBootWritesTheTaxSwitchedOffWithItsBrackets() throws Exception {
        var config = load("");
        var file = onDisk();
        assertThat(file.get("wealth-tax.enabled")).isEqualTo(false);
        assertThat(file.get("wealth-tax.interval")).isEqualTo(86400);
        assertThat(file.get("wealth-tax.inactive-days")).isEqualTo(7);
        assertThat(file.get("wealth-tax.exempt-permission")).isEqualTo("ultieconomy.wealthtax.exempt");
        assertThat(file.getMapList("wealth-tax.brackets").toString())
                .isEqualTo("[{above=10000, rate=0.01}, {above=100000, rate=0.02}]");
        assertThat(WealthTaxTerms.from(config)).isNotNull();
        assertThat(warnings(config)).isEmpty();
    }

    @Test
    void theOperatorsBracketsAreRead() throws Exception {
        var config = load("wealth-tax:\n  brackets:\n    - above: 0\n      rate: 0.001\n    - above: 5000.5\n      rate: 1\n");
        assertThat(WealthTaxTerms.from(config).tax(5000.5, 10)).isEqualByComparingTo("15.00");
        assertThat(warnings(config)).isEmpty();
    }

    @Test
    void aMistypedBracketStopsTheTaxInsteadOfUsingTheOthersOrTheDefaults() throws Exception {
        var config = load("wealth-tax:\n  enabled: true\n  brackets:\n    - above: 10000\n      rate: 0.01\n"
                + "    - above: 100000\n      rate: 2%\n");
        assertThat(WealthTaxTerms.from(config)).isNull();
        assertThat(warnings(config)).singleElement().asString()
                .contains("wealth-tax.brackets", "config/config.yml", "{above=100000, rate=2%}", "No wealth tax is collected");
        config.save();
        assertThat(onDisk().getMapList("wealth-tax.brackets")).hasSize(2)
                .last().isEqualTo(Map.of("above", 100000, "rate", "2%"));

        config = load("wealth-tax:\n  brackets: 5\n");
        assertThat(WealthTaxTerms.from(config)).isNull();
        assertThat(warnings(config)).singleElement().asString().contains("wealth-tax.brackets", "5");
    }

    @Test
    void anIntervalInHoursAndZeroDaysAreNamed() throws Exception {
        var config = load("wealth-tax:\n  interval: 24\n  inactive-days: 0\n");
        assertThat(WealthTaxTerms.from(config)).isNull();
        assertThat(warnings(config)).hasSize(2)
                .anySatisfy(line -> assertThat(line).contains("wealth-tax.interval", "24", "a whole number of seconds, 60 or more"))
                .anySatisfy(line -> assertThat(line).contains("wealth-tax.inactive-days", "0", "-1 (tax everyone)"));
    }

    @ParameterizedTest
    @CsvSource({"interval, true, whole number", "interval, ~, whole number", "inactive-days, ~, whole number", "interval, 7d, whole number", "interval, 24h, whole number", "interval, 3600.5, whole number",
            "interval, 1.0e+40, whole number", "interval, [3600], whole number",
            "inactive-days, 3d, whole number", "inactive-days, 7.9, whole number", "inactive-days, never, whole number",
            "exempt-permission, [a.b], one permission", "exempt-permission, {a: b}, one permission"})
    void aValueThatCannotBeReadStopsTheTaxInsteadOfBeingReplacedByTheDefault(String key, String written, String range)
            throws Exception {
        String usable = "wealth-tax:\n  enabled: true\n";
        String mistyped = usable + "  " + key + ": " + written + "\n";
        var started = load(mistyped);
        assertThat(WealthTaxTerms.from(started)).as("at start").isNull();
        assertThat(warnings(started)).singleElement().asString()
                .contains("wealth-tax." + key, range, "No wealth tax is collected");

        var reloaded = load(usable);
        assertThat(WealthTaxTerms.from(reloaded)).isNotNull();
        Files.writeString(folder.resolve("config/config.yml"), mistyped);
        reloaded.reload();
        assertThat(WealthTaxTerms.from(reloaded)).as("after a reload").isNull();
        assertThat(warnings(reloaded)).singleElement().asString().contains("wealth-tax." + key);
        reloaded.save();
        assertThat(onDisk().get("wealth-tax." + key)).as("the file keeps what was written").isNotIn(86400, 7);
    }

    @Test
    void wholeNumbersAreReadHoweverTheyAreWritten() throws Exception {
        var terms = WealthTaxTerms.from(load("wealth-tax:\n  interval: \"3600\"\n  inactive-days: 3.0\n"));
        assertThat(terms.intervalMillis()).isEqualTo(3_600_000);
        assertThat(terms.inactiveMillis()).isEqualTo(3 * 86_400_000L);
    }

    @Test
    void theMasterSwitchBeingOffIsNamedOnlyWhenTheWealthTaxIsOn() throws Exception {
        assertThat(warnings(load("tax:\n  enabled: false\nwealth-tax:\n  enabled: true\n"))).singleElement().asString()
                .contains("wealth-tax.enabled is true", "tax.enabled is false", "no wealth tax is collected");
        assertThat(warnings(load("tax:\n  enabled: false\n"))).isEmpty();
    }

    @Test
    void theOldKeysOfVersionTwoDoNotSwitchTheTaxOn() throws Exception {
        var config = load("tax:\n  wealth-tax:\n    enabled: true\n    interval: 3600\n");
        assertThat(config.isWealthTaxEnabled()).isFalse();
        assertThat(config.getWealthTaxInterval()).isEqualTo(86400);
    }
}
