package com.ultikits.plugins.economy;

import com.ultikits.ultitools.abstracts.UltiToolsPlugin;
import com.ultikits.ultitools.annotations.UltiToolsModule;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("UltiEconomy Module")
class UltiEconomyTest {

    @Nested
    @DisplayName("Annotations")
    class AnnotationTests {

        @Test
        @DisplayName("class has @UltiToolsModule annotation")
        void hasUltiToolsModuleAnnotation() {
            UltiToolsModule annotation = UltiEconomy.class.getAnnotation(UltiToolsModule.class);
            assertThat(annotation).isNotNull();
        }

        @Test
        @DisplayName("extends UltiToolsPlugin")
        void extendsUltiToolsPlugin() {
            assertThat(UltiToolsPlugin.class).isAssignableFrom(UltiEconomy.class);
        }
    }

    @Nested
    @DisplayName("Methods")
    class MethodTests {

        @Test
        @DisplayName("has registerSelf method")
        void hasRegisterSelf() throws NoSuchMethodException {
            Method method = UltiEconomy.class.getMethod("registerSelf");
            assertThat(method).isNotNull();
            assertThat(method.getReturnType()).isEqualTo(boolean.class);
        }

        @Test
        @DisplayName("declares protected onUnregister() and overrides neither framework template method (UltiKits/UltiEconomy#22)")
        void declaresOnUnregisterHookOnly() throws NoSuchMethodException {
            Method hook = UltiEconomy.class.getDeclaredMethod("onUnregister");
            assertThat(Modifier.isProtected(hook.getModifiers())).isTrue();
            assertThat(hook.getReturnType()).isEqualTo(void.class);

            for (Method declared : UltiEconomy.class.getDeclaredMethods()) {
                assertThat(declared.getName())
                        .as("UltiEconomy must not override a final framework template method")
                        .isNotIn("unregisterSelf", "reloadSelf");
            }
        }

    }

}
