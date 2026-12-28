package SCIntegrations.core;

import net.minecraft.client.resources.I18n;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import signalcraft.ItemBlocks.SCItemBlock;

import java.util.List;

public class ItemBlockIntegration extends SCItemBlock {
    private final Integration integration;

    public ItemBlockIntegration(Integration integration) {
        super(integration.block());
        this.integration = integration;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack itemStack, World world, List<String> list, ITooltipFlag flag) {
        final String use = "gui.item." + this.integration.useKey + ".use";
        list.add(TextFormatting.BOLD + I18n.format(use));
        for (int line = 2; I18n.hasKey(use + line); line++) {
            list.add(I18n.format(use + line));
        }
        list.add(I18n.format("gui.item." + this.integration.activationKey));
        if (this.integration.pairWith != null) {
            list.add(TextFormatting.RED + I18n.format("gui.item.pairWith") + " "
                    + I18n.format("tile." + this.integration.pairWith + ".name") + " " + I18n.format("gui.item.anyKind"));
        }
    }
}
