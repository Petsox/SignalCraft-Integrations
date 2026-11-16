package SCIntegrations.projred.bundledReceiver;

import SCIntegrations.SCIntegrations;
import SCIntegrations.core.GuiConsts;
import SCIntegrations.core.INeighborAware;
import SCIntegrations.core.Mods;
import SCIntegrations.core.NameLists;
import SCIntegrations.projred.BundledInput;
import SCIntegrations.projred.INamedChannels;
import mrtjp.projectred.api.IBundledTile;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.Optional;
import signalcraft.entities.controllers.TileController;
import signalcraft.entities.controllers.TileReceiver;
import signalcraft.entities.controllers.signals.ISignalReceiver;
import signalcraft.signalUtils.SignalState;

/** Outputs, on each wire colour, whether the state it was last set to is one of the states listed for that colour. */
@Optional.Interface(iface = "mrtjp.projectred.api.IBundledTile", modid = Mods.PROJECT_RED_ID, striprefs = true)
public class TileBundledReceiver extends TileReceiver implements ISignalReceiver, IBundledTile, INeighborAware, INamedChannels {

    private static final ResourceLocation TEXTURE = new ResourceLocation(SCIntegrations.MOD_ID + ":textures/models/controllers/receiver_signals_bundled.png");

    private byte[] outputSignal = new byte[BundledInput.CHANNELS];
    private String[] signalStatesText = new String[BundledInput.CHANNELS];
    private SignalState currentState = SignalState.STUJ;

    public TileBundledReceiver() {
        super(TEXTURE);
        this.setGuiId(GuiConsts.BUNDLED_RECEIVER.guiId);
        this.setName("Receiver");
    }

    @Override
    public void onNeighborUpdate() {
        // re-broadcast the current output so a newly (dis)connected bundled cable re-reads it
        notifyNeighbors();
    }

    @Override
    public String[] getChannelNames() {
        return signalStatesText;
    }

    @Override
    public void setChannelNames(String[] states) {
        if (states.length == BundledInput.CHANNELS) {
            this.signalStatesText = states;
        }
    }

    private boolean channelMatchesCurrentState(int channel) {
        for (String state : NameLists.parse(signalStatesText[channel])) {
            if (SignalState.contains(state) && SignalState.fromString(state) == currentState) {
                return true;
            }
        }
        return false;
    }

    private void notifyNeighbors() {
        if (world != null && !world.isRemote) {
            world.notifyNeighborsOfStateChange(pos, getBlockType(), false);
            markDirty();
        }
    }

    @Override
    public void setState(SignalState state) {
        this.currentState = state;
        final byte[] output = new byte[BundledInput.CHANNELS];
        for (int i = 0; i < output.length; i++) {
            if (channelMatchesCurrentState(i)) {
                output[i] = (byte) 255;
            }
        }
        this.outputSignal = output;
        notifyNeighbors();
    }

    @Override
    public SignalState getStateOnSignal() {
        return currentState;
    }

    @Override
    public void setStateToSignalsMostRestrictive() {
        setState(SignalState.STUJ);
    }

    @Override
    public SignalState[] getValidStatesForSignal() {
        return SignalState.values();
    }

    @Override
    @Optional.Method(modid = Mods.PROJECT_RED_ID)
    public boolean canConnectBundled(int side) {
        return true;
    }

    @Override
    @Optional.Method(modid = Mods.PROJECT_RED_ID)
    public byte[] getBundledSignal(int side) {
        return outputSignal.clone();
    }

    @Override
    public boolean isControllerValid(TileController controller) {
        return true;
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        NameLists.write(tag, "signalStatesText", signalStatesText);
        tag.setByteArray("outputSignal", outputSignal);
        tag.setInteger("currentState", currentState.ordinal());
        return tag;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        NameLists.read(tag, "signalStatesText", signalStatesText);
        final byte[] stored = tag.getByteArray("outputSignal");
        if (stored.length == BundledInput.CHANNELS) {
            outputSignal = stored;
        }
        if (tag.hasKey("currentState")) {
            currentState = SignalState.fromInteger(tag.getInteger("currentState"));
        }
    }
}
