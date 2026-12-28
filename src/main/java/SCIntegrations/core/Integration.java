package SCIntegrations.core;

import SCIntegrations.SCIntegrations;
import SCIntegrations.oc.digitalController.TileDigitalController;
import SCIntegrations.oc.digitalCrossController.TileDigitalCrossingController;
import SCIntegrations.oc.digitalDetector.BlockDigitalDetector;
import SCIntegrations.oc.digitalDetector.TileDigitalDetector;
import SCIntegrations.oc.digitalUnivController.TileDigitalUniversalController;
import SCIntegrations.projred.bundledAdvController.TileBundledAdvancedController;
import SCIntegrations.projred.bundledController.TileBundledController;
import SCIntegrations.projred.bundledCrossController.TileBundledCrossingController;
import SCIntegrations.projred.bundledReceiver.TileBundledReceiver;
import SCIntegrations.projred.bundledUnivController.TileBundledUniversalController;
import net.minecraft.block.Block;
import net.minecraft.util.ResourceLocation;
import signalcraft.entities.controllers.TileContReceBase;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

/**
 * Every block this addon adds. All of them are a controller/receiver box that
 * differs only in its tile entity, so one table replaces a Block and an
 * ItemBlock class per entry.
 */
public enum Integration {
    BUNDLED_CONTROLLER(Mods.PROJECT_RED, "BundledController", TileBundledController::new,
            "bundledController", "bundledActivated", "LightRece", false),
    BUNDLED_UNIVERSAL_CONTROLLER(Mods.PROJECT_RED, "BundledUniversalController", TileBundledUniversalController::new,
            "bundledUnivController", "bundledActivated", "UniversalRece", false),
    BUNDLED_ADVANCED_CONTROLLER(Mods.PROJECT_RED, "BundledAdvancedController", TileBundledAdvancedController::new,
            "bundledAdvController", "bundledActivated", "LightRece", false),
    BUNDLED_CROSSING_CONTROLLER(Mods.PROJECT_RED, "BundledCrossingController", TileBundledCrossingController::new,
            "bundledCrossController", "bundledActivated", "CrossRece", false),
    BUNDLED_RECEIVER(Mods.PROJECT_RED, "BundledReceiver", TileBundledReceiver::new,
            "bundledReceiver", "outputsBundled", "LightRece", false),
    DIGITAL_CONTROLLER(Mods.OPEN_COMPUTERS, "DigitalController", TileDigitalController::new,
            "digitalController", "computerActivated", "UniversalRece", true),
    DIGITAL_UNIVERSAL_CONTROLLER(Mods.OPEN_COMPUTERS, "DigitalUniversalController", TileDigitalUniversalController::new,
            "digitalUnivController", "computerActivated", "UniversalRece", true),
    DIGITAL_CROSSING_CONTROLLER(Mods.OPEN_COMPUTERS, "DigitalCrossingController", TileDigitalCrossingController::new,
            "digitalCrossingController", "computerActivated", "CrossRece", false),
    /** Track circuits; has the window of the RZZ desk. */
    DIGITAL_DETECTOR(Mods.OPEN_COMPUTERS, "DigitalDetector", TileDigitalDetector::new,
            "digitalDetector", "computerActivated", null, false) {
        @Override
        protected Block createBlock() {
            return new BlockDigitalDetector(this);
        }
    };

    public final Mods mod;
    /** Translation key of the block ("tile.&lt;name&gt;.name"). */
    public final String name;
    public final Supplier<TileContReceBase> tileFactory;
    /** Tooltip: "gui.item.&lt;useKey&gt;.use", "gui.item.&lt;activationKey&gt;" and the receiver block to pair with (null: none in particular). */
    public final String useKey;
    public final String activationKey;
    public final String pairWith;
    /** Has no editor: using the wrench on it lists the paired receivers in chat instead. */
    public final boolean listsReceiversOnUse;

    private Block block;

    Integration(Mods mod, String name, Supplier<TileContReceBase> tileFactory, String useKey, String activationKey, String pairWith,
                boolean listsReceiversOnUse) {
        this.mod = mod;
        this.name = name;
        this.tileFactory = tileFactory;
        this.useKey = useKey;
        this.activationKey = activationKey;
        this.pairWith = pairWith;
        this.listsReceiversOnUse = listsReceiversOnUse;
    }

    public ResourceLocation id() {
        return new ResourceLocation(SCIntegrations.MOD_ID, this.name().toLowerCase(Locale.ROOT));
    }

    /** The block, created on first use; only call for {@link #active()} entries. */
    public Block block() {
        if (this.block == null) {
            this.block = this.createBlock().setRegistryName(this.id());
        }
        return this.block;
    }

    protected Block createBlock() {
        return new BlockIntegration(this);
    }

    /** The entries whose mod is installed. */
    public static List<Integration> active() {
        final List<Integration> active = new ArrayList<>();
        for (Integration entry : values()) {
            if (entry.mod.isLoaded()) {
                active.add(entry);
            }
        }
        return active;
    }
}
