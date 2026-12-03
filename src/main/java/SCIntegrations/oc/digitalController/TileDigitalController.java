package SCIntegrations.oc.digitalController;

import SCIntegrations.SCIntegrations;
import cpw.mods.fml.common.Optional;
import li.cil.oc.api.driver.DeviceInfo;
import li.cil.oc.api.machine.Arguments;
import li.cil.oc.api.machine.Callback;
import li.cil.oc.api.machine.Context;
import li.cil.oc.api.network.SimpleComponent;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import signalcraft.entities.controllers.TileController;
import signalcraft.entities.controllers.TileReceiver;
import signalcraft.entities.controllers.signals.ISignalReceiver;
import signalcraft.entities.controllers.signals.lightSignals.ILightSignalsController;
import signalcraft.entities.signals.ISignal;
import signalcraft.entities.signals.lightSignals.TileLightSignal;
import signalcraft.signalUtils.Consts;
import signalcraft.signalUtils.SignalState;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Optional.InterfaceList({
        @Optional.Interface(iface = "li.cil.oc.api.network.SimpleComponent", modid = "OpenComputers", striprefs = true),
        @Optional.Interface(iface = "li.cil.oc.api.driver.DeviceInfo", modid = "OpenComputers", striprefs = true)
})
public class TileDigitalController extends TileController implements ILightSignalsController, SimpleComponent, DeviceInfo {

    private static final ResourceLocation TEXTURE = new ResourceLocation(SCIntegrations.MOD_ID + ":textures/models/controllers/controller_signals_digital.png");

    public TileDigitalController() {
        super(TEXTURE);
        this.setName("Controller");
    }

    // OpenComputers network hookup //
    // SimpleComponent is implemented alone on purpose: OC's ASM ClassTransformer auto-injects
    // Environment (node(), onConnect/onDisconnect/onMessage, network join/leave, NBT save/load)
    // into any class implementing SimpleComponent. Implementing Environment by hand here collides
    // with that injector and silently breaks the component (see "Component logic could not be
    // injected" in the log).

    @Override
    @Optional.Method(modid = "OpenComputers")
    public String getComponentName() {
        return "signalcraft_controller";
    }

    @Override
    @Optional.Method(modid = "OpenComputers")
    public Map<String, String> getDeviceInfo() {
        Map<String, String> info = new HashMap<>();
        info.put(DeviceAttribute.Class, DeviceClass.Communication);
        info.put(DeviceAttribute.Description, "Signal controller");
        info.put(DeviceAttribute.Vendor, "SignalCraft-Integrations");
        info.put(DeviceAttribute.Product, "Digitized Signal Sender X3");
        return info;
    }

    // Computer stuff //
    //
    // Several receivers may share one signal name: the receiver under the signal itself and receivers that only
    // mirror it somewhere else, e.g. a Bundled Receiver driving a bundled cable. TileController.getReceiverByName
    // returns just one of them (whichever the pairing map yields first), so a mirror could hide the real signal:
    // its full set of states was offered instead of the signal's own and getState found no signal above it. Every
    // call below therefore works with all receivers of the name: states and validity come from the receivers that
    // have a signal above them, setState goes to all of them.

    /** The signal standing above the receiver (up to 10 blocks), or null for a receiver without one (a mirror). */
    private ISignal signalAbove(TileReceiver receiver) {
        for (int i = 1; i <= 10; ++i) {
            final TileEntity tileE = worldObj.getTileEntity(receiver.xCoord, receiver.yCoord + i, receiver.zCoord);
            if (tileE instanceof ISignal) {
                return (ISignal) tileE;
            }
        }
        return null;
    }

    /** Every paired receiver with the name. */
    private List<TileReceiver> receiversByName(String name) {
        List<TileReceiver> list = new ArrayList<>();
        for (TileReceiver receiver : this.getReceivers()) {
            if (receiver != null && name != null && name.equals(receiver.getName())) {
                list.add(receiver);
            }
        }
        return list;
    }

    /** The receivers of the name with a signal above them: the signal itself decides what can be shown. */
    private List<ISignalReceiver> signalReceivers(List<TileReceiver> receivers) {
        List<ISignalReceiver> list = new ArrayList<>();
        for (TileReceiver receiver : receivers) {
            if (receiver instanceof ISignalReceiver && signalAbove(receiver) != null) {
                list.add((ISignalReceiver) receiver);
            }
        }
        return list;
    }

