package SCIntegrations.projred.bundledCrossController;

import SCIntegrations.SCIntegrations;
import SCIntegrations.core.GuiConsts;
import SCIntegrations.core.INeighborAware;
import SCIntegrations.core.Mods;
import SCIntegrations.core.NameLists;
import SCIntegrations.core.NamedCrossings;
import SCIntegrations.projred.BundledInput;
import SCIntegrations.projred.INamedChannels;
import mrtjp.projectred.api.IBundledTile;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.Optional;
import signalcraft.entities.controllers.crossings.TileCrossingController;

/** Lowers the crossings of the receivers named for a wire colour while that colour is on. */
@Optional.Interface(iface = "mrtjp.projectred.api.IBundledTile", modid = Mods.PROJECT_RED_ID, striprefs = true)
public class TileBundledCrossingController extends TileCrossingController implements IBundledTile, INeighborAware, INamedChannels {

    private static final ResourceLocation TEXTURE = new ResourceLocation(SCIntegrations.MOD_ID + ":textures/models/controllers/controller_crossing_bundled.png");

    private final BundledInput input = new BundledInput();
    private final NamedCrossings crossings = new NamedCrossings(this);
    private String[] receiverNames = new String[BundledInput.CHANNELS];

    public TileBundledCrossingController() {
        super(TEXTURE);
        this.setGuiId(GuiConsts.BUNDLED_CROSSING_CONTROLLER.guiId);
        this.setName("Controller");
    }

    @Override
    public void onNeighborUpdate() {
        input.poll(this, (channel, powered) -> {
            for (String name : NameLists.parse(receiverNames[channel])) {
                crossings.activate(name, powered);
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
        crossings.writeToNBT(tag);
        return tag;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        NameLists.read(tag, "receiverNames", receiverNames);
        input.readFromNBT(tag);
        crossings.readFromNBT(tag);
    }
}
