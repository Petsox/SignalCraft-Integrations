package SCIntegrations.oc.digitalDetector;

import SCIntegrations.SCIntegrations;
import SCIntegrations.core.Mods;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import li.cil.oc.api.driver.DeviceInfo;
import li.cil.oc.api.machine.Arguments;
import li.cil.oc.api.machine.Callback;
import li.cil.oc.api.machine.Context;
import li.cil.oc.api.network.Environment;
import li.cil.oc.api.network.Node;
import li.cil.oc.api.network.SimpleComponent;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.Optional;
import signalcraft.blocks.SCBlockContainer;
import signalcraft.emzz.StationFile;
import signalcraft.emzz.layout.DeviceLayout;
import signalcraft.emzz.layout.RzzDesk;
import signalcraft.emzz.logic.Station;
import signalcraft.emzz.scan.TrackScan;
import signalcraft.emzz.tile.DetectorAccess;
import signalcraft.emzz.tile.TileEmzzDetector;
import signalcraft.emzz.tile.TileEmzzField;
import signalcraft.emzz.tile.TileRzzDesk;
import signalcraft.emzz.tile.TrackCircuits;
import signalcraft.entities.controllers.TileController;
import signalcraft.entities.controllers.TileReceiver;
import signalcraft.entities.controllers.universal.TileReceiverUniversal;
import signalcraft.entities.switches.TileSwitch;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Track circuits for a computer: the detection of the RZZ AŽD 71 desk without its interlocking. It is the desk itself
 * ({@link TileRzzDesk}) that finds the circuits in the world by the station file, watches the rail vehicles on them, remembers
 * them over unloaded chunks and lets the track circuit tool edit them, so a computer (ORMS) sees exactly what the desk would. The
 * difference: no interlocking runs here (the desk gets no station of its own), nothing is ever commanded from this block.
 * <p>
 * The scan needs to know where the switches, signals and level crossings stand. They are taken from the receivers bonded to this
 * block and from those of every digital controller on the same OpenComputers network, so nothing has to be bonded twice.
 */
@Optional.InterfaceList({
        @Optional.Interface(iface = "li.cil.oc.api.network.SimpleComponent", modid = Mods.OPEN_COMPUTERS_ID, striprefs = true),
        @Optional.Interface(iface = "li.cil.oc.api.driver.DeviceInfo", modid = Mods.OPEN_COMPUTERS_ID, striprefs = true)
})
public class TileDigitalDetector extends TileRzzDesk implements SimpleComponent, DeviceInfo {

    public static final ResourceLocation TEXTURE = new ResourceLocation(SCIntegrations.MOD_ID + ":textures/models/controllers/controller_detector_digital.png");

    /** signals for the computer: a circuit was occupied or freed, a switch went over, the circuits themselves changed */
    private static final String SIGNAL_CIRCUIT = "track_circuit", SIGNAL_SWITCH = "switch_position", SIGNAL_CHANGED = "track_circuits_changed";
    /** ticks between two looks at the positions of the switches */
    private static final int SWITCH_TICKS = 5;
    private static final Station EMPTY = new Station();

    private byte[] stationData;
    private Station station;
    private String stationError;
    private TrackScan.Result scanned;
    private DeviceLayout plan;
    private Station planFor;

    /**
     * What the computers read. Direct callbacks run in the thread of the computer while the server thread works with the
     * circuits, so they never look at the circuits themselves: a complete map is made on the server and swapped at once.
     */
    private volatile Map<String, Boolean> circuitStates = Collections.emptyMap();
    private volatile Map<String, Boolean> switchStates = Collections.emptyMap();
    private int knownRevision;
    private boolean known;

    public TileDigitalDetector() {
        super();
        this.setName("Detectors");
    }

    @Override
    public ResourceLocation getTexture() {
        return TEXTURE;
    }

    // ---------------- the station: only its track sections, no interlocking ----------------

    private Station loaded() {
        if (station == null && stationData != null && stationError == null) {
            String json = StationFile.unpack(stationData);
            try {
                if (json != null) station = StationFile.load(json);
            } catch (Station.StationException e) {
                // (the stored file stays: another version of SignalCraft may read it)
                stationError = e.errors.isEmpty() ? "chyba" : e.errors.get(0);
            }
        }
        return station;
    }

