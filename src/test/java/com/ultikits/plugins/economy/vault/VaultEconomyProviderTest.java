package com.ultikits.plugins.economy.vault;

import com.ultikits.plugins.economy.config.EconomyConfig;
import com.ultikits.plugins.economy.entity.PlayerAccountEntity;
import com.ultikits.plugins.economy.i18n.CatalogueText;
import com.ultikits.plugins.economy.service.EconomyService;
import com.ultikits.ultitools.abstracts.UltiToolsPlugin;
import net.milkbowl.vault.economy.EconomyResponse;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.List;
import java.util.OptionalDouble;
import java.util.UUID;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("VaultEconomyProvider Tests")
class VaultEconomyProviderTest extends com.ultikits.plugins.economy.testsupport.LiveEconomy {

    @Mock private EconomyService economyService;
    @Mock private OfflinePlayer offlinePlayer;

    private EconomyConfig config;
    private VaultEconomyProvider provider;

    private static final UUID PLAYER_UUID = UUID.fromString("550e8400-e29b-41d4-a716-446655440000");

    @BeforeEach
    void setUp() {
        config = new EconomyConfig();
        provider = speaking("en");
        lenient().when(offlinePlayer.getUniqueId()).thenReturn(PLAYER_UUID);
        lenient().when(offlinePlayer.getName()).thenReturn("Steve");
    }

    private VaultEconomyProvider speaking(String code) {
        UltiToolsPlugin plugin = mock(UltiToolsPlugin.class);
        CatalogueText.bind(plugin, code);
        return new VaultEconomyProvider(economyService, config, plugin);
    }

    @Test
    void zeroChangesOnlyReadTheAccount() {
        var account = PlayerAccountEntity.builder().cash(25.0).build();
        when(economyService.getAccount(PLAYER_UUID)).thenReturn(account);
        for (double zero : new double[]{0.0, -0.0}) {
            for (var result : List.of(provider.withdrawPlayer(offlinePlayer, zero),
                    provider.depositPlayer(offlinePlayer, zero))) {
                assertThat(result.type).isEqualTo(EconomyResponse.ResponseType.SUCCESS);
                assertThat(result.amount).isEqualTo(0.0);
                assertThat(result.balance).isEqualTo(25.0);
                assertThat(result.errorMessage).isEmpty();
            }
        }
        verify(economyService, times(4)).getAccount(PLAYER_UUID);
        verifyNoMoreInteractions(economyService);
    }

    @Test
    void invalidAmountsNeverMutateCash() {
        for (double amount : new double[]{-1, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY}) {
            assertThat(provider.withdrawPlayer(offlinePlayer, amount).transactionSuccess()).isFalse();
            assertThat(provider.depositPlayer(offlinePlayer, amount).transactionSuccess()).isFalse();
        }
        // Both operations report the current balance for each non-finite input.
        verify(economyService, times(6)).getCash(PLAYER_UUID);
        verifyNoMoreInteractions(economyService);
    }

    @Nested
    @DisplayName("Error messages follow the language setting: shop plugins show them to players")
    class ErrorMessageLanguageTests {

        private List<String> failures(VaultEconomyProvider p) {
            when(economyService.takeCashWithBalance(PLAYER_UUID, 50.0)).thenReturn(OptionalDouble.empty());
            when(economyService.addCashWithBalance(PLAYER_UUID, 50.0)).thenReturn(OptionalDouble.empty());
            return Arrays.asList(
                    p.withdrawPlayer(offlinePlayer, 50.0).errorMessage,
                    p.withdrawPlayer(offlinePlayer, -1.0).errorMessage,
                    p.depositPlayer(offlinePlayer, 50.0).errorMessage,
                    p.depositPlayer(offlinePlayer, -1.0).errorMessage,
                    p.createBank("guild", offlinePlayer).errorMessage);
        }

