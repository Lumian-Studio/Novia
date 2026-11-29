package xyz.lumian.novia.api.platform.mod;

import org.jetbrains.annotations.ApiStatus;



//**********************************************************************************************************************
/// The base class used for mod entry points. Do not use this directly,instead use the dedicated ones extending from
/// this one.
public interface IModEntrypoint
{
    //******************************************************************************************************************
    /// Provides the necessary context to set up the mod upon initialisation, this is the place where all mod
    /// registering will be happening.
    @ApiStatus.OverrideOnly
    void initialise(InitContext setup);
}
