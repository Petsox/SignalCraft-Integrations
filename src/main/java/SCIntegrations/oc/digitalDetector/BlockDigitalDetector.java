package SCIntegrations.oc.digitalDetector;

import SCIntegrations.core.BlockIntegration;
import SCIntegrations.core.Integration;
import com.google.gson.JsonObject;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import signalcraft.emzz.net.MessageEmzzGui;
import signalcraft.emzz.tile.CircuitView;

/**
 * Track circuits for a computer. The wrench opens the window of the RZZ desk: the station file is pasted there, the track
 * circuits are found in the world and shown. The track circuit tool edits them like those of the desk.
 */
public class BlockDigitalDetector extends BlockIntegration {
    public BlockDigitalDetector(Integration integration) {
        super(integration);
    }

    @Override
    public void openGui(World world, BlockPos pos, EntityPlayer player) {
        final TileEntity tile = world.getTileEntity(pos);
        if (!world.isRemote && tile instanceof TileDigitalDetector && player instanceof EntityPlayerMP) {
            final TileDigitalDetector detector = (TileDigitalDetector) tile;
            final JsonObject status = detector.status();
            status.addProperty("shown", CircuitView.isShown((EntityPlayerMP) player, detector));
            MessageEmzzGui.send((EntityPlayerMP) player, tile, MessageEmzzGui.RZZ, status);
        }
    }
}
