package SCIntegrations.core;

import SCIntegrations.SCIntegrations;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import signalcraft.blocks.SCBlockContainer;
import signalcraft.entities.controllers.TileController;
import signalcraft.entities.controllers.TileReceiver;

/** The controller/receiver box of one {@link Integration}. */
public class BlockIntegration extends SCBlockContainer {
    private final Integration integration;

    public BlockIntegration(Integration integration) {
        super(integration.name);
        this.integration = integration;
        this.setBlockBounds(0.1F, 0.0F, 0.1F, 0.9F, 1F, 0.9F);
        this.setCreativeTab(SCIntegrations.tabIntegrations);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return this.integration.tileFactory.get();
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block neighbor, BlockPos fromPos) {
        if (!world.isRemote) {
            final TileEntity tile = world.getTileEntity(pos);
            if (tile instanceof INeighborAware) {
                ((INeighborAware) tile).onNeighborUpdate();
            }
        }
    }

    @Override
    public void openGui(World world, BlockPos pos, EntityPlayer player) {
        if (this.integration.listsReceiversOnUse) {
            final TileEntity tile = world.getTileEntity(pos);
            if (!world.isRemote && tile instanceof TileController) {
                ((TileController) tile).listReceivers(player);
            }
            return;
        }
        super.openGui(world, pos, player);
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        final TileEntity tile = world.getTileEntity(pos);
        if (tile instanceof TileController) {
            ((TileController) tile).unPairFromAllReceivers();
        } else if (tile instanceof TileReceiver) {
            ((TileReceiver) tile).unPairFromAllControllers();
        }
        super.breakBlock(world, pos, state);
    }
}
