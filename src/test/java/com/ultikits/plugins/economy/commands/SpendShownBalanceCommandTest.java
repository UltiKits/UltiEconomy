package com.ultikits.plugins.economy.commands;

import com.ultikits.plugins.economy.UltiEconomy;
import com.ultikits.plugins.economy.entity.CurrencyBalanceEntity;
import com.ultikits.plugins.economy.entity.PlayerAccountEntity;
import com.ultikits.plugins.economy.entity.TreasuryEntity;
import com.ultikits.plugins.economy.service.EconomyService;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.testkit.config.ConfigOverride;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import com.ultikits.ultitools.testkit.text.MessageAssertions;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.ultitools.text.Messages;
import fixture.economy.vault.VaultPresenceFixture;
import net.kyori.adventure.text.Component;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

/** UltiKits/UltiEconomy#120 through the commands, on wallets and a treasury that 5.0.0 left 0.00000000000000002 short. */
@UltiToolsTest(value = {VaultPresenceFixture.class, UltiEconomy.class}, config = @ConfigOverride(
        module = UltiEconomy.class, file = "config/currencies.yml", key = "currencies",
        value = "{coins: {display-name: Coins, primary: true}, gems: {display-name: Gems, symbol: G, bank-enabled: true}}"))
class SpendShownBalanceCommandTest {
    private static final double SHORT = 0.30 - 0.10;

    @Autowired private UltiEconomy module;
    @Autowired private EconomyService economy;

    private PlayerMock player;
    private Messages messages;

    @BeforeEach
    void setUp(ServerMock server) throws Exception {
        player = server.addPlayer();
        player.setOp(true);
        messages = module.getBeanRegistry().getBean(Messages.class);
        String uuid = player.getUniqueId().toString();
        assertThat(economy.setCash(player.getUniqueId(), 1)).isTrue();
        assertThat(economy.setCash(player.getUniqueId(), 1, "gems")).isTrue();
        // Written past the service, as 5.0.0 stored them.
        var accounts = module.getDataOperator(PlayerAccountEntity.class);
        var account = accounts.query().where("uuid").eq(uuid).list().getFirst();
        account.setCash(SHORT);
        accounts.update(account);
        var balances = module.getDataOperator(CurrencyBalanceEntity.class);
        var balance = balances.query().where("uuid").eq(uuid).and("currency_id").eq("gems").list().getFirst();
        balance.setCash(SHORT);
        balances.update(balance);
        var treasury = module.getDataOperator(TreasuryEntity.class);
        treasury.getAll().forEach(row -> treasury.delById(row.getId()));
        for (String currency : new String[]{"coins", "gems"}) {
            treasury.insert(TreasuryEntity.builder().currencyId(currency).balance(SHORT).build());
        }
        while (player.nextComponentMessage() != null) {
        }
    }

    @ParameterizedTest
    @CsvSource({"coins, '', '$'", "gems, ' gems', 'G'"})
    void aNoteTakesTheWholeShownBalance(String currency, String suffix, String symbol, ServerMock server) {
        dispatch(server, "note 0.21" + suffix);
        message("economy.error.insufficient_balance");
        dispatch(server, "note 0.20" + suffix);
        message("economy.note.created", amount(symbol + "0.20"));
        assertThat(cash(currency)).isEqualTo(0.0);
        assertThat(module.getMoneyNoteFactory().getNoteValue(player.getInventory().getItemInMainHand())).isEqualTo(0.2);
    }

    @ParameterizedTest
    @CsvSource({"coins, '', '$'", "gems, ' gems', 'G'"})
    void ecoTakesTheWholeShownBalance(String currency, String suffix, String symbol, ServerMock server) {
        dispatch(server, "eco take " + player.getName() + " 0.21" + suffix);
        message("economy.error.insufficient_balance");
        dispatch(server, "eco take " + player.getName() + " 0.20" + suffix);
        message("economy.admin.took", Arg.string("player", player.getName()), amount(symbol + "0.20"));
        assertThat(cash(currency)).isEqualTo(0.0);
    }

    @ParameterizedTest
    @CsvSource({"coins, '', '$'", "gems, ' gems', 'G'"})
    void theWholeShownTreasuryCanBeWithdrawn(String currency, String suffix, String symbol, ServerMock server) {
        dispatch(server, "eco treasury withdraw 0.21" + suffix);
        message("economy.treasury.insufficient");
        dispatch(server, "eco treasury withdraw 0.20" + suffix);
        message("economy.treasury.withdrawn", amount(symbol + "0.20"));
        assertThat(module.getDataOperator(TreasuryEntity.class).query().where("currency_id").eq(currency).list())
                .singleElement().satisfies(row -> assertThat(row.getBalance()).isEqualTo(0.0));
    }

    /** Turning cash into notes and back never leaves more than there was. */
    @ParameterizedTest
    @CsvSource({"1000, 0", "5000000000, 0.00001", "50000000000, 0.0001"})
    void aNoteAndItsRedemptionNeverGainAnything(double balance, BigDecimal unit, ServerMock server) {
        assertThat(economy.setCash(player.getUniqueId(), balance)).isTrue();
        BigDecimal before = BigDecimal.valueOf(balance);
        for (int i = 1; i <= 60; i++) {
            BigDecimal value = BigDecimal.valueOf(i, 2 + i % 5).add(i % 2 == 0 ? unit.divide(BigDecimal.TWO) : BigDecimal.ZERO);
            dispatch(server, "note " + value.toPlainString());
            dispatch(server, "note redeem");
            BigDecimal after = BigDecimal.valueOf(cash("coins"));
            assertThat(player.getInventory().isEmpty()).isTrue();
            assertThat(after).isLessThanOrEqualTo(before)
                    .isGreaterThanOrEqualTo(before.subtract(unit.multiply(BigDecimal.TWO)));
            before = after;
        }
    }

    private double cash(String currency) {
        String uuid = player.getUniqueId().toString();
        return "coins".equals(currency)
                ? module.getDataOperator(PlayerAccountEntity.class).query().where("uuid").eq(uuid).list().getFirst().getCash()
                : module.getDataOperator(CurrencyBalanceEntity.class).query().where("uuid").eq(uuid)
                        .and("currency_id").eq(currency).list().getFirst().getCash();
    }

    private void dispatch(ServerMock server, String command) {
        assertThat(server.dispatchCommand(player, command)).isTrue();
    }

    private void message(String key, Arg... arguments) {
        new MessageAssertions(messages).assertMessage(player, messages.key(key), arguments);
    }

    private static Arg amount(String value) {
        return Arg.component("amount", Component.text(value));
    }
}
