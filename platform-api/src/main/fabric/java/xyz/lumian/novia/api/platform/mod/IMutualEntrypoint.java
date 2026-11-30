package xyz.lumian.novia.api.platform.mod;

import net.fabricmc.api.ModInitializer;
import org.jetbrains.annotations.ApiStatus;



//**********************************************************************************************************************
/// A subclass of [IModEntrypoint] that sets up the mod's initialisation logic in both server AND client environments.
public interface IMutualEntrypoint
    extends
        IModEntrypoint,
        ModInitializer
{
    //******************************************************************************************************************
    @Override
    @ApiStatus.NonExtendable
    default void onInitialize()
    {
        this.initialise(new InitContext());
    }
}