        @Test
        @DisplayName("under language: zh, insufficient funds, negative amounts, a failed deposit and shared banks are Chinese")
        void chinese() {
            for (String message : failures(speaking("zh"))) {
                assertThat(message).matches(".*\\p{IsHan}.*");
            }
        }

        @Test
        @DisplayName("under language: en the messages are the English texts callers received before")
        void english() {
            assertThat(failures(speaking("en"))).containsExactly(
                    "Insufficient funds",
                    "Cannot withdraw negative amount",
                    "Deposit failed",
                    "Cannot deposit negative amount",
                    "UltiEconomy does not support Vault shared banks");
        }
    }

    @Nested
    @DisplayName("Basic Info")
    class BasicInfoTests {

        @Test
        @DisplayName("isEnabled returns true")
        void isEnabled() {
            assertThat(provider.isEnabled()).isTrue();
        }

        @Test
        @DisplayName("getName returns UltiEconomy")
        void getName() {
            assertThat(provider.getName()).isEqualTo("UltiEconomy");
        }

        @Test
        @DisplayName("hasBankSupport returns false (Vault shared banks not supported)")
        void hasBankSupport() {
            assertThat(provider.hasBankSupport()).isFalse();
        }

        @Test
        @DisplayName("fractionalDigits returns 2")
        void fractionalDigits() {
            assertThat(provider.fractionalDigits()).isEqualTo(2);
        }

        @Test
        @DisplayName("currencyNameSingular from config")
        void currencyNameSingular() {
            config.setCurrencyName("Gold");
            assertThat(provider.currencyNameSingular()).isEqualTo("Gold");
        }

        @Test
        @DisplayName("currencyNamePlural from config")
        void currencyNamePlural() {
            config.setCurrencyName("Gold");
            assertThat(provider.currencyNamePlural()).isEqualTo("Gold");
        }

        @Test
        @DisplayName("format uses service format")
        void format() {
            when(economyService.formatAmount(1234.5)).thenReturn("$1,234.50");
            assertThat(provider.format(1234.5)).isEqualTo("$1,234.50");
        }
    }

    @Nested
    @DisplayName("Account Operations")
    class AccountTests {

        @Test
        @DisplayName("hasAccount delegates to service")
        void hasAccount() {
            when(economyService.hasAccount(PLAYER_UUID)).thenReturn(true);
            assertThat(provider.hasAccount(offlinePlayer)).isTrue();
        }

        @Test
        @DisplayName("hasAccount with world delegates to non-world version")
        void hasAccountWithWorld() {
            when(economyService.hasAccount(PLAYER_UUID)).thenReturn(true);
            assertThat(provider.hasAccount(offlinePlayer, "world")).isTrue();
        }

        @Test
        @DisplayName("createPlayerAccount delegates to createAccountIfAbsent")
        void createAccount() {
            when(economyService.createAccountIfAbsent(PLAYER_UUID, "Steve")).thenReturn(true);

            boolean result = provider.createPlayerAccount(offlinePlayer);
            assertThat(result).isTrue();
            verify(economyService).createAccountIfAbsent(PLAYER_UUID, "Steve");
        }

        @Test
        @DisplayName("createPlayerAccount returns false if already exists")
        void createAccountAlreadyExists() {
            when(economyService.createAccountIfAbsent(PLAYER_UUID, "Steve")).thenReturn(false);

            boolean result = provider.createPlayerAccount(offlinePlayer);
            assertThat(result).isFalse();
            verify(economyService).createAccountIfAbsent(PLAYER_UUID, "Steve");
        }

        @Test
        @DisplayName("createPlayerAccount with world delegates to non-world version")
        void createPlayerAccountWithWorld() {
            when(economyService.createAccountIfAbsent(PLAYER_UUID, "Steve")).thenReturn(true);

            boolean result = provider.createPlayerAccount(offlinePlayer, "world");
            assertThat(result).isTrue();
            verify(economyService).createAccountIfAbsent(PLAYER_UUID, "Steve");
        }
    }

