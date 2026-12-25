package com.ultikits.plugins.economy.commands;

import com.ultikits.plugins.economy.UltiEconomy;
import com.ultikits.plugins.economy.config.EconomyConfig;
import com.ultikits.plugins.economy.service.EconomyService;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import com.ultikits.ultitools.testkit.config.ConfigOverride;
import com.ultikits.ultitools.testkit.text.MessageAssertions;
import com.ultikits.ultitools.text.Messages;
import fixture.economy.vault.VaultPresenceFixture;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.ServerMock;

import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;

@UltiToolsTest(value = {VaultPresenceFixture.class, UltiEconomy.class}, config = @ConfigOverride(
        module = UltiEconomy.class, entity = EconomyConfig.class, key = "bank.enabled", value = "false"))
class BankDisabledCommandTest {
    @Autowired
    private UltiEconomy module;
    @Autowired
    private EconomyService economy;

    @Test
    void disabledBankRefusesPrimaryReadAndWrites(ServerMock server) {
        var player = server.addPlayer();
        player.setOp(true);
        player.setLocale(Locale.SIMPLIFIED_CHINESE);
        while (player.nextComponentMessage() != null) {
        }
        var uuid = player.getUniqueId();
        var account = economy.getOrCreateAccount(uuid, player.getName());
        var messages = module.getBeanRegistry().getBean(Messages.class);

        for (String command : new String[]{"bank", "deposit 100", "withdraw 100",
                "bank coins", "deposit 100 coins", "withdraw 100 coins", "deposit abc", "deposit abc coins",
                "withdraw 0", "withdraw 0 coins", "deposit 1", "deposit 1 coins"}) {
            assertThat(server.dispatchCommand(player, command)).isTrue();
            new MessageAssertions(messages).assertMessage(player, messages.key("economy.error.bank_disabled"));
            assertThat(player.nextComponentMessage()).isNull();
        }
        assertThat(economy.getCash(uuid)).isEqualTo(account.getCash());
        assertThat(economy.getBank(uuid)).isEqualTo(account.getBank());
    }
}
