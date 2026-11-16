package SCIntegrations.projred.bundledUnivController;

import SCIntegrations.SCIntegrations;
import SCIntegrations.core.GuiConsts;
import SCIntegrations.core.INeighborAware;
import SCIntegrations.core.Mods;
import SCIntegrations.core.NameLists;
import SCIntegrations.projred.BundledInput;
import SCIntegrations.projred.INamedChannels;
import mrtjp.projectred.api.IBundledTile;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.Optional;
import signalcraft.entities.controllers.TileController;
import signalcraft.entities.controllers.universal.IUniversalController;
import signalcraft.entities.controllers.universal.TileReceiverUniversal;

import java.util.Set;

/** Activates the universal receivers named for a wire colour while that colour is on. */
@Optional.Interface(iface = "mrtjp.projectred.api.IBundledTile", modid = Mods.PROJECT_RED_ID, striprefs = true)
public class TileBundledUniversalController extends TileController implements IUniversalController, IBundledTile, INeighborAware, INamedChannels {

    private static final ResourceLocation TEXTURE = new ResourceLocation(SCIntegrations.MOD_ID + ":textures/models/controllers/controller_universal_bundled.png");

    private final BundledInput input = new BundledInput();
    private String[] receiverNames = new String[BundledInput.CHANNELS];

    public TileBundledUniversalController() {
        super(TEXTURE);
        this.setGuiId(GuiConsts.BUNDLED_UNIVERSAL_CONTROLLER.guiId);
        this.setName("Controller");
    }

    @Override
    public void onNeighborUpdate() {
        input.poll(this, (channel, powered) -> {
            final Set<String> names = NameLists.parse(receiverNames[channel]);
            if (names.isEmpty()) {
                return;
            }
            for (BlockPos pairing : this.getPairings().keySet()) {
                final TileEntity tile = world.getTileEntity(pairing);
                if (tile instanceof TileReceiverUniversal && names.contains(((TileReceiverUniversal) tile).getName())) {
                    ((TileReceiverUniversal) tile).activate(powered);
                }
            }
        });
    }

    @Override
    public String[] getChannelNames() {
        return receiverNames;
    }

    @Override
    public void setChannelNames(String[] names) {
        if (names.length == BundledInput.CHANNELS) {
            this.receiverNames = names;
        }
    }

    @Override
    @Optional.Method(modid = Mods.PROJECT_RED_ID)
    public boolean canConnectBundled(int side) {
        return true;
    }

    @Override
    @Optional.Method(modid = Mods.PROJECT_RED_ID)
    public byte[] getBundledSignal(int side) {
        // controller does not emit bundled signal (input-only)
        return new byte[BundledInput.CHANNELS];
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        NameLists.write(tag, "receiverNames", receiverNames);
        input.writeToNBT(tag);
        return tag;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        NameLists.read(tag, "receiverNames", receiverNames);
        input.readFromNBT(tag);
    }
}
