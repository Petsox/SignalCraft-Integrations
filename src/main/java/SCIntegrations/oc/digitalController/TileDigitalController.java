package SCIntegrations.oc.digitalController;

import SCIntegrations.SCIntegrations;
import SCIntegrations.core.Mods;
import SCIntegrations.oc.Digital;
import li.cil.oc.api.driver.DeviceInfo;
import li.cil.oc.api.machine.Arguments;
import li.cil.oc.api.machine.Callback;
import li.cil.oc.api.machine.Context;
import li.cil.oc.api.network.SimpleComponent;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.Optional;
import signalcraft.entities.controllers.TileController;
import signalcraft.entities.controllers.TileReceiver;
import signalcraft.entities.controllers.signals.ISignalReceiver;
import signalcraft.entities.controllers.signals.lightSignals.ILightSignalsController;
import signalcraft.entities.signals.ISignal;
import signalcraft.entities.signals.lightSignals.TileLightSignal;
import signalcraft.signalUtils.Consts;
import signalcraft.signalUtils.SignalState;

import java.util.LinkedHashMap;
import java.util.Map;

@Optional.InterfaceList({
        @Optional.Interface(iface = "li.cil.oc.api.network.SimpleComponent", modid = Mods.OPEN_COMPUTERS_ID, striprefs = true),
        @Optional.Interface(iface = "li.cil.oc.api.driver.DeviceInfo", modid = Mods.OPEN_COMPUTERS_ID, striprefs = true)
})
public class TileDigitalController extends TileController implements ILightSignalsController, SimpleComponent, DeviceInfo {

    private static final ResourceLocation TEXTURE = new ResourceLocation(SCIntegrations.MOD_ID + ":textures/models/controllers/controller_signals_digital.png");

    private static Map<Object, Object> aspectMap;

    public TileDigitalController() {
        super(TEXTURE);
        this.setName("Controller");
    }

    @Override
    @Optional.Method(modid = Mods.OPEN_COMPUTERS_ID)
    public String getComponentName() {
        return "signalcraft_controller";
    }

    @Override
    @Optional.Method(modid = Mods.OPEN_COMPUTERS_ID)
    public Map<String, String> getDeviceInfo() {
        return Digital.deviceInfo("Signal controller");
    }

    // Computer stuff //

    /** The signal standing on the receiver called {@code name}: the topmost one within 10 blocks above it. */
    private TileEntity findSignal(String name, Class<?> type) {
        final TileReceiver receiver = this.getReceiverByName(name);
        TileEntity found = null;
        if (receiver != null) {
            for (int i = 1; i <= 10; ++i) {
                final TileEntity tileE = world.getTileEntity(receiver.getPos().up(i));
                if (type.isInstance(tileE)) {
                    found = tileE;
                }
            }
        }
        return found;
    }

    private static Map<Object, Object> states() {
        if (aspectMap == null) {
            final Map<Object, Object> newMap = new LinkedHashMap<>();
            for (SignalState state : SignalState.VALUES) {
                newMap.put(state.toString(), state);
            }
            aspectMap = newMap;
        }
        return aspectMap;
    }

    private static SignalState checkState(String state) {
        if (!SignalState.contains(state)) {
            throw new IllegalArgumentException("invalid state: " + state);
        }
        return SignalState.fromString(state);
    }

    @Callback(doc = "function(name:string, state:string):boolean; Tries to set the state for any paired signal with the specified name. Returns true on success.", direct = true, limit = 32)
    @Optional.Method(modid = Mods.OPEN_COMPUTERS_ID)
    public Object[] setState(Context context, Arguments args) {
        final SignalState state = checkState(args.checkString(1));
        final TileReceiver receiver = this.getReceiverByName(args.checkString(0));
        if (receiver instanceof ISignalReceiver) {
            ((ISignalReceiver) receiver).setState(state);
            return new Object[]{true};
        }
        return new Object[]{false};
    }

