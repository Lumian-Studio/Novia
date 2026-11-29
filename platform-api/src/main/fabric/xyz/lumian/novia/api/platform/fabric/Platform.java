package xyz.lumian.novia.api.platform.fabric;

import net.fabricmc.fabric.api.entity.event.v1.ServerEntityLevelChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.CommonLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.SharedConstants;
import xyz.lumian.novia.api.platform.Environment;
import xyz.lumian.novia.api.platform.IPlatform;
import xyz.lumian.novia.api.platform.event.wrapper.FabricEventAdapter;
import xyz.lumian.novia.api.platform.event.wrapper.NativeEvent;
import xyz.lumian.novia.api.platform.mod.Entrypoint;
import xyz.lumian.novia.api.platform.mod.InitContext;

import java.nio.file.Path;



//**********************************************************************************************************************
@Entrypoint
public class Platform
    implements IPlatform
{
    //******************************************************************************************************************
    static
    {
        try (final var reg = new FabricEventAdapter.Registry())
        {
            // SERVER EVENTS
            reg.register(NativeEvent.SERVER_STARTING, ServerLifecycleEvents.SERVER_STARTING,
                (handlers -> (server -> handlers.forEach(handler -> handler.handle(server)))));
            reg.register(NativeEvent.SERVER_STARTED, ServerLifecycleEvents.SERVER_STARTED,
                (handlers -> (server -> handlers.forEach(handler -> handler.handle(server)))));
            reg.register(NativeEvent.SERVER_STOPPING, ServerLifecycleEvents.SERVER_STOPPING,
                (handlers -> (server -> handlers.forEach(handler -> handler.handle(server)))));
            reg.register(NativeEvent.SERVER_STOPPED, ServerLifecycleEvents.SERVER_STOPPED,
                (handlers -> (server -> handlers.forEach(handler -> handler.handle(server)))));
            reg.register(NativeEvent.DATAPACK_SYNC, ServerLifecycleEvents.SYNC_DATA_PACK_CONTENTS,
                (handlers -> ((player, joined) -> handlers.forEach(handler -> handler.handle(player, !joined)))));
            reg.register(NativeEvent.LEVEL_SAVED, ServerLifecycleEvents.AFTER_SAVE, (handlers -> ((server, _, force) ->
            {
                for (final var level : server.getAllLevels())
                {
                    if (!(SharedConstants.DEBUG_DONT_SAVE_WORLD || level.noSave && !force))
                    {
                        handlers.forEach(handler -> handler.handle(level));
                    }
                }
            })));
            
            // COMMON EVENTS
            reg.register(NativeEvent.TAGS_UPDATED, CommonLifecycleEvents.TAGS_LOADED,
                (handlers -> ((provider, client) -> handlers.forEach(handler -> handler.handle(provider, client)))));
            
            // LIVING ENTITY EVENTS
            reg.register(NativeEvent.LIVING_ENTITY_DYING, ServerLivingEntityEvents.ALLOW_DEATH,
                (handlers -> ((entity, source, _) ->
                {
                    for (final var handler : handlers)
                    {
                        if (!handler.handle(entity, source))
                        {
                            return false;
                        }
                    }
                    
                    return true;
                })));
            reg.register(NativeEvent.LIVING_TAKE_DAMAGE, ServerLivingEntityEvents.ALLOW_DAMAGE,
                (handlers -> ((entity, source, amount) ->
                {
                    for (final var handler : handlers)
                    {
                        if (!handler.handle(entity, source, amount))
                        {
                            return false;
                        }
                    }
                    
                    return true;
                })));
            reg.register(NativeEvent.LIVING_AFTER_DAMAGE, ServerLivingEntityEvents.AFTER_DAMAGE,
                (handlers -> ((entity, source, base, actual, blocked) -> handlers
                    .forEach(handler -> handler.handle(entity, source, base, actual, blocked)))));
            
            
            // PLAYER EVENTS
            reg.register(NativeEvent.PLAYER_CHANGED_LEVEL, ServerEntityLevelChangeEvents.AFTER_PLAYER_CHANGE_LEVEL,
                (handlers -> (((player, origin, destination) -> handlers
                    .forEach(handler -> handler.handle(player, origin, destination))))));
        }
    }
    
    //******************************************************************************************************************
    private final FabricLoader loader;
    private final Environment  environment;
    private final Path         modsDir;
    
    //******************************************************************************************************************
    public Platform()
    {
        this.loader      = FabricLoader.getInstance();
        this.environment = switch (this.loader.getEnvironmentType())
        {
            case CLIENT -> Environment.CLIENT;
            case SERVER -> Environment.SERVER;
        };
        this.modsDir     = this.loader.getGameDir().resolve("mods");
    }
    
    //==================================================================================================================
    @Override public void initialise(final InitContext context) { this.finaliseInitialisation(); }
    
    //==================================================================================================================
    @Override public Environment getEnvironment() { return this.environment; }
    @Override public String      getLoaderName()  { return "fabric"; }
    @Override public boolean     isInDev()        { return this.loader.isDevelopmentEnvironment(); }
    @Override public Path        getGameDir()     { return this.loader.getGameDir(); }
    @Override public Path        getConfigDir()   { return this.loader.getConfigDir(); }
    @Override public Path        getModsDir()     { return this.modsDir; }
}