    @Nested
    @DisplayName("Balance Operations")
    class BalanceTests {

        @Test
        @DisplayName("getBalance delegates to getCash")
        void getBalance() {
            when(economyService.getCash(PLAYER_UUID)).thenReturn(1500.0);
            assertThat(provider.getBalance(offlinePlayer)).isEqualTo(1500.0);
        }

        @Test
        @DisplayName("getBalance with world delegates to non-world version")
        void getBalanceWithWorld() {
            when(economyService.getCash(PLAYER_UUID)).thenReturn(1500.0);
            assertThat(provider.getBalance(offlinePlayer, "world")).isEqualTo(1500.0);
        }

        @Test
        @DisplayName("has returns true when sufficient")
        void hasSufficient() {
            when(economyService.getCash(PLAYER_UUID)).thenReturn(1000.0);
            assertThat(provider.has(offlinePlayer, 500.0)).isTrue();
        }

        @Test
        @DisplayName("has returns false when insufficient")
        void hasInsufficient() {
            when(economyService.getCash(PLAYER_UUID)).thenReturn(1000.0);
            assertThat(provider.has(offlinePlayer, 1500.0)).isFalse();
        }

        @Test
        @DisplayName("has with world delegates to non-world version")
        void hasWithWorld() {
            when(economyService.getCash(PLAYER_UUID)).thenReturn(1000.0);
            assertThat(provider.has(offlinePlayer, "world", 500.0)).isTrue();
        }
    }

    @Nested
    @DisplayName("Withdraw Operations")
    class WithdrawTests {

        @Test
        @DisplayName("withdrawPlayer success")
        void withdrawSuccess() {
            when(economyService.takeCashWithBalance(PLAYER_UUID, 300.0)).thenReturn(OptionalDouble.of(700.0));

            EconomyResponse response = provider.withdrawPlayer(offlinePlayer, 300.0);
            assertThat(response.transactionSuccess()).isTrue();
            assertThat(response.amount).isEqualTo(300.0);
            assertThat(response.balance).isEqualTo(700.0);
        }

        @Test
        @DisplayName("withdrawPlayer failure — insufficient funds")
        void withdrawFailure() {
            when(economyService.takeCashWithBalance(PLAYER_UUID, 5000.0)).thenReturn(OptionalDouble.empty());
            when(economyService.getCash(PLAYER_UUID)).thenReturn(100.0);

            EconomyResponse response = provider.withdrawPlayer(offlinePlayer, 5000.0);
            assertThat(response.transactionSuccess()).isFalse();
        }

        @Test
        @DisplayName("withdrawPlayer negative amount returns failure")
        void withdrawNegative() {
            EconomyResponse response = provider.withdrawPlayer(offlinePlayer, -100);
            assertThat(response.transactionSuccess()).isFalse();
        }

        @Test
        @DisplayName("withdrawPlayer with world delegates to non-world version")
        void withdrawWithWorld() {
            when(economyService.takeCashWithBalance(PLAYER_UUID, 200.0)).thenReturn(OptionalDouble.of(800.0));

            EconomyResponse response = provider.withdrawPlayer(offlinePlayer, "world", 200.0);
            assertThat(response.transactionSuccess()).isTrue();
        }
    }

    @Nested
    @DisplayName("Deposit Operations")
    class DepositTests {

        @Test
        @DisplayName("depositPlayer success")
        void depositSuccess() {
            when(economyService.addCashWithBalance(PLAYER_UUID, 500.0)).thenReturn(OptionalDouble.of(1500.0));

            EconomyResponse response = provider.depositPlayer(offlinePlayer, 500.0);
            assertThat(response.transactionSuccess()).isTrue();
            assertThat(response.amount).isEqualTo(500.0);
            assertThat(response.balance).isEqualTo(1500.0);
        }