    /** Never null: without a station file the circuits made by hand work (and are shown) too. */
    @Override
    public Station getStation() {
        Station st = loaded();
        return st == null ? EMPTY : st;
    }

    /** Sets a station file (of any interlocking, only the trackage counts); returns null or the errors of the file. */
    @Override
    public List<String> setStation(String json) {
        final Station loaded;
        try {
            loaded = StationFile.load(json);
        } catch (Station.StationException e) {
            return e.errors;
        }
        // e.g. a file of something else: it would load as a station without any track
        if (loaded.tracks.isEmpty()) return Collections.singletonList("the station has no tracks");
        station = loaded;
        stationData = StationFile.pack(json);
        stationError = null;
        scanned = null;
        markDirty();
        if (world != null) SCBlockContainer.markBlockForUpdate(world, getPos());
        return null;
    }

    @Override
    public String stationJson() {
        return StationFile.unpack(stationData);
    }

    @Override
    public Station layoutStation() {
        return loaded();
    }

    @Override
    public String layoutBox() {
        return null;
    }

    @Override
    public TileEmzzField box(String boxId) {
        return null;
    }

    /** No desk stands here. The window on the client draws the map of the track sections from the plan of the desk. */
    @Override
    public DeviceLayout layout() {
        if (world == null || !world.isRemote) return null;
        Station st = loaded();
        if (st == null || st.rzz == null) return null;
        if (planFor != st) {
            planFor = st;
            plan = RzzDesk.layout(st);
        }
        return plan;
    }

    @Override
    public boolean rebuild() {
        return false;
    }

    @Override
    public void demolish() {}

    @Override
    public void click(EntityPlayer player, double wx, double wy, double wz) {}

    @Override
    public JsonObject deviceState() {
        return new JsonObject();
    }

    // ---------------- connected elements ----------------

    /** The receivers bonded here and those of the controllers on the same computer network. */
    @Override
    public TileReceiver[] getReceivers() {
        Set<TileReceiver> all = new LinkedHashSet<>();
        for (TileReceiver receiver : super.getReceivers()) {
            if (receiver != null) all.add(receiver);
        }
        for (TileController controller : networkControllers()) {
            for (TileReceiver receiver : controller.getReceivers()) {
                if (receiver != null) all.add(receiver);
            }
        }
        return all.toArray(new TileReceiver[0]);
    }

    /** The controllers of SignalCraft on the same OpenComputers network (the other detectors left out). */
    private List<TileController> networkControllers() {
        List<TileController> list = new ArrayList<>();
        Node node = networkNode();
        if (node == null || node.network() == null) return list;
        for (Node other : node.reachableNodes()) {
            Object host = other.host();
            if (host == this || !(host instanceof TileController) || host instanceof TileDigitalDetector) continue;
            TileController controller = (TileController) host;
            if (!controller.isInvalid() && controller.getWorld() == world) list.add(controller);
        }
        return list;
    }

    /** OpenComputers makes an Environment of every SimpleComponent when the class is loaded. */
    private Node networkNode() {
        Object self = this;
        return self instanceof Environment ? ((Environment) self).node() : null;
    }

    /** detectors with rails (older worlds) are taken over once a station is there, not into the empty one */
    @Override
    public List<TileEmzzDetector> detectorTiles() {
        return loaded() == null ? Collections.<TileEmzzDetector>emptyList() : super.detectorTiles();
    }

    // ---------------- the scan of the trackage ----------------

    /** As the RZZ desk does it: the circuits of the sections and switches anew, the others stay. */
    @Override
    public void scan() {
        Station st = loaded();
        if (st == null) return;
        TrackScan.Elements found = new TrackScan.Elements();
        elements(st, found);
        TrackScan.Result result = TrackScan.scan(st, DetectorAccess.rails(world), found);
        scanned = result;
        if (result.sections.isEmpty()) return;
        TrackCircuits circuits = circuits();
        for (String name : circuits.names()) {
            if (st.sections.has(name) || name.startsWith("V:")) circuits.remove(name, circuits.rails(name));
        }
        for (Map.Entry<String, List<int[]>> e : result.sections.entrySet()) circuits.add(e.getKey(), e.getValue());
        for (Map.Entry<String, List<int[]>> e : result.switches.entrySet()) circuits.add("V:" + e.getKey(), e.getValue());
        markDirty();
    }

