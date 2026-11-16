package SCIntegrations.projred;

import mrtjp.projectred.api.ProjectRedAPI;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;

/**
 * The bundled cable signal arriving at a controller, merged over all six
 * sides. Remembers the last signal seen so that a controller only reacts to
 * the colours that actually changed.
 */
public final class BundledInput {
    public static final int CHANNELS = 16;

    public interface ChannelListener {
        /** @param channel wire colour, 0-15; @param powered whether that colour is now on */
        void onChannelChanged(int channel, boolean powered);
    }

    private final byte[] current = new byte[CHANNELS];

    /** Reads the cables around {@code tile} and reports every colour that changed since the last call. */
    public void poll(TileEntity tile, ChannelListener listener) {
        if (ProjectRedAPI.transmissionAPI == null) {
            return;
        }
        final byte[] merged = new byte[CHANNELS];
        boolean anyConnected = false;
        for (EnumFacing side : EnumFacing.VALUES) {
            final byte[] input = ProjectRedAPI.transmissionAPI.getBundledInput(tile.getWorld(), tile.getPos(), side);
            if (input == null) continue;
            anyConnected = true;
            for (int i = 0; i < CHANNELS; i++) {
                merged[i] = (byte) Math.max(merged[i] & 0xFF, input[i] & 0xFF);
            }
        }
        if (!anyConnected) {
            return;
        }
        for (int i = 0; i < CHANNELS; i++) {
            if (merged[i] != current[i]) {
                listener.onChannelChanged(i, merged[i] != 0);
            }
        }
        System.arraycopy(merged, 0, current, 0, CHANNELS);
    }

    public void writeToNBT(NBTTagCompound tag) {
        tag.setByteArray("currentSignal", current);
    }

    public void readFromNBT(NBTTagCompound tag) {
        final byte[] stored = tag.getByteArray("currentSignal");
        if (stored.length == CHANNELS) {
            System.arraycopy(stored, 0, current, 0, CHANNELS);
        }
    }
}
