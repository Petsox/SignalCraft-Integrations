package SCIntegrations.oc.digitalCrossController;

import SCIntegrations.SCIntegrations;
import SCIntegrations.core.Mods;
import SCIntegrations.core.NamedCrossings;
import SCIntegrations.oc.Digital;
import li.cil.oc.api.driver.DeviceInfo;
import li.cil.oc.api.machine.Arguments;
import li.cil.oc.api.machine.Callback;
import li.cil.oc.api.machine.Context;
import li.cil.oc.api.network.SimpleComponent;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.Optional;
import signalcraft.entities.controllers.crossings.TileCrossingController;
import signalcraft.signalUtils.Consts;

import java.util.Map;

@Optional.InterfaceList({
        @Optional.Interface(iface = "li.cil.oc.api.network.SimpleComponent", modid = Mods.OPEN_COMPUTERS_ID, striprefs = true),
        @Optional.Interface(iface = "li.cil.oc.api.driver.DeviceInfo", modid = Mods.OPEN_COMPUTERS_ID, striprefs = true)
})
public class TileDigitalCrossingController extends TileCrossingController implements SimpleComponent, DeviceInfo {

    private static final ResourceLocation TEXTURE = new ResourceLocation(SCIntegrations.MOD_ID + ":textures/models/controllers/controller_crossing_digital.png");

    private final NamedCrossings crossings = new NamedCrossings(this);

    public TileDigitalCrossingController() {
        super(TEXTURE);
        this.setGuiId(Consts.GuiIDs.NOGUI);
    }

    @Override
    @Optional.Method(modid = Mods.OPEN_COMPUTERS_ID)
    public String getComponentName() {
        return "signalcraft_crossing_controller";
    }

    @Override
    @Optional.Method(modid = Mods.OPEN_COMPUTERS_ID)
    public Map<String, String> getDeviceInfo() {
        return Digital.deviceInfo("Crossing controller");
    }

    // Computer stuff //

    @Callback(doc = "function(name:string, state:boolean):boolean; Activates or deactivates every paired crossing receiver with the specified name. state=true lowers the barriers, state=false raises them (a receiver is only raised if it has barriers, unless none of the paired receivers do). Returns true if at least one receiver matched.", direct = true, limit = 32)
    @Optional.Method(modid = Mods.OPEN_COMPUTERS_ID)
    public Object[] activate(Context context, Arguments args) {
        return new Object[]{crossings.activate(args.checkString(0), args.checkBoolean(1))};
    }

    @Callback(doc = "function(state:boolean):boolean; Activates or deactivates every paired crossing receiver, preserving the normal barrier logic (always drops all barriers, but only raises the ones that have barriers unless none of them do). Returns true if at least one receiver was affected.", direct = true, limit = 32)
    @Optional.Method(modid = Mods.OPEN_COMPUTERS_ID)
    public Object[] activateAll(Context context, Arguments args) {
        final boolean any = this.getReceivers().length > 0;
        this.setBarrierState(args.checkBoolean(0));
        return new Object[]{any};
    }

    @Callback(doc = "function(name:string):boolean; Returns true if every paired crossing receiver with the specified name has its arm down, false otherwise (including if no receiver matched).", direct = true, limit = 128)
    @Optional.Method(modid = Mods.OPEN_COMPUTERS_ID)
    public Object[] isArmDownFor(Context context, Arguments args) {
        return new Object[]{crossings.isArmDownFor(args.checkString(0))};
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

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        crossings.writeToNBT(tag);
        return tag;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        crossings.readFromNBT(tag);
    }
}
