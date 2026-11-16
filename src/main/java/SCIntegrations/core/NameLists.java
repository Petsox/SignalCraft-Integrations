package SCIntegrations.core;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraftforge.common.util.Constants;

import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

/** Comma separated receiver/state names as typed into the editors, and their NBT form. */
public final class NameLists {
    private NameLists() {}

    /** The distinct non-empty names of "a, b,c"; empty for null or blank input. */
    public static Set<String> parse(String csv) {
        final Set<String> names = new HashSet<>();
        if (csv != null) {
            for (String name : csv.split(",")) {
                final String trimmed = name.trim();
                if (!trimmed.isEmpty()) {
                    names.add(trimmed);
                }
            }
        }
        return names;
    }

    public static void write(NBTTagCompound tag, String key, String[] values) {
        write(tag, key, Arrays.asList(values));
    }

    public static void write(NBTTagCompound tag, String key, Collection<String> values) {
        final NBTTagList list = new NBTTagList();
        for (String value : values) {
            list.appendTag(new NBTTagString(value == null ? "" : value));
        }
        tag.setTag(key, list);
    }

    /** Fills {@code target} from the list stored under {@code key}; leaves it untouched when there is none. */
    public static void read(NBTTagCompound tag, String key, String[] target) {
        if (tag.hasKey(key)) {
            final NBTTagList list = tag.getTagList(key, Constants.NBT.TAG_STRING);
            for (int i = 0; i < list.tagCount() && i < target.length; i++) {
                target[i] = list.getStringTagAt(i);
            }
        }
    }

    /** Replaces the contents of {@code target} with the list stored under {@code key}. */
    public static void read(NBTTagCompound tag, String key, Set<String> target) {
        target.clear();
        final NBTTagList list = tag.getTagList(key, Constants.NBT.TAG_STRING);
        for (int i = 0; i < list.tagCount(); i++) {
            target.add(list.getStringTagAt(i));
        }
    }
}
