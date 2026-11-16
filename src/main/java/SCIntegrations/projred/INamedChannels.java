package SCIntegrations.projred;

/**
 * A bundled tile configured with one line of comma separated names (receivers
 * or signal states) per wire colour; edited with {@link GuiBundledNames}.
 */
public interface INamedChannels {
    /** The 16 lines, indexed by wire colour; entries may be null. */
    String[] getChannelNames();

    void setChannelNames(String[] names);
}
