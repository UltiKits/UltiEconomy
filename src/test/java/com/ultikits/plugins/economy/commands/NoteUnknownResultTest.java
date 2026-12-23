package com.ultikits.plugins.economy.commands;

import com.ultikits.plugins.economy.UltiEconomy;
import com.ultikits.plugins.economy.service.EconomyService;
import com.ultikits.plugins.economy.service.EconomyTestWorld;
import com.ultikits.plugins.economy.testsupport.LedgerOverride;
import com.ultikits.ultitools.UltiTools;
import com.ultikits.ultitools.annotations.Autowired;
import com.ultikits.ultitools.exceptions.DataAccessException;
import com.ultikits.ultitools.exceptions.ErrorCode;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import com.ultikits.ultitools.testkit.beans.BeanOverrides;
import com.ultikits.ultitools.testkit.beans.ConfigureTestBeans;
import com.ultikits.ultitools.testkit.config.ConfigOverride;
import com.ultikits.ultitools.testkit.text.MessageAssertions;
import com.ultikits.ultitools.text.Messages;
import fixture.economy.vault.VaultPresenceFixture;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.block.BlockFace;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockito.stubbing.Answer;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.spy;

/**
 * A storage error can follow a stored write, so a note whose cash write throws has an unknown result
 * (UltiKits/UltiEconomy#109). The player and the log must say so, and money and notes stay as they are.
 */
@UltiToolsTest(value = {VaultPresenceFixture.class, UltiEconomy.class}, config = @ConfigOverride(
        module = UltiEconomy.class, file = "config/currencies.yml", key = "currencies",
        value = "{coins: {display-name: Coins, primary: true}, gems: {display-name: Gems}}"))
class NoteUnknownResultTest {
    @Autowired private UltiEconomy module;
    @Autowired private EconomyService ledger;

    private EconomyTestWorld world;
    private PlayerMock player;
    private Messages messages;
    private final List<String> errors = new ArrayList<>();
    private final Handler handler = new Handler() {
        @Override public void publish(LogRecord record) {
            if (record.getLevel() == Level.SEVERE) errors.add(record.getMessage());
        }
        @Override public void flush() { }
        @Override public void close() { }
    };

    @ConfigureTestBeans
    static void setLedger(BeanOverrides beans) {
        LedgerOverride.install(beans);
    }

    @BeforeEach
    void setUp(ServerMock server) {
        world = EconomyTestWorld.relational();
        LedgerOverride.use(ledger, world.service);
        player = server.addPlayer();
        player.setOp(true);
        player.setLocale(Locale.US);
        messages = module.getBeanRegistry().getBean(Messages.class);
        assertThat(world.service.setCash(player.getUniqueId(), 500)).isTrue();
        assertThat(world.service.setCash(player.getUniqueId(), 500, "gems")).isTrue();
        while (player.nextComponentMessage() != null) {
        }
        UltiTools.getInstance().getLogger().addHandler(handler);
    }

    @AfterEach
    void removeHandler() {
        UltiTools.getInstance().getLogger().removeHandler(handler);
    }

    @ParameterizedTest
    @CsvSource({"coins,true", "coins,false", "gems,true", "gems,false"})
    @DisplayName("a redemption whose write is stored but reports an error says that the result is unknown")
    void redeemWithUnknownResult(String currency, boolean byCommand, ServerMock server) {
        storeThenThrow();
        var note = hold(currency);

        redeem(server, byCommand);

        reply("economy.note.redeem_unknown", "not certain", "contact an administrator");
        assertThat(player.getInventory().getItemInMainHand()).isEqualTo(note);
        assertThat(world.service.getCash(player.getUniqueId(), currency)).isEqualTo(600);
        oneErrorLine("100.0 " + currency);
    }

