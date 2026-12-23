package com.ultikits.plugins.economy.i18n;

import com.ultikits.plugins.economy.UltiEconomy;
import com.ultikits.plugins.economy.i18n.UltiEconomyLanguageCatalogueTest.Catalogue;
import com.ultikits.ultitools.UltiTools;
import com.ultikits.ultitools.abstracts.UltiToolsPlugin;
import com.ultikits.ultitools.context.BeanRegistry;
import com.ultikits.ultitools.text.Messages;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

import java.util.Map;
import java.util.regex.Pattern;

import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;

/**
 * Test support for reading the shipped message definitions.
 */
public final class CatalogueText {

    private CatalogueText() {
    }

    /** The catalogue for {@code code} ({@code "en"} or {@code "zh"}) as a key-to-text map. */
    public static Map<String, String> entries(String code) {
        try {
            for (Catalogue c : UltiEconomyLanguageCatalogueTest.loadModuleCatalogues()) {
                if (c.code.equals(code)) {
                    return c.entries;
                }
            }
        } catch (Exception e) {
            throw new IllegalStateException("cannot read the module's catalogues", e);
        }
        throw new IllegalArgumentException("no catalogue for language " + code);
    }

    /** The text {@code key} has in {@code code}'s catalogue; fails loudly when the key is missing. */
    public static String text(String code, String key) {
        String text = entries(code).get(key);
        if (text == null) {
            throw new AssertionError("messages/" + code + ".yml has no key " + key);
        }
        var matcher = Pattern.compile("(?<!\\\\)<([a-z][a-z0-9_]*)>").matcher(text);
        var template = matcher.replaceAll(match -> TagResolver.standard().has(match.group(1)) ? match.group() : "%s");
        var parsed = MiniMessage.miniMessage().deserialize(template);
        return PlainTextComponentSerializer.plainText().serialize(parsed);
    }

    public static void bind(UltiToolsPlugin stub, String code) {
        UltiTools.getInstance().getConfig().set("fallback-language", code);
        var messages = UltiEconomy.getPluginManager().getPluginList().stream()
                .filter(UltiEconomy.class::isInstance).findFirst().orElseThrow()
                .getBeanRegistry().getBean(Messages.class);
        var context = stub.getBeanRegistry();
        if (context == null) {
            context = mock(BeanRegistry.class);
            lenient().when(stub.getBeanRegistry()).thenReturn(context);
        }
        lenient().when(context.getBean(Messages.class)).thenReturn(messages);
        if (stub instanceof UltiEconomy) {
            try {
                var field = UltiEconomy.class.getDeclaredField("messages");
                field.setAccessible(true);
                field.set(stub, messages);
            } catch (ReflectiveOperationException exception) {
                throw new AssertionError("Cannot supply messages to the legacy test fixture", exception);
            }
        }
    }

}
