package xyz.lumian.novia.api.platform.mod;

import net.fabricmc.api.ClientModInitializer;
import org.jetbrains.annotations.ApiStatus;



//**********************************************************************************************************************
/// A subclass of [IModEntrypoint] that sets up the mod's initialisation logic in client environments.
public interface IClientEntrypoint
    extends
        IModEntrypoint,
        ClientModInitializer
{
    //******************************************************************************************************************
    @Override
    @ApiStatus.NonExtendable
    default void onInitializeClient()
    {
        this.initialise(new InitContext());
    }
}
