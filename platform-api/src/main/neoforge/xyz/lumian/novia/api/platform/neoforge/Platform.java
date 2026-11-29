package xyz.lumian.novia.api.platform.neoforge;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import xyz.lumian.novia.api.platform.Environment;
import xyz.lumian.novia.api.platform.IPlatform;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerChangedDimensionEvent;
import xyz.lumian.novia.api.platform.event.wrapper.NativeEvent;
import xyz.lumian.novia.api.platform.event.wrapper.NeoEventAdapter;
import xyz.lumian.novia.api.platform.mod.InitContext;

import java.nio.file.Path;
import java.util.Objects;



//**********************************************************************************************************************
@Mod("novia_platform_api")
public class Platform
    implements IPlatform
{
    //******************************************************************************************************************
    static
    {
        try (final var reg = new NeoEventAdapter.Registry())
        {
            // SERVER EVENTS
            reg.register(NativeEvent.SERVER_STARTING, ServerStartingEvent.class,
                (handlers -> (args -> handlers.forEach(handler -> handler.handle(args.getServer())))));
            reg.register(NativeEvent.SERVER_STARTED, ServerStartedEvent.class,
                (handlers -> (args -> handlers.forEach(handler -> handler.handle(args.getServer())))));
            reg.register(NativeEvent.SERVER_STOPPING, ServerStoppingEvent.class,
                (handlers -> (args -> handlers.forEach(handler -> handler.handle(args.getServer())))));
            reg.register(NativeEvent.SERVER_STOPPED, ServerStoppedEvent.class,
                (handlers -> (args -> handlers.forEach(handler -> handler.handle(args.getServer())))));
            reg.register(NativeEvent.DATAPACK_SYNC, OnDatapackSyncEvent.class, (handlers -> (args ->
            {
                final boolean flag = (args.getPlayer() == null);
                args.getRelevantPlayers().forEach(player -> handlers.forEach(handler -> handler.handle(player, flag)));
            })));
            reg.register(NativeEvent.LEVEL_SAVED, LevelEvent.Save.class,
                (handlers -> (args -> handlers.forEach(handler -> handler.handle(args.getLevel())))));
            
            // COMMON EVENTS
            reg.register(NativeEvent.TAGS_UPDATED, TagsUpdatedEvent.class, (handlers -> (args
                -> handlers.forEach(handler -> handler.handle(
                    args.getLookupProvider(),
                    (args.getUpdateCause() == TagsUpdatedEvent.UpdateCause.CLIENT_PACKET_RECEIVED))))));
            
            // LIVING ENTITY EVENTS
            reg.register(NativeEvent.LIVING_ENTITY_DYING, LivingDeathEvent.class, (handlers -> (args ->
            {
                for (final var handler : handlers)
                {
                    if (!handler.handle(args.getEntity(), args.getSource()))
                    {
                        args.setCanceled(true);
                        return;
                    }
                }
            })));
            reg.register(NativeEvent.LIVING_TAKE_DAMAGE, LivingIncomingDamageEvent.class, (handlers -> (args ->
            {
                for (final var handler : handlers)
                {
                    if (!handler.handle(args.getEntity(), args.getSource(), args.getAmount()))
                    {
                        args.setCanceled(true);
                        return;
                    }
                }
            })));
            reg.register(NativeEvent.LIVING_AFTER_DAMAGE, LivingDamageEvent.Post.class, (handlers -> (args
                -> handlers.forEach(handler -> handler.handle(
                    args.getEntity(),
                    args.getSource(),
                    args.getOriginalDamage(),
                    args.getNewDamage(),
                    (args.getBlockedDamage() > 0f))))));
            
            // PLAYER EVENTS
            reg.register(NativeEvent.PLAYER_CHANGED_LEVEL, PlayerChangedDimensionEvent.class, (handlers -> (args ->
            {
                final ServerPlayer    player = (ServerPlayer) args.getEntity();
                final MinecraftServer server = Objects.requireNonNull(player.level()).getServer();
                final ServerLevel     from   = Objects.requireNonNull(server.getLevel(args.getFrom()));
                final ServerLevel     to     = Objects.requireNonNull(server.getLevel(args.getTo()));
                handlers.forEach(handler -> handler.handle(player, from, to));
            })));
        }
    }
    
    //******************************************************************************************************************
    private final Environment environment;
    
    //******************************************************************************************************************
    public Platform()
    {
        this.environment = switch (FMLEnvironment.getDist())
        {
            case CLIENT           -> Environment.CLIENT;
            case DEDICATED_SERVER -> Environment.SERVER;
        };
    }
    
    //==================================================================================================================
    @Override public void initialise(final InitContext context) { this.finaliseInitialisation(); }
    
    //==================================================================================================================
    @Override public Environment getEnvironment() { return this.environment; }
    @Override public String      getLoaderName()  { return "neoforge"; }
    @Override public boolean     isInDev()        { return !FMLEnvironment.isProduction(); }
    @Override public Path        getGameDir()     { return FMLPaths.GAMEDIR  .get(); }
    @Override public Path        getConfigDir()   { return FMLPaths.CONFIGDIR.get(); }
    @Override public Path        getModsDir()     { return FMLPaths.MODSDIR  .get(); }
}
