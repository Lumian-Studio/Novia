package xyz.lumian.novia.api.platform.mod;

import net.fabricmc.api.DedicatedServerModInitializer;
import org.jetbrains.annotations.ApiStatus;



//**********************************************************************************************************************
/// A subclass of [IModEntrypoint] that sets up the mod's initialisation logic in server environments.
public interface IServerEntrypoint
    extends
        IModEntrypoint,
        DedicatedServerModInitializer
{
    //******************************************************************************************************************
    @Override
    @ApiStatus.NonExtendable
    default void onInitializeServer()
    {
        this.initialise(new InitContext());
    }
}
