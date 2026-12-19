package xyz.lumian.noviaml.mod;

import net.fabricmc.api.ClientModInitializer;
import xyz.lumian.noviaml.FabricInitContext;


//**********************************************************************************************************************
/// A subclass of [IModEntrypoint] that sets up the mod's initialisation logic in client environments.
public interface IClientEntrypoint
    extends
        IModEntrypoint,
        ClientModInitializer
{
    //******************************************************************************************************************
    @Override default void onInitializeClient() { this.initialise(FabricInitContext.INSTANCE); }
}