    @ParameterizedTest
    @ValueSource(strings = {"coins", "gems"})
    @DisplayName("a note whose payment is stored but reports an error says that the result is unknown")
    void createWithUnknownResult(String currency, ServerMock server) {
        storeThenThrow();

        server.dispatchCommand(player, "note 100 " + currency);

        reply("economy.note.create_unknown", "not certain", "contact an administrator");
        assertThat(player.getInventory().isEmpty()).isTrue();
        assertThat(world.service.getCash(player.getUniqueId(), currency)).isEqualTo(400);
        oneErrorLine("100.0 " + currency);
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    @DisplayName("a refusal that wrote nothing keeps its own reply and logs no unknown result")
    void definiteRefusalsKeepTheirReplies(boolean byCommand, ServerMock server) {
        server.dispatchCommand(player, "note 5000");
        reply("economy.error.insufficient_balance", "Insufficient balance");

        LedgerOverride.use(ledger, world.contendedService());
        hold("coins");
        redeem(server, byCommand);
        reply("economy.error.busy", "please try again");

        LedgerOverride.use(ledger, EconomyTestWorld.relational().service);
        redeem(server, byCommand);
        reply("economy.error.operation_failed", "Operation failed");
        assertThat(errors).isEmpty();
    }

    /** The server fires one event per hand when a plain block is clicked, also for an empty off hand. */
    @Test
    @DisplayName("one click on a block redeems one note of a stack")
    void oneClickRedeemsOneNote(ServerMock server) {
        hold("coins");

        assertThat(click(server, EquipmentSlot.HAND).isCancelled()).isTrue();
        assertThat(click(server, EquipmentSlot.OFF_HAND).isCancelled()).isTrue();

        assertThat(world.service.getCash(player.getUniqueId())).isEqualTo(600);
        assertThat(player.getInventory().getItemInMainHand().getAmount()).isEqualTo(1);
        assertThat(player.nextComponentMessage()).isNotNull();
        assertThat(player.nextComponentMessage()).isNull();
    }

    @Test
    @DisplayName("the off-hand event of the same click does not redeem again after an unknown result")
    void sameClickDoesNotRepeatAnUnknownRedemption(ServerMock server) {
        storeThenThrow();
        var note = hold("coins");
        click(server, EquipmentSlot.HAND);
        LedgerOverride.use(ledger, world.service);

        assertThat(click(server, EquipmentSlot.OFF_HAND).isCancelled()).isTrue();

        reply("economy.note.redeem_unknown", "not certain");
        assertThat(world.service.getCash(player.getUniqueId())).isEqualTo(600);
        assertThat(player.getInventory().getItemInMainHand()).isEqualTo(note);
    }

    @Test
    @DisplayName("a large amount is logged in plain digits")
    void largeAmountIsLoggedInPlainDigits(ServerMock server) {
        storeThenThrow();
        player.getInventory().setItemInMainHand(module.getMoneyNoteFactory()
                .createNote("coins", 10_000_000, player.getUniqueId(), player.getName()));

        redeem(server, true);

        oneErrorLine("10000000 coins");
    }

    /** Every cash write is stored and then reports the error a lost MySQL connection gives. */
    private void storeThenThrow() {
        var service = spy(world.service);
        Answer<Object> answer = call -> {
            call.callRealMethod();
            throw new DataAccessException(ErrorCode.DATA_OPERATION_FAILED, "Failed to conditionally update entity",
                    new SQLException("Communications link failure\n\nThe last packet was sent 30,000 ms ago."));
        };
        doAnswer(answer).when(service).addCash(any(), anyDouble());
        doAnswer(answer).when(service).addCash(any(), anyDouble(), anyString());
        doAnswer(answer).when(service).takeCash(any(), anyDouble());
        doAnswer(answer).when(service).takeCash(any(), anyDouble(), anyString());
        LedgerOverride.use(ledger, service);
    }

    private org.bukkit.inventory.ItemStack hold(String currency) {
        var note = module.getMoneyNoteFactory().createNote(currency, 100, player.getUniqueId(), player.getName());
        note.setAmount(2);
        player.getInventory().setItemInMainHand(note);
        return note.clone();
    }

    private void redeem(ServerMock server, boolean byCommand) {
        if (byCommand) {
            server.dispatchCommand(player, "note redeem");
            return;
        }
        assertThat(click(server, EquipmentSlot.HAND).isCancelled()).isTrue();
    }

    private PlayerInteractEvent click(ServerMock server, EquipmentSlot hand) {
        var event = new PlayerInteractEvent(player, Action.RIGHT_CLICK_BLOCK, player.getInventory().getItem(hand),
                player.getWorld().getBlockAt(0, 1, 0), BlockFace.UP, hand);
        server.getPluginManager().callEvent(event);
        return event;
    }

    private void reply(String key, String... words) {
        assertThat(PlainTextComponentSerializer.plainText().serialize(messages.render(messages.key(key), player)))
                .contains(words);
        new MessageAssertions(messages).assertMessage(player, messages.key(key));
        assertThat(player.nextComponentMessage()).isNull();
    }

    /** One line with everything an administrator needs, and the driver's own reason without its line breaks. */
    private void oneErrorLine(String amount) {
        assertThat(errors).singleElement().satisfies(line -> assertThat(line)
                .contains(player.getName() + " (" + player.getUniqueId() + ")", amount,
                        "Failed to conditionally update entity: Communications link failure The last packet")
                .doesNotContain("\n"));
    }
}