    /**
     * States the signal can show: the states every receiver with a signal above it accepts (in the order of the
     * first one), or, when no receiver of the name has a signal, the states of the first mirror. Null = no receiver.
     */
    private List<SignalState> validStates(List<TileReceiver> receivers) {
        List<ISignalReceiver> signals = signalReceivers(receivers);
        if (signals.isEmpty()) {
            for (TileReceiver receiver : receivers) {
                if (receiver instanceof ISignalReceiver) {
                    return new ArrayList<>(Arrays.asList(((ISignalReceiver) receiver).getValidStatesForSignal()));
                }
            }
            return null;
        }
        List<SignalState> valid = new ArrayList<>(Arrays.asList(signals.get(0).getValidStatesForSignal()));
        for (int i = 1; i < signals.size(); i++) {
            valid.retainAll(Arrays.asList(signals.get(i).getValidStatesForSignal()));
        }
        return valid;
    }

    /** Mirrors of the name follow its signal: they get the state the signal actually shows. */
    private void syncMirrors(List<TileReceiver> receivers) {
        ISignal shown = null;
        for (TileReceiver receiver : receivers) {
            if (receiver instanceof ISignalReceiver && (shown = signalAbove(receiver)) != null) break;
        }
        if (shown == null) return;
        for (TileReceiver receiver : receivers) {
            if (receiver instanceof ISignalReceiver && signalAbove(receiver) == null) {
                ((ISignalReceiver) receiver).setState(shown.getState());
            }
        }
    }

    private Object[] getState(String name) {
        List<TileReceiver> receivers = receiversByName(name);
        for (TileReceiver receiver : receivers) {
            ISignal signal = signalAbove(receiver);
            if (signal != null) {
                return new Object[]{signal.getState().StateToString()};
            }
        }
        // only mirrors (e.g. a Bundled Receiver alone): the state it was given
        for (TileReceiver receiver : receivers) {
            if (receiver instanceof ISignalReceiver) {
                return new Object[]{((ISignalReceiver) receiver).getStateOnSignal().StateToString()};
            }
        }
        return new Object[]{""};
    }

    private Object[] setState(String name, String state) {
        if (SignalState.contains(state)) {
            SignalState wanted = SignalState.fromString(state);
            List<TileReceiver> receivers = receiversByName(name);
            List<SignalState> valid = validStates(receivers);
            // a state the signal cannot show is not sent to its mirrors either, so they never disagree with it
            if (valid == null || !valid.contains(wanted)) {
                return new Object[]{false};
            }
            for (TileReceiver receiver : receivers) {
                if (receiver instanceof ISignalReceiver) {
                    ((ISignalReceiver) receiver).setState(wanted);
                }
            }
            return new Object[]{true};
        }
        throw new IllegalArgumentException("invalid state: " + state);
    }

    private Object[] setEveryState(String state) {
        if (SignalState.contains(state)) {
            Set<String> names = new LinkedHashSet<>();
            for (TileReceiver receiver : this.getReceivers()) {
                if (receiver instanceof ISignalReceiver) {
                    ((ISignalReceiver) receiver).setState(SignalState.fromString(state));
                    names.add(receiver.getName());
                }
            }
            // a signal that cannot show the state kept its own: its mirrors follow it
            for (String name : names) syncMirrors(receiversByName(name));
            return new Object[]{true};
        }
        throw new IllegalArgumentException("invalid state" + state);
    }

    private Object[] setMostRestrictiveOnAll() {
        boolean any = false;
        Set<String> names = new LinkedHashSet<>();
        for (TileReceiver receiver : this.getReceivers()) {
            if (receiver instanceof ISignalReceiver) {
                ((ISignalReceiver) receiver).setStateToSignalsMostRestrictive();
                names.add(receiver.getName());
                any = true;
            }
        }
        // the most restrictive state of a mirror (Stuj) need not be the signal's (e.g. StujPosunZak)
        for (String name : names) syncMirrors(receiversByName(name));
        return new Object[]{any};
    }

    private Object[] getSpeedSignText(String name) {
        for (TileReceiver receiver : receiversByName(name)) {
            ISignal signal = signalAbove(receiver);
            if (signal instanceof TileLightSignal) {
                Consts.SpeedSignText speedSignText = ((TileLightSignal) signal).getSpeedSignText();
                return new Object[]{speedSignText != Consts.SpeedSignText.NO_SIGN, speedSignText.toString()};
            }
        }
        return new Object[]{false};
    }

