package SCIntegrations.projred;

import net.minecraft.client.resources.I18n;
import net.minecraft.util.text.TextComponentTranslation;
import signalcraft.entities.controllers.TileContReceBase;
import signalcraft.signalUtils.Utils;

import java.util.Arrays;

/** Editor of an {@link INamedChannels} tile: one text field of comma separated names per wire colour. */
public class GuiBundledNames<T extends TileContReceBase & INamedChannels> extends GuiBundledRowScreen {
    private static final int FIELD_WIDTH = 110;
    private static final int FIELD_MAX_LENGTH = 48;

    private final T tile;
    private final String guideKey;
    private final String doneMessageKey;

    /**
     * @param guideKey       translation key of the three help lines ("key", "key2", "key3")
     * @param doneMessageKey chat message shown when the editor is closed
     */
    public GuiBundledNames(final T tile, final String guideKey, final String doneMessageKey) {
        super(tile);
        this.tile = tile;
        this.guideKey = guideKey;
        this.doneMessageKey = doneMessageKey;
    }

    @Override
    protected int getFieldCount() {
        return 1;
    }

    @Override
    protected int getFieldWidth(int fieldIndex) {
        return FIELD_WIDTH;
    }

    @Override
    protected int getFieldMaxLength(int fieldIndex) {
        return FIELD_MAX_LENGTH;
    }

    @Override
    protected String getFieldLabel(int fieldIndex) {
        return null;
    }

    @Override
    protected String getInitialFieldText(int row, int fieldIndex) {
        return tile.getChannelNames()[row];
    }

    @Override
    protected String[] getGuideTextLines() {
        return new String[]{I18n.format(guideKey), I18n.format(guideKey + "2"), I18n.format(guideKey + "3")};
    }

    @Override
    protected void onDone(String[][] fieldValues) {
        final String[] names = new String[ROWS];
        for (int i = 0; i < ROWS; i++) {
            names[i] = fieldValues[i][0].trim();
        }
        tile.setChannelNames(names);

        Utils.sendMessage(this.mc.player, new TextComponentTranslation(doneMessageKey));
        Utils.sendMessage(this.mc.player, Arrays.toString(names));
    }
}
