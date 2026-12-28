package SCIntegrations.oc.digitalDetector;

import SCIntegrations.SCIntegrations;
import com.google.gson.JsonObject;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import signalcraft.blocks.controllers.BlockController;
import signalcraft.emzz.net.MessageEmzzGui;
import signalcraft.emzz.tile.CircuitView;

/**
 * Track circuits for a computer. The wrench opens the window of the RZZ desk: the station file is pasted there, the track
 * circuits are found in the world and shown. The track circuit tool edits them like those of the desk.
 */
public class BlockDigitalDetector extends BlockController {
    public BlockDigitalDetector(String name) {
        super(name);
        this.setCreativeTab(SCIntegrations.tabIntegrations);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int i) {
        return new TileDigitalDetector();
    }

    @Override
    public boolean openGui(World world, int x, int y, int z, EntityPlayer player) {
        TileEntity tile = world.getTileEntity(x, y, z);
        if (!world.isRemote && tile instanceof TileDigitalDetector && player instanceof EntityPlayerMP) {
            TileDigitalDetector detector = (TileDigitalDetector) tile;
            JsonObject status = detector.status();
            status.addProperty("shown", CircuitView.isShown((EntityPlayerMP) player, detector));
            MessageEmzzGui.send((EntityPlayerMP) player, tile, MessageEmzzGui.RZZ, status);
        }
        return true;
    }
}
