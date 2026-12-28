package SCIntegrations;

import SCIntegrations.proxy.CommonProxy;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.SidedProxy;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import signalcraft.SignalCraft;

@Mod(modid = SCIntegrations.MOD_ID, name = SCIntegrations.name, acceptedMinecraftVersions = "[1.12.2]",
        dependencies = "required-after:signalcraft@[1.12.2-1.5,);after:projectred-core;after:opencomputers")
public class SCIntegrations {
    public static final String name = "SignalCraft-Integrations";
    public static final String MOD_ID = "scintegrations";

    @Mod.Instance(MOD_ID)
    public static SCIntegrations instance;

    @SidedProxy(clientSide = "SCIntegrations.proxy.ClientProxy", serverSide = "SCIntegrations.proxy.CommonProxy")
    public static CommonProxy proxy;

    /** Only shows up in the creative inventory when an integrated mod puts something into it. */
    public static final CreativeTabs tabIntegrations = new CreativeTabs(SignalCraft.MOD_ID + "_integrations") {
        @Override
        public ItemStack createIcon() {
            return new ItemStack(Blocks.WEB);
        }
    };

    @Mod.EventHandler
    public void preInit(final FMLPreInitializationEvent event) {
        proxy.preInit(event);
    }

    @Mod.EventHandler
    public void init(final FMLInitializationEvent event) {
        proxy.init(event);
    }
}
