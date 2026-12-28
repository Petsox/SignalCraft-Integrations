package SCIntegrations.oc.digitalDetector;

import SCIntegrations.SCIntegrations;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.Block;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import signalcraft.ItemBlocks.SCItemBlock;

import java.util.List;

public class ItemBlockDigitalDetector extends SCItemBlock {
    public ItemBlockDigitalDetector(Block block) {
        super(block);
        setHasSubtypes(false);
        setCreativeTab(SCIntegrations.tabIntegrations);
    }

    @SideOnly(Side.CLIENT)
    @SuppressWarnings({"rawtypes", "unchecked"})
    public void addInformation(ItemStack itemStack, EntityPlayer player, List list, boolean par4) {
        list.add(EnumChatFormatting.BOLD + I18n.format("gui.item.digitalDetector.use"));
        list.add(I18n.format("gui.item.digitalDetector.use2"));
        list.add(I18n.format("gui.item.digitalDetector.use3"));
        list.add(I18n.format("gui.item.computerActivated"));
    }
}
