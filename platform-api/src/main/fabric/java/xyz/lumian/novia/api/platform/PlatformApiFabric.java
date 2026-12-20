package xyz.lumian.novia.api.platform;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import org.jetbrains.annotations.ApiStatus;
import xyz.lumian.noviaml.FabricInitContext;
import xyz.lumian.noviaml.mod.Entrypoint;
import xyz.lumian.noviaml.mod.IClientEntrypoint;
import xyz.lumian.noviaml.mod.IModEntrypoint;
import xyz.lumian.noviaml.mod.IMutualEntrypoint;
import xyz.lumian.noviaml.mod.IServerEntrypoint;

import java.util.EnumSet;
import java.util.List;



//**********************************************************************************************************************
@ApiStatus.Internal
public class PlatformApiFabric
    implements ModInitializer
{
    //******************************************************************************************************************
    public enum EntrypointType
    {
        MUTUAL("mutual", IMutualEntrypoint.class, Environment.CLIENT, Environment.SERVER),
        CLIENT("client", IClientEntrypoint.class, Environment.CLIENT),
        SERVER("server", IServerEntrypoint.class, Environment.SERVER),
        ;
        
        //**************************************************************************************************************
        public final String                          id;
        public final Class<? extends IModEntrypoint> clazz;
        
        //--------------------------------------------------------------------------------------------------------------
        private final EnumSet<Environment> environments;
        
        //**************************************************************************************************************
        EntrypointType(final String id, final Class<? extends IModEntrypoint> entrypointClass, final Environment...envs)
        {
            this.id           = ("novia:" + id);
            this.clazz        = entrypointClass;
            this.environments = EnumSet.copyOf(List.of(envs));
        }
        
        //==============================================================================================================
        public boolean forEnvironment(final Environment env) { return this.environments.contains(env); }
    }
    
    //******************************************************************************************************************
    @ApiStatus.Internal
    public static void initialiseMods(final EntrypointType type)
    {
        if (!type.forEnvironment(IPlatform.getInstance().getEnvironment()))
        {
            throw new IllegalStateException("tried entrypoint initialisation in wrong environment");
        }
        
        final var containers = FabricLoader.getInstance().getEntrypointContainers(type.id, type.clazz);
        
        for (final var container : containers)
        {
            final IModEntrypoint entrypoint = container.getEntrypoint();
            
            final Entrypoint ann    = entrypoint.getClass().getDeclaredAnnotation(Entrypoint.class);
            final String     mod_id = container.getProvider().getMetadata().getId();
            
            if (ann == null)
            {
                throw new IllegalStateException(
                    "tried to load entrypoint %s for mod '%s', but it is missing the Entrypoint annotation"
                        .formatted(entrypoint.getClass(), mod_id));
            }
            
            entrypoint.initialise(new FabricInitContext(mod_id));
        }
    }
    
    //******************************************************************************************************************
    @Override public void onInitialize() { PlatformApiFabric.initialiseMods(EntrypointType.MUTUAL); }
}