        @Test
        @DisplayName("depositPlayer failure")
        void depositFailure() {
            when(economyService.addCashWithBalance(PLAYER_UUID, 500.0)).thenReturn(OptionalDouble.empty());
            when(economyService.getCash(PLAYER_UUID)).thenReturn(1000.0);

            EconomyResponse response = provider.depositPlayer(offlinePlayer, 500.0);
            assertThat(response.transactionSuccess()).isFalse();
        }

        @Test
        @DisplayName("depositPlayer negative amount returns failure")
        void depositNegative() {
            EconomyResponse response = provider.depositPlayer(offlinePlayer, -50);
            assertThat(response.transactionSuccess()).isFalse();
        }

        @Test
        @DisplayName("depositPlayer with world delegates to non-world version")
        void depositWithWorld() {
            when(economyService.addCashWithBalance(PLAYER_UUID, 300.0)).thenReturn(OptionalDouble.of(1300.0));

            EconomyResponse response = provider.depositPlayer(offlinePlayer, "world", 300.0);
            assertThat(response.transactionSuccess()).isTrue();
        }
    }

    /**
     * UltiKits/UltiEconomy#75: the name-based overloads act on the account of the player the server
     * already knows under that name, and refuse any other name without touching storage.
     */
    @Nested
    @DisplayName("Name-based methods")
    class NameBasedTests {

        private <T> T known(Supplier<T> call) {
            return resolving("Steve", offlinePlayer, call);
        }

        private <T> T resolving(String name, OfflinePlayer player, Supplier<T> call) {
            return resolving(name, player, false, call);
        }

        /** Runs {@code call} on a server whose player cache answers {@code name} with {@code player}. */
        private <T> T resolving(String name, OfflinePlayer player, boolean onlineMode, Supplier<T> call) {
            try (MockedStatic<Bukkit> bukkit = mockStatic(Bukkit.class)) {
                bukkit.when(Bukkit::getOnlineMode).thenReturn(onlineMode);
                bukkit.when(() -> Bukkit.getOfflinePlayerIfCached(name)).thenReturn(player);
                T result = call.get();
                // The lookup that may ask Mojang and block the server thread is never used.
                bukkit.verify(() -> Bukkit.getOfflinePlayer(anyString()), never());
                return result;
            }
        }

        @Test
        @DisplayName("a known name reads the same account as its OfflinePlayer")
        void knownNameReads() {
            when(economyService.hasAccount(PLAYER_UUID)).thenReturn(true);
            when(economyService.getCash(PLAYER_UUID)).thenReturn(750.0);

            assertThat(known(() -> provider.hasAccount("Steve"))).isTrue();
            assertThat(known(() -> provider.hasAccount("Steve", "world"))).isTrue();
            assertThat(known(() -> provider.getBalance("Steve"))).isEqualTo(750.0);
            assertThat(known(() -> provider.getBalance("Steve", "world"))).isEqualTo(750.0);
            assertThat(known(() -> provider.has("Steve", 750.0))).isTrue();
            assertThat(known(() -> provider.has("Steve", "world", 750.0))).isTrue();
            assertThat(known(() -> provider.has("Steve", 750.01))).isFalse();
        }

        @Test
        @DisplayName("a known name creates, credits and debits the same account as its OfflinePlayer")
        void knownNameWrites() {
            when(economyService.createAccountIfAbsent(PLAYER_UUID, "Steve")).thenReturn(true);
            when(economyService.addCashWithBalance(PLAYER_UUID, 25.0)).thenReturn(OptionalDouble.of(125.0));
            when(economyService.takeCashWithBalance(PLAYER_UUID, 25.0)).thenReturn(OptionalDouble.of(75.0));

            assertThat(known(() -> provider.createPlayerAccount("Steve"))).isTrue();
            assertThat(known(() -> provider.createPlayerAccount("Steve", "world"))).isTrue();
            for (EconomyResponse credit : List.of(known(() -> provider.depositPlayer("Steve", 25.0)),
                    known(() -> provider.depositPlayer("Steve", "world", 25.0)))) {
                assertThat(credit.type).isEqualTo(EconomyResponse.ResponseType.SUCCESS);
                assertThat(credit.amount).isEqualTo(25.0);
                assertThat(credit.balance).isEqualTo(125.0);
            }
            for (EconomyResponse debit : List.of(known(() -> provider.withdrawPlayer("Steve", 25.0)),
                    known(() -> provider.withdrawPlayer("Steve", "world", 25.0)))) {
                assertThat(debit.type).isEqualTo(EconomyResponse.ResponseType.SUCCESS);
                assertThat(debit.amount).isEqualTo(25.0);
                assertThat(debit.balance).isEqualTo(75.0);
            }
        }

