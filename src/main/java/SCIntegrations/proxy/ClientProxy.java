package SCIntegrations.proxy;

import SCIntegrations.core.GuiConsts;
import SCIntegrations.core.Integration;
import SCIntegrations.core.Mods;
import SCIntegrations.projred.GuiBundledNames;
import SCIntegrations.projred.bundledAdvController.GuiBundledAdvancedController;
import SCIntegrations.projred.bundledAdvController.TileBundledAdvancedController;
import SCIntegrations.projred.bundledController.GuiBundledController;
import SCIntegrations.projred.bundledController.TileBundledController;
import SCIntegrations.projred.bundledCrossController.TileBundledCrossingController;
import SCIntegrations.projred.bundledReceiver.TileBundledReceiver;
import SCIntegrations.projred.bundledUnivController.TileBundledUniversalController;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.item.Item;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import signalcraft.compat.item.LegacyItemRenderer;
import signalcraft.entities.controllers.TileContReceBase;
import signalcraft.gui.SCGuis;
import signalcraft.renderers.entities.controllers.TileControllerRenderer;
import signalcraft.renderers.items.controllers.ControllerItemRenderer;

public class ClientProxy extends CommonProxy {

    @SubscribeEvent
    public void registerModels(final ModelRegistryEvent event) {
        for (Integration entry : Integration.active()) {
            signalcraft.proxy.ClientProxy.registerTesrModels(entry.block());
        }
    }

    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public void init(final FMLInitializationEvent event) {
        super.init(event);

        for (Integration entry : Integration.active()) {
            final TileContReceBase tile = entry.tileFactory.get();
            ClientRegistry.bindTileEntitySpecialRenderer((Class) tile.getClass(), (TileEntitySpecialRenderer) new TileControllerRenderer(tile));
            LegacyItemRenderer.INSTANCE.register(Item.getItemFromBlock(entry.block()), new ControllerItemRenderer(tile));
        }

        if (Mods.PROJECT_RED.isLoaded()) {
            SCGuis.register("BUNDLED_CONTROLLER_GUI", GuiConsts.BUNDLED_CONTROLLER.guiId,
                    TileBundledController::new, tile -> new GuiBundledController((TileBundledController) tile));
            SCGuis.register("BUNDLED_ADVANCED_CONTROLLER_GUI", GuiConsts.BUNDLED_ADVANCED_CONTROLLER.guiId,
                    TileBundledAdvancedController::new, tile -> new GuiBundledAdvancedController((TileBundledAdvancedController) tile));
            SCGuis.register("BUNDLED_RECEIVER_GUI", GuiConsts.BUNDLED_RECEIVER.guiId,
                    TileBundledReceiver::new, tile -> new GuiBundledNames<>((TileBundledReceiver) tile,
                            "gui.lightSignalBundledRece.use", "message.controllerUpdatedWithStates"));
            SCGuis.register("BUNDLED_UNIVERSAL_CONTROLLER_GUI", GuiConsts.BUNDLED_UNIVERSAL_CONTROLLER.guiId,
                    TileBundledUniversalController::new, tile -> new GuiBundledNames<>((TileBundledUniversalController) tile,
                            "gui.lightSignalUniversalBundledCont.use", "message.controllerUpdatedWithNames"));
            SCGuis.register("BUNDLED_CROSSING_CONTROLLER_GUI", GuiConsts.BUNDLED_CROSSING_CONTROLLER.guiId,
                    TileBundledCrossingController::new, tile -> new GuiBundledNames<>((TileBundledCrossingController) tile,
                            "gui.lightSignalCrossingBundledCont.use", "message.controllerUpdatedWithNames"));
        }
    }
}