    // ---------------- what the window shows ----------------

    @Override
    public JsonObject status() {
        JsonObject o = new JsonObject();
        Station st = loaded();
        o.addProperty("loaded", st != null);
        if (st != null) {
            o.addProperty("name", st.name);
            addElements(o, st);
            addSections(o, st);
        }
        if (stationError != null) o.addProperty("error", stationError);
        return o;
    }

    private void addElements(JsonObject o, Station st) {
        TrackScan.Elements found = new TrackScan.Elements();
        elements(st, found);
        JsonObject missing = new JsonObject();
        int expected = 0, there = 0;
        List<String> signals = new ArrayList<>();
        signals.addAll(st.signals.keys());
        signals.addAll(st.shuntSignals.keys());
        List<String> distants = new ArrayList<>(st.distantSignals.keys());
        for (String id : st.switches.keys()) { expected++; there += check(missing, "vyhybky", id, found.switches.containsKey(id)); }
        for (String id : signals) { expected++; there += check(missing, "navestidla", id, found.signals.containsKey(id)); }
        for (String id : distants) { expected++; there += check(missing, "navestidla", id, found.distants.containsKey(id)); }
        for (String id : st.crossings.keys()) { expected++; there += check(missing, "prejezdy", id, found.crossings.containsKey(id)); }
        o.addProperty("expected", expected);
        o.addProperty("found", there);
        o.add("missing", missing);
    }

    private static int check(JsonObject missing, String kind, String id, boolean found) {
        if (found) return 1;
        if (!missing.has(kind)) missing.add(kind, new JsonArray());
        missing.getAsJsonArray(kind).add(new JsonPrimitive(id));
        return 0;
    }

    private void addSections(JsonObject o, Station st) {
        TrackCircuits circuits = circuits();
        JsonArray without = new JsonArray();
        JsonObject map = new JsonObject();
        int n = 0;
        for (Station.Section section : st.sections.values()) {
            if (!circuits.has(section.id)) {
                if (!onlyLine(st, section)) without.add(new JsonPrimitive(circuitLabel(section.id)));
                continue;
            }
            n++;
            for (String track : section.tracks) map.addProperty(track, circuits.occupied(section.id));
        }
        o.add("undetected", without);
        o.add("map", map);
        o.addProperty("circuits", n);
        o.addProperty("sections", st.sections.size());
        JsonArray own = new JsonArray();
        for (String name : circuits.names()) {
            if (!st.sections.has(name) && !name.startsWith("V:") && !name.startsWith("P:")) own.add(new JsonPrimitive(name));
        }
        o.add("own", own);
        if (scanned == null) return;
        JsonArray problems = new JsonArray();
        for (String[] p : scanned.problems) {
            JsonObject q = new JsonObject();
            q.addProperty("k", p[0]);
            q.addProperty("n", p[0].equals("section") ? circuitLabel(p[1]) : p[1]);
            problems.add(q);
        }
        o.add("scan", problems);
    }

    /** the section is a line track only: it need not be watched */
    private static boolean onlyLine(Station st, Station.Section section) {
        for (String track : section.tracks) {
            boolean line = false;
            for (Station.Line l : st.lines.values()) line |= l.track.equals(track);
            if (!line) return false;
        }
        return true;
    }

    // ---------------- every tick ----------------

    @Override
    protected void serverStep(long now, int ticks) {
        super.serverStep(now, ticks);
        publishCircuits();
        if (!known || now / SWITCH_TICKS != (now - ticks) / SWITCH_TICKS) publishSwitches();
        known = true;
    }