        @Test
        @DisplayName("an unknown name creates and credits nothing, and says the player was not found")
        void unknownNameIsRefused() {
            assertRefused("Nobody", null);
        }

        @Test
        @DisplayName("in offline mode a name in other letter case is another player, so every method refuses it")
        void otherLetterCaseIsRefusedInOfflineMode() {
            // The server's lookup ignores case, so asking for "STEVE" finds Steve, whose account is his own.
            assertRefused("STEVE", offlinePlayer);
        }

        @Test
        @DisplayName("in offline mode a cached player whose name the server cannot tell is refused")
        void namelessPlayerIsRefusedInOfflineMode() {
            assertRefused("Steve", mock(OfflinePlayer.class));
        }

        @Test
        @DisplayName("in online mode letter case does not matter, because no two accounts differ only in case")
        void otherLetterCaseIsTheSamePlayerInOnlineMode() {
            when(economyService.getCash(PLAYER_UUID)).thenReturn(750.0);

            assertThat(resolving("STEVE", offlinePlayer, true, () -> provider.getBalance("STEVE"))).isEqualTo(750.0);
        }

        /** Every name-based method refuses {@code name}, which the server's lookup answers with {@code found}. */
        private void assertRefused(String name, OfflinePlayer found) {
            assertThat(resolving(name, found, () -> provider.hasAccount(name))).isFalse();
            assertThat(resolving(name, found, () -> provider.hasAccount(name, "world"))).isFalse();
            assertThat(resolving(name, found, () -> provider.createPlayerAccount(name))).isFalse();
            assertThat(resolving(name, found, () -> provider.createPlayerAccount(name, "world"))).isFalse();
            assertThat(resolving(name, found, () -> provider.getBalance(name))).isZero();
            assertThat(resolving(name, found, () -> provider.getBalance(name, "world"))).isZero();
            assertThat(resolving(name, found, () -> provider.has(name, 0.0))).isFalse();
            assertThat(resolving(name, found, () -> provider.has(name, "world", 0.0))).isFalse();
            for (EconomyResponse refused : List.of(resolving(name, found, () -> provider.depositPlayer(name, 25.0)),
                    resolving(name, found, () -> provider.depositPlayer(name, "world", 25.0)),
                    resolving(name, found, () -> provider.withdrawPlayer(name, 25.0)),
                    resolving(name, found, () -> provider.withdrawPlayer(name, "world", 25.0)))) {
                assertThat(refused.type).isEqualTo(EconomyResponse.ResponseType.FAILURE);
                assertThat(refused.amount).isZero();
                assertThat(refused.balance).isZero();
                assertThat(refused.errorMessage).isEqualTo("Player not found");
            }
            verifyNoInteractions(economyService);
        }

        @Test
        @DisplayName("a null or blank name is an unknown name, not an exception")
        void missingNameIsRefused() {
            for (String name : new String[]{null, "", " "}) {
                assertThat(provider.hasAccount(name)).isFalse();
                assertThat(provider.depositPlayer(name, 25.0).errorMessage).isEqualTo("Player not found");
            }
            verifyNoInteractions(economyService);
        }
    }

    @Nested
    @DisplayName("Bank Account Operations (Vault shared banks — not supported)")
    class VaultBankTests {

