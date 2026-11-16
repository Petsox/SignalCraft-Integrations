package SCIntegrations.oc.digitalUnivController;

import SCIntegrations.SCIntegrations;
import SCIntegrations.core.Mods;
import SCIntegrations.oc.Digital;
import li.cil.oc.api.driver.DeviceInfo;
import li.cil.oc.api.machine.Arguments;
import li.cil.oc.api.machine.Callback;
import li.cil.oc.api.machine.Context;
import li.cil.oc.api.network.SimpleComponent;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.Optional;
import signalcraft.entities.controllers.TileController;
import signalcraft.entities.controllers.TileReceiver;
import signalcraft.entities.controllers.universal.IUniversalController;
import signalcraft.entities.controllers.universal.TileReceiverUniversal;

import java.util.Map;

@Optional.InterfaceList({
        @Optional.Interface(iface = "li.cil.oc.api.network.SimpleComponent", modid = Mods.OPEN_COMPUTERS_ID, striprefs = true),
        @Optional.Interface(iface = "li.cil.oc.api.driver.DeviceInfo", modid = Mods.OPEN_COMPUTERS_ID, striprefs = true)
})
public class TileDigitalUniversalController extends TileController implements IUniversalController, SimpleComponent, DeviceInfo {

    private static final ResourceLocation TEXTURE = new ResourceLocation(SCIntegrations.MOD_ID + ":textures/models/controllers/controller_universal_digital.png");

    public TileDigitalUniversalController() {
        super(TEXTURE);
        this.setName("Controller");
    }

    @Override
    @Optional.Method(modid = Mods.OPEN_COMPUTERS_ID)
    public String getComponentName() {
        return "signalcraft_universal_controller";
    }

    @Override
    @Optional.Method(modid = Mods.OPEN_COMPUTERS_ID)
    public Map<String, String> getDeviceInfo() {
        return Digital.deviceInfo("Universal signal controller");
    }

    // Computer stuff //

    @Callback(doc = "function(name:string, active:boolean):boolean; Activates or deactivates the paired receiver with the specified name. Returns true on success.", direct = true, limit = 32)
    @Optional.Method(modid = Mods.OPEN_COMPUTERS_ID)
    public Object[] setActive(Context context, Arguments args) {
        final TileReceiver receiver = this.getReceiverByName(args.checkString(0));
        final boolean active = args.checkBoolean(1);
        if (receiver instanceof TileReceiverUniversal) {
            ((TileReceiverUniversal) receiver).activate(active);
            return new Object[]{true};
        }
        return new Object[]{false};
    }

    @Callback(doc = "function(active:boolean):boolean; Activates or deactivates every paired receiver. Returns true if at least one receiver was affected.", direct = true, limit = 32)
    @Optional.Method(modid = Mods.OPEN_COMPUTERS_ID)
    public Object[] setActiveEverything(Context context, Arguments args) {
        final boolean active = args.checkBoolean(0);
        boolean any = false;
        for (TileReceiver receiver : this.getReceivers()) {
            if (receiver instanceof TileReceiverUniversal) {
                ((TileReceiverUniversal) receiver).activate(active);
                any = true;
            }
        }
        return new Object[]{any};
    }

    @Callback(doc = "function():table; Returns a list containing the name of every paired receiver.", direct = true, limit = 128)
    @Optional.Method(modid = Mods.OPEN_COMPUTERS_ID)
    public Object[] getReceiverNames(Context c, Arguments a) {
        return Digital.receiverNames(this);
    }

    @Callback(doc = "function():String; Returns the name of the controller", direct = true, limit = 32)
    @Optional.Method(modid = Mods.OPEN_COMPUTERS_ID)
    public Object[] getControllerName(Context c, Arguments a) {
        return Digital.controllerName(this);
    }
}