    private void publishCircuits() {
        TrackCircuits circuits = circuits();
        Map<String, Boolean> states = new TreeMap<>();
        for (String name : circuits.names()) states.put(name, circuits.occupied(name));
        Station st = loaded();
        if (st != null) {
            for (String id : st.signals.keys()) zone(states, signalcraft.emzz.scan.Zones.signal(id));
            for (Station.Crossing c : st.crossings.values()) {
                for (String track : c.tracks) {
                    String section = st.trackSection.get(track);
                    if (section != null) zone(states, signalcraft.emzz.scan.Zones.crossing(c.id, section));
                }
            }
        }
        Map<String, Boolean> before = circuitStates;
        boolean remade = known && knownRevision != circuits.revision();
        knownRevision = circuits.revision();
        if (known && !remade && states.equals(before)) return;
        circuitStates = Collections.unmodifiableMap(states);
        if (!known) return;
        if (remade) signal(SIGNAL_CHANGED);
        for (Map.Entry<String, Boolean> e : states.entrySet()) {
            Boolean was = before.get(e.getKey());
            if (was != null ? !was.equals(e.getValue()) : e.getValue()) signal(SIGNAL_CIRCUIT, e.getKey(), e.getValue());
        }
    }

    private void zone(Map<String, Boolean> states, String name) {
        Boolean occupied = DetectorAccess.zone(circuits(), name);
        if (occupied != null) states.put(name, occupied);
    }

    /** the positions of the switches with a universal receiver, by the name of the receiver (or of the switch above it) */
    private void publishSwitches() {
        Map<String, Boolean> states = new TreeMap<>();
        for (TileReceiver receiver : getReceivers()) {
            if (!(receiver instanceof TileReceiverUniversal)) continue;
            TileSwitch sw = switchAbove(receiver);
            if (sw == null) continue;
            String own = receiver.getName();
            String name = own == null || own.isEmpty() || own.equals("Receiver") || own.equals("ERROR") ? sw.getName() : own;
            if (name != null && !name.isEmpty()) states.put(name, sw.getIsSwitched());
        }
        Map<String, Boolean> before = switchStates;
        if (states.equals(before)) return;
        switchStates = Collections.unmodifiableMap(states);
        if (!known) return;
        for (Map.Entry<String, Boolean> e : states.entrySet()) {
            if (!e.getValue().equals(before.get(e.getKey()))) signal(SIGNAL_SWITCH, e.getKey(), e.getValue());
        }
    }

    private TileSwitch switchAbove(TileReceiver receiver) {
        for (int i = 1; i <= 10; i++) {
            TileEntity tile = world.getTileEntity(receiver.getPos().up(i));
            if (tile instanceof TileSwitch) return (TileSwitch) tile;
        }
        return null;
    }

    /** an event for the computers on the network: event.pull() gives the name, the address of this component, the values */
    private void signal(String name, Object... values) {
        Node node = networkNode();
        if (node == null || node.network() == null) return;
        Object[] data = new Object[values.length + 1];
        data[0] = name;
        System.arraycopy(values, 0, data, 1, values.length);
        node.sendToReachable("computer.signal", data);
    }

    // ---------------- OpenComputers ----------------
    // SimpleComponent is implemented alone on purpose: OC's ASM ClassTransformer injects Environment (node(), onConnect,
    // onDisconnect, onMessage, joining the network, NBT). Implementing Environment by hand collides with it.

    @Override
    @Optional.Method(modid = Mods.OPEN_COMPUTERS_ID)
    public String getComponentName() {
        return "signalcraft_detector";
    }

    @Override
    @Optional.Method(modid = Mods.OPEN_COMPUTERS_ID)
    public Map<String, String> getDeviceInfo() {
        Map<String, String> info = new HashMap<>();
        info.put(DeviceAttribute.Class, DeviceClass.Input);
        info.put(DeviceAttribute.Description, "Track circuit detector");
        info.put(DeviceAttribute.Vendor, "SignalCraft-Integrations");
        info.put(DeviceAttribute.Product, "Digitized Track Relay KO-71");
        return info;
    }

    @Callback(doc = "function():string; Returns the name of the detector.", direct = true, limit = 32)
    @Optional.Method(modid = Mods.OPEN_COMPUTERS_ID)
    public Object[] getControllerName(Context context, Arguments args) {
        return new Object[]{this.getName()};
    }

