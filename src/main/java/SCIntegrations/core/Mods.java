package SCIntegrations.core;

import net.minecraftforge.fml.common.Loader;

/** The mods SignalCraft is integrated with; an integration is only registered when its mod is present. */
public enum Mods {
    PROJECT_RED(Mods.PROJECT_RED_ID),
    OPEN_COMPUTERS(Mods.OPEN_COMPUTERS_ID);

    // compile-time constants, also used in @Optional annotations
    public static final String PROJECT_RED_ID = "projectred-core";
    public static final String OPEN_COMPUTERS_ID = "opencomputers";

    public final String modId;

    Mods(String modId) {
        this.modId = modId;
    }

    public boolean isLoaded() {
        return Loader.isModLoaded(this.modId);
    }
}
