package SCIntegrations.core;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import signalcraft.entities.controllers.TileReceiver;
import signalcraft.entities.controllers.crossings.TileCrossingController;
import signalcraft.entities.controllers.crossings.TileCrossingReceiver;
import signalcraft.entities.levelCrossings.ILevelCrossing;

import java.util.HashSet;
import java.util.Set;

/**
 * Lets a crossing controller operate its paired receivers in groups chosen by
 * receiver name. Shared by the bundled-cable and the computer controller.
 */
public final class NamedCrossings {
    private final TileCrossingController controller;
    // names currently commanded active (barriers down); used to avoid raising a barrier
    // that's shared with another receiver whose name is still active - see activate()
    private final Set<String> activeNames = new HashSet<>();

    public NamedCrossings(TileCrossingController controller) {
        this.controller = controller;
    }

    /**
     * Lowers ({@code state} true) or raises the crossings of every receiver called {@code name}.
     *
     * @return whether any paired receiver has that name
     */
    public boolean activate(String name, boolean state) {
        boolean any = false;
        if (state) {
            activeNames.add(name);
        } else {
            activeNames.remove(name);
        }
        final boolean nameHasBarriers = !state && nameHasBarriers(name);
        for (TileReceiver receiver : controller.getReceivers()) {
            if (!(receiver instanceof TileCrossingReceiver) || !name.equals(receiver.getName())) {
                continue;
            }
            final TileCrossingReceiver crossingReceiver = (TileCrossingReceiver) receiver;
            if (state) {
                // lowering always drops the barriers, matching setBarrierState(true)
                crossingReceiver.setCrossingState(true);
            } else if ((!nameHasBarriers || crossingReceiver.signalHasBarriers())
                    && !isCrossingHeldByOtherActiveName(crossingReceiver, name)) {
                // raising only affects receivers that actually have barriers, unless none of the receivers with this name do,
                // and never raises a physical barrier that another still-active name is also relying on
                crossingReceiver.setCrossingState(false);
            }
            any = true;
        }
        return any;
    }

    /** True if every receiver called {@code name} has its arm down; false if there is none. */
    public boolean isArmDownFor(String name) {
        boolean any = false;
        for (TileReceiver receiver : controller.getReceivers()) {
            if (!(receiver instanceof TileCrossingReceiver) || !name.equals(receiver.getName())) {
                continue;
            }
            if (!((TileCrossingReceiver) receiver).isArmDown()) {
                return false;
            }
            any = true;
        }
        return any;
    }

    private boolean nameHasBarriers(String name) {
        for (TileReceiver receiver : controller.getReceivers()) {
            if (receiver instanceof TileCrossingReceiver && name.equals(receiver.getName())
                    && ((TileCrossingReceiver) receiver).signalHasBarriers()) {
                return true;
            }
        }
        return false;
    }

    // true if the physical crossing found above `receiver` is also reachable from a receiver
    // belonging to a different, still-active name - i.e. two named groups share one barrier
    private boolean isCrossingHeldByOtherActiveName(TileCrossingReceiver receiver, String excludeName) {
        final TileEntity crossing = findCrossingTile(receiver);
        if (crossing == null) return false;

        for (TileReceiver other : controller.getReceivers()) {
            if (!(other instanceof TileCrossingReceiver) || other == receiver) continue;
            final String otherName = other.getName();
            if (otherName == null || otherName.equals(excludeName) || !activeNames.contains(otherName)) continue;
            if (findCrossingTile((TileCrossingReceiver) other) == crossing) return true;
        }
        return false;
    }

    // mirrors TileCrossingReceiver's private findCrossing() scan, using only public API
    private static TileEntity findCrossingTile(TileCrossingReceiver receiver) {
        for (int i = 1; i <= 10; i++) {
            final TileEntity tile = receiver.getWorld().getTileEntity(receiver.getPos().up(i));
            if (tile instanceof ILevelCrossing) {
                return tile;
            }
        }
        return null;
    }

    public void writeToNBT(NBTTagCompound tag) {
        NameLists.write(tag, "activeNames", activeNames);
    }

    public void readFromNBT(NBTTagCompound tag) {
        NameLists.read(tag, "activeNames", activeNames);
    }
}