    @Callback(doc = "function(name:string):string; Gets the state for the signal with the specified name. Returns the state on success.", direct = true, limit = 32)
    @Optional.Method(modid = Mods.OPEN_COMPUTERS_ID)
    public Object[] getState(Context context, Arguments args) {
        final TileEntity signal = findSignal(args.checkString(0), ISignal.class);
        return new Object[]{signal != null ? ((ISignal) signal).getState().StateToString() : ""};
    }

    @Callback(doc = "function(state:string):boolean; Sets the state for every paired signal to the specified state. Returns true on success.", direct = true, limit = 32)
    @Optional.Method(modid = Mods.OPEN_COMPUTERS_ID)
    public Object[] setEveryState(Context context, Arguments args) {
        final SignalState state = checkState(args.checkString(0));
        for (TileReceiver receiver : this.getReceivers()) {
            if (receiver instanceof ISignalReceiver) {
                ((ISignalReceiver) receiver).setState(state);
            }
        }
        return new Object[]{true};
    }

    @Callback(doc = "function():boolean; Sets every paired signal to its own most restrictive valid state. Unlike setEveryState, this works even for signals that don't have a \"Stuj\" state. Returns true if at least one receiver was affected.", direct = true, limit = 32)
    @Optional.Method(modid = Mods.OPEN_COMPUTERS_ID)
    public Object[] setMostRestrictiveOnAll(Context context, Arguments args) {
        boolean any = false;
        for (TileReceiver receiver : this.getReceivers()) {
            if (receiver instanceof ISignalReceiver) {
                ((ISignalReceiver) receiver).setStateToSignalsMostRestrictive();
                any = true;
            }
        }
        return new Object[]{any};
    }

    @Callback(doc = "function(name:string):boolean, string; Returns whether the signal with the specified name has a speed sign, and its text (\"30\", \"50\", \"30S\") if so.", direct = true, limit = 32)
    @Optional.Method(modid = Mods.OPEN_COMPUTERS_ID)
    public Object[] getSpeedSignText(Context context, Arguments args) {
        final TileReceiver receiver = this.getReceiverByName(args.checkString(0));
        if (receiver != null) {
            for (int i = 1; i <= 10; ++i) {
                final TileEntity tileE = world.getTileEntity(receiver.getPos().up(i));
                if (tileE instanceof TileLightSignal) {
                    final Consts.SpeedSignText speedSignText = ((TileLightSignal) tileE).getSpeedSignText();
                    return new Object[]{speedSignText != Consts.SpeedSignText.NO_SIGN, speedSignText.toString()};
                }
            }
        }
        return new Object[]{false};
    }

    @Callback(doc = "function(name:string):boolean; Returns a list of every valid state of specified signal (by the name of the receiver below the signal)", direct = true, limit = 64)
    @Optional.Method(modid = Mods.OPEN_COMPUTERS_ID)
    public Object[] getValidStatesForSignal(Context context, Arguments args) {
        final TileReceiver receiver = this.getReceiverByName(args.checkString(0));
        if (receiver instanceof ISignalReceiver) {
            return new Object[]{((ISignalReceiver) receiver).getValidStatesForSignal()};
        }
        return new Object[]{states()};
    }

    @Callback(doc = "function():table; Returns a list containing the name of every paired receiver.", direct = true, limit = 128)
    @Optional.Method(modid = Mods.OPEN_COMPUTERS_ID)
    public Object[] getSignalNames(Context c, Arguments a) {
        return Digital.receiverNames(this);
    }

    @Callback(doc = "This is a list of every available Signal States in CZSAR", getter = true, direct = true)
    @Optional.Method(modid = Mods.OPEN_COMPUTERS_ID)
    public Object[] states(Context c, Arguments a) {
        return new Object[]{states()};
    }

    @Callback(doc = "function():String; Returns RailCraft label name of the controller", direct = true, limit = 32)
    @Optional.Method(modid = Mods.OPEN_COMPUTERS_ID)
    public Object[] getControllerName(Context c, Arguments a) {
        return Digital.controllerName(this);
    }
}
