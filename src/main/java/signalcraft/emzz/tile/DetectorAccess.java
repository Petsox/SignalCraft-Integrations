package signalcraft.emzz.tile;

import net.minecraft.world.World;
import signalcraft.emzz.scan.RailMap;

/**
 * What the Digital Detector (SignalCraft-Integrations) needs from the track circuits of the RZZ desk and SignalCraft keeps
 * package-private: the rails of the world for the scan of the trackage, and the zones behind the signals and on the crossings.
 */
public final class DetectorAccess {
    private DetectorAccess() {}

    /** the rails of the world as the scan of the RZZ desk reads them */
    public static RailMap rails(World world) { return new WorldRails(world); }

    /** a vehicle in the zone ({@link signalcraft.emzz.scan.Zones}), null = there is no such zone */
    public static Boolean zone(TrackCircuits circuits, String name) { return circuits.zone(name); }
}
