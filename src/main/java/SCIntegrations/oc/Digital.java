package SCIntegrations.oc;

import li.cil.oc.api.driver.DeviceInfo.DeviceAttribute;
import li.cil.oc.api.driver.DeviceInfo.DeviceClass;
import signalcraft.entities.controllers.TileController;
import signalcraft.entities.controllers.TileReceiver;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * What the three computer controllers have in common. Only call this from
 * methods that exist when OpenComputers is installed (@Optional.Method).
 *
 * The tiles implement SimpleComponent alone on purpose: OC's ASM ClassTransformer auto-injects
 * Environment (node(), onConnect/onDisconnect/onMessage, network join/leave, NBT save/load)
 * into any class implementing SimpleComponent. Implementing Environment by hand collides
 * with that injector and silently breaks the component (see "Component logic could not be
 * injected" in the log).
 */
public final class Digital {
    private Digital() {}

    public static Map<String, String> deviceInfo(String description) {
        final Map<String, String> info = new HashMap<>();
        info.put(DeviceAttribute.Class, DeviceClass.Communication);
        info.put(DeviceAttribute.Description, description);
        info.put(DeviceAttribute.Vendor, "SignalCraft-Integrations");
        info.put(DeviceAttribute.Product, "Digitized Signal Sender X3");
        return info;
    }

    /** Callback result: the names of all paired receivers. */
    public static Object[] receiverNames(TileController controller) {
        final List<String> names = new ArrayList<>();
        for (TileReceiver receiver : controller.getReceivers()) {
            if (receiver.getName() != null) {
                names.add(receiver.getName());
            }
        }
        return new Object[]{names};
    }

    /** Callback result: the name of the controller itself. */
    public static Object[] controllerName(TileController controller) {
        final String name = controller.getName();
        if (name == null) {
            throw new IllegalArgumentException("no valid controller found");
        }
        return new Object[]{name};
    }
}
