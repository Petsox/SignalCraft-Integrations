package SCIntegrations.projred.bundledController;

import SCIntegrations.SCIntegrations;
import SCIntegrations.core.GuiConsts;
import SCIntegrations.core.INeighborAware;
import SCIntegrations.core.Mods;
import SCIntegrations.projred.BundledInput;
import mrtjp.projectred.api.IBundledTile;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.Optional;
import signalcraft.entities.controllers.TileController;
import signalcraft.entities.controllers.signals.ISignalReceiver;
import signalcraft.entities.controllers.signals.lightSignals.ILightSignalsController;
import signalcraft.signalUtils.SignalState;

import java.util.Arrays;

/** Sets all paired signals to the state configured for the wire colour that turned on. */
@Optional.Interface(iface = "mrtjp.projectred.api.IBundledTile", modid = Mods.PROJECT_RED_ID, striprefs = true)
public class TileBundledController extends TileController implements ILightSignalsController, IBundledTile, INeighborAware {

    private static final ResourceLocation TEXTURE = new ResourceLocation(SCIntegrations.MOD_ID + ":textures/models/controllers/controller_signals_bundled.png");

    private final BundledInput input = new BundledInput();
    private int[] signalStates = new int[BundledInput.CHANNELS];

    public TileBundledController() {
        super(TEXTURE);
        this.setGuiId(GuiConsts.BUNDLED_CONTROLLER.guiId);
        this.setName("Controller");
    }

    @Override
    public void onNeighborUpdate() {
        input.poll(this, (channel, powered) -> {
            final SignalState state = powered ? SignalState.fromInteger(signalStates[channel]) : null;
            for (BlockPos pairing : this.getPairings().keySet()) {
                final TileEntity tile = world.getTileEntity(pairing);
                if (!(tile instanceof ISignalReceiver)) {
                    continue;
                }
                final ISignalReceiver receiver = (ISignalReceiver) tile;
                if (state == null) {
                    receiver.setStateToSignalsMostRestrictive();
                } else if (Arrays.asList(receiver.getValidStatesForSignal()).contains(state)) {
                    receiver.setState(state);
                }
            }
        });
    }

    public int[] getSignalStates() {
        return signalStates;
    }

    public void setSignalStates(int[] states) {
        if (states.length == BundledInput.CHANNELS) {
            this.signalStates = states;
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
        tag.setIntArray("signalStates", signalStates);
        input.writeToNBT(tag);
        return tag;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        if (tag.hasKey("signalStates")) {
            signalStates = Arrays.copyOf(tag.getIntArray("signalStates"), BundledInput.CHANNELS);
        }
        input.readFromNBT(tag);
    }
}
