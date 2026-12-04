package fixture.economy.vault;

import com.ultikits.ultitools.abstracts.UltiToolsPlugin;
import com.ultikits.ultitools.annotations.UltiToolsModule;
import org.mockbukkit.mockbukkit.MockBukkit;

@UltiToolsModule
public class VaultPresenceFixture extends UltiToolsPlugin {
    @Override
    public boolean registerSelf() {
        MockBukkit.createMockPlugin("Vault");
        return true;
    }
}
