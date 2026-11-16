package SCIntegrations.core;

/** A tile entity that reacts to changes of the blocks (cables) next to it. */
public interface INeighborAware {
    /** Called on the server whenever a neighbouring block changed. */
    void onNeighborUpdate();
}