    private Object[] getValidStatesForSignal(String name) {
        List<SignalState> valid = validStates(receiversByName(name));
        if (valid == null) {
            return new Object[]{aspectMap};
        }
        // the names setState and getState use ("OdNavDovJizdu"); a SignalState itself would reach Lua through its
        // generic toString() ("Odnavdovjizdu", "Pn")
        String[] names = new String[valid.size()];
        for (int i = 0; i < names.length; i++) {
            names[i] = valid.get(i).StateToString();
        }
        return new Object[]{names};
    }

    private Object[] getControllerName() {
        String name = this.getName();
        if (name != null) {
            return new Object[]{name};
        }
        throw new IllegalArgumentException("no valid controller found");
    }

    private Object[] getSignalNames() {
        // a signal with mirrors (receivers of the same name) is listed once
        Set<String> names = new LinkedHashSet<>();
        for (TileReceiver receiver : this.getReceivers()) {
            if (receiver != null && receiver.getName() != null) {
                names.add(receiver.getName());
            }
        }
        return new Object[]{new ArrayList<>(names)};
    }

    private static LinkedHashMap<Object, Object> aspectMap;

    private static Object[] states() {
        if (aspectMap == null) {
            LinkedHashMap<Object, Object> newMap = new LinkedHashMap<Object, Object>();
            for (int i = 0; i <= SignalState.VALUES.length - 1; i++) {
                SignalState state = SignalState.VALUES[i];

                String name = state.toString();
                newMap.put(name, state);
            }
            aspectMap = newMap;
        }
        return new Object[]{aspectMap};
    }

    @Callback(doc = "function(name:string, state:string):boolean; Tries to set the state for any paired signal with the specified name. Returns true on success.", direct = true, limit = 32)
    @Optional.Method(modid = "OpenComputers")
    public Object[] setState(Context context, Arguments args) {
        return setState(args.checkString(0), args.checkString(1));
    }

    @Callback(doc = "function(name:string):string; Gets the state for the signal with the specified name. Returns the state on success.", direct = true, limit = 32)
    @Optional.Method(modid = "OpenComputers")
    public Object[] getState(Context context, Arguments args) {
        return getState(args.checkString(0));
    }

    @Callback(doc = "function(state:string):boolean; Sets the state for every paired signal to the specified state. Returns true on success.", direct = true, limit = 32)
    @Optional.Method(modid = "OpenComputers")
    public Object[] setEveryState(Context context, Arguments args) {
        return setEveryState(args.checkString(0));
    }

    @Callback(doc = "function():boolean; Sets every paired signal to its own most restrictive valid state. Unlike setEveryState, this works even for signals that don't have a \"Stuj\" state. Returns true if at least one receiver was affected.", direct = true, limit = 32)
    @Optional.Method(modid = "OpenComputers")
    public Object[] setMostRestrictiveOnAll(Context context, Arguments args) {
        return setMostRestrictiveOnAll();
    }

    @Callback(doc = "function(name:string):boolean, string; Returns whether the signal with the specified name has a speed sign, and its text (\"30\", \"50\", \"30S\") if so.", direct = true, limit = 32)
    @Optional.Method(modid = "OpenComputers")
    public Object[] getSpeedSignText(Context context, Arguments args) {
        return getSpeedSignText(args.checkString(0));
    }

    @Callback(doc = "function(name:string):boolean; Returns a list of every valid state of specified signal (by the name of the receiver below the signal)", direct = true, limit = 64)
    @Optional.Method(modid = "OpenComputers")
    public Object[] getValidStatesForSignal(Context context, Arguments args) {
        return getValidStatesForSignal(args.checkString(0));
    }

    @Callback(doc = "function():table; Returns a list containing the name of every paired receiver.", direct = true, limit = 128)
    @Optional.Method(modid = "OpenComputers")
    public Object[] getSignalNames(Context c, Arguments a) {
        return getSignalNames();
    }

    @Callback(doc = "This is a list of every available Signal States in CZSAR", getter = true, direct = true)
    @Optional.Method(modid = "OpenComputers")
    public Object[] states(Context c, Arguments a) {
        return states();
    }

    @Callback(doc = "function():String; Returns RailCraft label name of the controller", direct = true, limit = 32)
    @Optional.Method(modid = "OpenComputers")
    public Object[] getControllerName(Context c, Arguments a) {
        return getControllerName();
    }
}
