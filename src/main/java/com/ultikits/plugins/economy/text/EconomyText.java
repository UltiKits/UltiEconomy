package com.ultikits.plugins.economy.text;

import com.ultikits.plugins.economy.config.EconomyConfig;
import com.ultikits.ultitools.UltiTools;
import com.ultikits.ultitools.abstracts.UltiToolsPlugin;
import com.ultikits.ultitools.text.Arg;
import com.ultikits.ultitools.text.LocaleResolver;
import com.ultikits.ultitools.text.Messages;
import com.ultikits.ultitools.text.Text;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

public final class EconomyText {
    private EconomyText() {
    }

    public static Messages messagesFor(UltiToolsPlugin module) {
        var context = module.getContext();
        var messages = context == null ? null : context.getBean(Messages.class);
        if (messages == null) {
            throw new IllegalStateException("Messages not available for module " + module.getPluginName());
        }
        return messages;
    }

    public static void send(Messages messages, Audience recipient, String key, Arg... args) {
        messages.send(recipient, messages.key(key), args);
    }

    public static Component render(Messages messages, Audience recipient, String key, Arg... args) {
        return messages.render(messages.key(key), recipient, args);
    }

    public static String plain(Messages messages, String key, Arg... args) {
        var resolver = UltiTools.getInstance().getDependenceManagers().getContext().getBean(LocaleResolver.class);
        var locale = resolver.forced().orElseGet(resolver::fallback);
        return PlainTextComponentSerializer.plainText().serialize(messages.render(messages.key(key), locale, args));
    }

    public static String primaryCurrencyName(Messages messages, EconomyConfig config) {
        return config.usesBuiltInCurrencyName() ? plain(messages, EconomyConfig.CURRENCY_NAME_KEY) : config.getCurrencyName();
    }

    public static Arg currencyName(Messages messages, UltiToolsPlugin module, Audience recipient, boolean primary, String name) {
        var config = primary ? module.getConfig(EconomyConfig.class) : null;
        var display = config != null && config.usesBuiltInCurrencyName()
                ? render(messages, recipient, EconomyConfig.CURRENCY_NAME_KEY) : LegacyConfigText.text(name);
        return Arg.component("currency", display);
    }

    public static void usage(Messages messages, Audience recipient, String command, String description) {
        messages.send(recipient, messages.key("economy.help.usage"), Arg.string("command", command),
                Arg.text("description", Text.of(messages.key(description))));
    }
}
