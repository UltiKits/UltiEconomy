package com.ultikits.plugins.economy.testsupport;

import com.ultikits.plugins.economy.UltiEconomy;
import com.ultikits.ultitools.testkit.UltiToolsTest;
import fixture.economy.vault.VaultPresenceFixture;

@UltiToolsTest({VaultPresenceFixture.class, UltiEconomy.class})
public abstract class LiveEconomy {
}
