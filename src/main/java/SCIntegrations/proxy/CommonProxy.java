package SCIntegrations.proxy;

import SCIntegrations.core.Integration;
import SCIntegrations.core.ItemBlockIntegration;
import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.GameRegistry;

public class CommonProxy {

    public void preInit(final FMLPreInitializationEvent event) {
        MinecraftForge.EVENT_BUS.register(this);
    }

    public void init(final FMLInitializationEvent event) {
    }

    @SubscribeEvent
    public void registerBlocks(final RegistryEvent.Register<Block> event) {
        for (Integration entry : Integration.active()) {
            event.getRegistry().register(entry.block());
            GameRegistry.registerTileEntity(entry.tileFactory.get().getClass(), entry.id());
        }
    }

    @SubscribeEvent
    public void registerItems(final RegistryEvent.Register<Item> event) {
        for (Integration entry : Integration.active()) {
            event.getRegistry().register(new ItemBlockIntegration(entry).setRegistryName(entry.id()));
        }
    }
}
