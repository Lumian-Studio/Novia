package xyz.lumian.noviaml.mod;

import net.fabricmc.api.ModInitializer;


//**********************************************************************************************************************
/// A subclass of [IModEntrypoint] that sets up the mod's initialisation logic in both server AND client environments.
public interface IMutualEntrypoint
    extends
        IModEntrypoint,
        ModInitializer
{
    //******************************************************************************************************************
    @Override
    default void onInitialize()
    {
        this.initialise(new InitContext());
    }
}