        @Test
        @DisplayName("createBank returns not implemented")
        void createBank() {
            EconomyResponse response = provider.createBank("TestBank", offlinePlayer);
            assertThat(response.transactionSuccess()).isFalse();
            assertThat(response.type).isEqualTo(EconomyResponse.ResponseType.NOT_IMPLEMENTED);
        }

        @Test
        @DisplayName("deleteBank returns not implemented")
        void deleteBank() {
            EconomyResponse response = provider.deleteBank("TestBank");
            assertThat(response.transactionSuccess()).isFalse();
            assertThat(response.type).isEqualTo(EconomyResponse.ResponseType.NOT_IMPLEMENTED);
        }

        @Test
        @DisplayName("bankBalance returns not implemented")
        void bankBalance() {
            EconomyResponse response = provider.bankBalance("TestBank");
            assertThat(response.transactionSuccess()).isFalse();
            assertThat(response.type).isEqualTo(EconomyResponse.ResponseType.NOT_IMPLEMENTED);
        }

        @Test
        @DisplayName("isBankOwner returns not implemented")
        void isBankOwner() {
            EconomyResponse response = provider.isBankOwner("TestBank", offlinePlayer);
            assertThat(response.transactionSuccess()).isFalse();
            assertThat(response.type).isEqualTo(EconomyResponse.ResponseType.NOT_IMPLEMENTED);
        }

        @Test
        @DisplayName("isBankMember returns not implemented")
        void isBankMember() {
            EconomyResponse response = provider.isBankMember("TestBank", offlinePlayer);
            assertThat(response.transactionSuccess()).isFalse();
            assertThat(response.type).isEqualTo(EconomyResponse.ResponseType.NOT_IMPLEMENTED);
        }

        @Test
        @DisplayName("bankDeposit returns not implemented")
        void bankDeposit() {
            EconomyResponse response = provider.bankDeposit("TestBank", 100.0);
            assertThat(response.transactionSuccess()).isFalse();
            assertThat(response.type).isEqualTo(EconomyResponse.ResponseType.NOT_IMPLEMENTED);
        }

        @Test
        @DisplayName("bankWithdraw returns not implemented")
        void bankWithdraw() {
            EconomyResponse response = provider.bankWithdraw("TestBank", 100.0);
            assertThat(response.transactionSuccess()).isFalse();
            assertThat(response.type).isEqualTo(EconomyResponse.ResponseType.NOT_IMPLEMENTED);
        }

        @Test
        @DisplayName("getBanks returns empty list")
        void getBanks() {
            assertThat(provider.getBanks()).isEmpty();
        }

        @Test
        @DisplayName("bankHas returns not implemented")
        void bankHas() {
            EconomyResponse response = provider.bankHas("TestBank", 100.0);
            assertThat(response.transactionSuccess()).isFalse();
            assertThat(response.type).isEqualTo(EconomyResponse.ResponseType.NOT_IMPLEMENTED);
        }

        @Test
        @DisplayName("createBank with string player returns not implemented")
        void createBankString() {
            EconomyResponse response = provider.createBank("TestBank", "Steve");
            assertThat(response.transactionSuccess()).isFalse();
            assertThat(response.type).isEqualTo(EconomyResponse.ResponseType.NOT_IMPLEMENTED);
        }

        @Test
        @DisplayName("isBankOwner with string player returns not implemented")
        void isBankOwnerString() {
            EconomyResponse response = provider.isBankOwner("TestBank", "Steve");
            assertThat(response.transactionSuccess()).isFalse();
            assertThat(response.type).isEqualTo(EconomyResponse.ResponseType.NOT_IMPLEMENTED);
        }

        @Test
        @DisplayName("isBankMember with string player returns not implemented")
        void isBankMemberString() {
            EconomyResponse response = provider.isBankMember("TestBank", "Steve");
            assertThat(response.transactionSuccess()).isFalse();
            assertThat(response.type).isEqualTo(EconomyResponse.ResponseType.NOT_IMPLEMENTED);
        }
    }
}
