package com.ultikits.plugins.economy;

import com.ultikits.plugins.economy.service.EconomyServiceImpl;
import com.ultikits.plugins.economy.testsupport.LiveEconomy;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.context.SimpleContainer;
import com.ultikits.ultitools.text.Messages;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.spy;

class CurrencyStartupTest extends LiveEconomy {
    @Autowired private UltiEconomy live;
    @TempDir Path folder;

    // Construct the service before the framework copies bundled files to the module folder.
    private UltiEconomy start() {
        UltiEconomy module = spy(new UltiEconomy());
        doAnswer(call -> live.getDataOperator(call.getArgument(0))).when(module).getDataOperator(any());
        doAnswer(call -> live.getConfig(call.getArgument(0))).when(module).getConfig(any(Class.class));
        module.setResourceFolderPath(folder.toString());
        SimpleContainer container = new SimpleContainer();
        try {
            container.registerBean(EconomyServiceImpl.class, module, live.getContext().getBean(Messages.class));
            assertThat(container.getBean(EconomyServiceImpl.class)).isNotNull();
            return module;
        } finally {
            container.close();
        }
    }

    @Test
    void freshInstallLoadsBundledCurrencies() {
        assertThat(start().getCurrencyManager().getPrimaryCurrencyId()).isEqualTo("coins");
        assertThat(folder.resolve("config/currencies.yml")).doesNotExist();
    }

    @Test
    void existingFileWithoutCurrenciesIsRejectedAndPreserved() throws IOException {
        Path file = Files.createDirectories(folder.resolve("config")).resolve("currencies.yml");
        Files.writeString(file, "other: true\n");

        assertThatThrownBy(this::start).hasRootCauseMessage("No 'currencies' section in currencies.yml");
        assertThat(Files.readString(file)).isEqualTo("other: true\n");
    }
}
