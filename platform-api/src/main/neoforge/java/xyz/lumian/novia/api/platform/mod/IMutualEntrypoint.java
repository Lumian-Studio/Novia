package xyz.lumian.novia.api.platform.mod;



//**********************************************************************************************************************
/// A subclass of [IModEntrypoint] that sets up the mod's initialisation logic in both server AND client environments.
public interface IMutualEntrypoint extends IClientEntrypoint, IServerEntrypoint {}
