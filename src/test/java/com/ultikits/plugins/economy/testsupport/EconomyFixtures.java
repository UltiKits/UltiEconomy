package com.ultikits.plugins.economy.testsupport;

import com.ultikits.plugins.economy.UltiEconomy;
import com.ultikits.plugins.economy.config.EconomyConfig;
import com.ultikits.plugins.economy.entity.CurrencyBalanceEntity;
import com.ultikits.plugins.economy.entity.PlayerAccountEntity;
import com.ultikits.plugins.economy.listener.PlayerJoinListener;
import com.ultikits.plugins.economy.service.CurrencyManager;
import com.ultikits.plugins.economy.service.EconomyService;
import com.ultikits.plugins.economy.service.EconomyServiceImpl;
import com.ultikits.plugins.economy.service.InterestService;
import com.ultikits.plugins.economy.service.LeaderboardService;
import com.ultikits.plugins.economy.text.EconomyText;
import com.ultikits.ultitools.abstracts.UltiToolsPlugin;
import com.ultikits.ultitools.interfaces.DataOperator;

import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;

public final class EconomyFixtures {
    private EconomyFixtures() {
    }

    public static PlayerJoinListener join(EconomyService service, CurrencyManager currencies) {
        return new PlayerJoinListener(module(null, null, null, currencies), service);
    }

    public static EconomyServiceImpl economy(UltiToolsPlugin owner, DataOperator<PlayerAccountEntity> accounts,
                                             EconomyConfig config, DataOperator<CurrencyBalanceEntity> balances,
                                             CurrencyManager currencies) {
        var service = new EconomyServiceImpl(module(config, accounts, balances, currencies),
                EconomyText.messagesFor(owner));
        service.setTaxService(null);
        return set(service, "plugin", owner);
    }

    public static InterestService interest(UltiToolsPlugin owner, EconomyService service, EconomyConfig config,
                                           DataOperator<PlayerAccountEntity> accounts,
                                           DataOperator<CurrencyBalanceEntity> balances, CurrencyManager currencies) {
        return set(new InterestService(module(config, accounts, balances, currencies), service,
                EconomyText.messagesFor(owner)), "plugin", owner);
    }

    public static LeaderboardService leaderboard(EconomyConfig config, DataOperator<PlayerAccountEntity> accounts,
                                                 DataOperator<CurrencyBalanceEntity> balances, CurrencyManager currencies) {
        return new LeaderboardService(module(config, accounts, balances, currencies));
    }

    private static UltiEconomy module(EconomyConfig config, DataOperator<PlayerAccountEntity> accounts,
                                      DataOperator<CurrencyBalanceEntity> balances, CurrencyManager currencies) {
        var module = mock(UltiEconomy.class);
        lenient().when(module.getConfig(EconomyConfig.class)).thenReturn(config);
        lenient().when(module.getDataOperator(PlayerAccountEntity.class)).thenReturn(accounts);
        lenient().when(module.getDataOperator(CurrencyBalanceEntity.class)).thenReturn(balances);
        lenient().when(module.getCurrencyManager()).thenReturn(currencies);
        return module;
    }

    private static <T> T set(T target, String name, Object value) {
        try {
            var field = target.getClass().getDeclaredField(name);
            field.setAccessible(true);
            field.set(target, value);
            return target;
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError("Cannot set fixture field " + name, exception);
        }
    }
}
