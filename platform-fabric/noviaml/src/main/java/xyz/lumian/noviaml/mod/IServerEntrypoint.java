package xyz.lumian.noviaml.mod;

import net.fabricmc.api.DedicatedServerModInitializer;
import xyz.lumian.noviaml.FabricInitContext;



//**********************************************************************************************************************
/// A subclass of [IModEntrypoint] that sets up the mod's initialisation logic in server environments.
public interface IServerEntrypoint
    extends
        IModEntrypoint,
        DedicatedServerModInitializer
{
    //******************************************************************************************************************
    @Override default void onInitializeServer() { this.initialise(FabricInitContext.INSTANCE); }
}