    @Callback(doc = "function(circuit:string):boolean; Returns whether a rail vehicle stands on the track circuit; nil when there is no such circuit. Circuits: a track section of the station (its id), \"V:\" + switch, \"P:\" + level crossing, a circuit made by hand, and the zones \"N:\" + signal (a train just behind the signal) and \"X:\" + crossing + \"|\" + section (a train on the crossing).", direct = true, limit = 128)
    @Optional.Method(modid = Mods.OPEN_COMPUTERS_ID)
    public Object[] isOccupied(Context context, Arguments args) {
        return new Object[]{circuitStates.get(args.checkString(0))};
    }

    @Callback(doc = "function():table; Returns every track circuit and zone as {name = occupied}.", direct = true, limit = 16)
    @Optional.Method(modid = Mods.OPEN_COMPUTERS_ID)
    public Object[] getStates(Context context, Arguments args) {
        return new Object[]{circuitStates};
    }

    @Callback(doc = "function():table; Returns a list of the occupied track circuits and zones.", direct = true, limit = 16)
    @Optional.Method(modid = Mods.OPEN_COMPUTERS_ID)
    public Object[] getOccupied(Context context, Arguments args) {
        List<String> list = new ArrayList<>();
        for (Map.Entry<String, Boolean> e : circuitStates.entrySet()) if (e.getValue()) list.add(e.getKey());
        return new Object[]{list.toArray(new String[0])};
    }

    @Callback(doc = "function():table; Returns the real position of the connected switches as {name = activated}, by the names setActive of the universal controller takes.", direct = true, limit = 16)
    @Optional.Method(modid = Mods.OPEN_COMPUTERS_ID)
    public Object[] getSwitches(Context context, Arguments args) {
        return new Object[]{switchStates};
    }

    @Callback(doc = "function():table; Returns {name = label} of every circuit the station can have and of those made by hand.")
    @Optional.Method(modid = Mods.OPEN_COMPUTERS_ID)
    public Object[] getCircuitNames(Context context, Arguments args) {
        Map<String, String> names = new LinkedHashMap<>();
        for (String[] n : circuitNames()) names.put(n[0], n[1]);
        return new Object[]{names};
    }

    @Callback(doc = "function():string, string; Returns the id and the name of the loaded station, nil when there is none.")
    @Optional.Method(modid = Mods.OPEN_COMPUTERS_ID)
    public Object[] getStationName(Context context, Arguments args) {
        Station st = loaded();
        return st == null ? new Object[]{null} : new Object[]{st.id, st.name};
    }

    @Callback(doc = "function(json:string):boolean, table; Loads a station file of ORMS Layout Generator. Returns true, or false and a list of the errors in it. The track circuits already found stay until the next scan().")
    @Optional.Method(modid = Mods.OPEN_COMPUTERS_ID)
    public Object[] loadStation(Context context, Arguments args) {
        List<String> errors = setStation(new String(args.checkByteArray(0), java.nio.charset.StandardCharsets.UTF_8));
        return errors == null ? new Object[]{true} : new Object[]{false, errors.toArray(new String[0])};
    }

    @Callback(doc = "function():number, table; Finds the track circuits in the world by the station file and the switches, signals and crossings connected to the detector or to the digital controllers on the same network. Returns the number of the track sections found and a list of problems {kind, name}; nil when no station is loaded.")
    @Optional.Method(modid = Mods.OPEN_COMPUTERS_ID)
    public Object[] scan(Context context, Arguments args) {
        if (loaded() == null) return new Object[]{null, "no station"};
        // the scan walks along the whole trackage: a computer cannot call it in every tick
        context.pause(1);
        scan();
        return new Object[]{scanned.sections.size(), scanned.problems.toArray(new String[0][])};
    }

    // ---------------- NBT ----------------

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        if (stationData != null) tag.setByteArray("detectorStation", stationData);
        return tag;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        byte[] data = tag.hasKey("detectorStation") ? tag.getByteArray("detectorStation") : null;
        if (java.util.Arrays.equals(data, stationData)) return;
        stationData = data;
        station = null;
        stationError = null;
    }
}
