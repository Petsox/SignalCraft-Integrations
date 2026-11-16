package SCIntegrations.projred.bundledAdvController;

import SCIntegrations.SCIntegrations;
import SCIntegrations.core.GuiConsts;
import SCIntegrations.core.INeighborAware;
import SCIntegrations.core.Mods;
import SCIntegrations.core.NameLists;
import SCIntegrations.projred.BundledInput;
import mrtjp.projectred.api.IBundledTile;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.Optional;
import signalcraft.entities.controllers.TileController;
import signalcraft.entities.controllers.TileReceiver;
import signalcraft.entities.controllers.signals.ISignalReceiver;
import signalcraft.entities.controllers.signals.lightSignals.ILightSignalsController;
import signalcraft.signalUtils.SignalState;

import java.util.Arrays;
import java.util.Set;

/** Like the bundled controller, but each wire colour only drives the receivers named for it. */
@Optional.Interface(iface = "mrtjp.projectred.api.IBundledTile", modid = Mods.PROJECT_RED_ID, striprefs = true)
public class TileBundledAdvancedController extends TileController implements ILightSignalsController, IBundledTile, INeighborAware {

    private static final ResourceLocation TEXTURE = new ResourceLocation(SCIntegrations.MOD_ID + ":textures/models/controllers/controller_signals_advanced_bundled.png");

    private final BundledInput input = new BundledInput();
    private int[] signalStates = new int[BundledInput.CHANNELS];
    private String[] receiverNames = new String[BundledInput.CHANNELS];

    public TileBundledAdvancedController() {
        super(TEXTURE);
        this.setGuiId(GuiConsts.BUNDLED_ADVANCED_CONTROLLER.guiId);
        this.setName("Controller");
    }

    @Override
    public void onNeighborUpdate() {
        input.poll(this, (channel, powered) -> {
            final Set<String> names = NameLists.parse(receiverNames[channel]);
            if (names.isEmpty()) {
                return;
            }
            final SignalState state = powered ? SignalState.fromInteger(signalStates[channel]) : null;
            for (BlockPos pairing : this.getPairings().keySet()) {
                final TileEntity tile = world.getTileEntity(pairing);
                if (!(tile instanceof TileReceiver) || !(tile instanceof ISignalReceiver) || !names.contains(((TileReceiver) tile).getName())) {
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

    public String[] getReceiverNames() {
        return receiverNames;
    }

    public void setSignalStates(int[] states) {
        if (states.length == BundledInput.CHANNELS) {
            this.signalStates = states;
        }
    }

    public void setReceiverNames(String[] names) {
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
        tag.setIntArray("signalStates", signalStates);
        NameLists.write(tag, "receiverNames", receiverNames);
        input.writeToNBT(tag);
        return tag;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        if (tag.hasKey("signalStates")) {
            signalStates = Arrays.copyOf(tag.getIntArray("signalStates"), BundledInput.CHANNELS);
        }
        NameLists.read(tag, "receiverNames", receiverNames);
        input.readFromNBT(tag);
    }
}
