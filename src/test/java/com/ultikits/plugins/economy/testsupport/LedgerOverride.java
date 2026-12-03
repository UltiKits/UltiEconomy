package com.ultikits.plugins.economy.testsupport;

import com.ultikits.plugins.economy.UltiEconomy;
import com.ultikits.plugins.economy.service.EconomyService;
import com.ultikits.ultitools.testkit.beans.BeanOverrides;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;

public final class LedgerOverride implements InvocationHandler {
    private EconomyService delegate;

    public static void install(BeanOverrides beans) {
        var service = (EconomyService) Proxy.newProxyInstance(EconomyService.class.getClassLoader(),
                new Class<?>[]{EconomyService.class}, new LedgerOverride());
        beans.replace(UltiEconomy.class, EconomyService.class, service);
    }

    public static void use(EconomyService bean, EconomyService delegate) {
        ((LedgerOverride) Proxy.getInvocationHandler(bean)).delegate = delegate;
    }

    @Override
    public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
        if (method.getDeclaringClass() == Object.class) {
            return switch (method.getName()) {
                case "equals" -> proxy == args[0];
                case "hashCode" -> System.identityHashCode(proxy);
                default -> getClass().getSimpleName();
            };
        }
        try {
            return method.invoke(delegate, args);
        } catch (InvocationTargetException exception) {
            throw exception.getCause();
        }
    }
}
