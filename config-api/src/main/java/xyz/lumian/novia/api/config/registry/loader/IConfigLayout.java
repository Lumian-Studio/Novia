package xyz.lumian.novia.api.config.registry.loader;

import net.minecraft.resources.Identifier;
import xyz.lumian.novia.api.config.provider.IConfigProvider;
import xyz.lumian.novia.api.config.registry.ConfigRegistry;

import java.util.*;



//**********************************************************************************************************************
@FunctionalInterface
public interface IConfigLayout
{
    //******************************************************************************************************************
    @FunctionalInterface
    interface GroupResolver
    {
        //**************************************************************************************************************
        String resolve(Identifier providerId);
    }
    
    @FunctionalInterface
    interface FilenameStrategy
    {
        //**************************************************************************************************************
        String resolve(Identifier providerId);
    }
    
    @FunctionalInterface
    interface TypedFilenameStrategy
    {
        //**************************************************************************************************************
        String resolve(ConfigRegistry.Type type);
    }
    
    /// A configuration layout that splits the configurations by their types (server, client or shared) inspired
    /// by Minecraft Forge.
    /// @param resolver         The group name resolver, which defines the keys that each provider in a single file gets
    ///                         associated with
    /// @param filenameStrategy The [TypedFilenameStrategy] that resolves the paths of the configuration files
    record Biased(
        GroupResolver         resolver,
        TypedFilenameStrategy filenameStrategy
    ) implements IConfigLayout
    {
        //**************************************************************************************************************
        public static TypedFilenameStrategy uniform(final String modId, final String subfolder)
        {
            final StringBuffer name_buffer = new StringBuffer(16);
            
            if (!subfolder.isBlank())
            {
                name_buffer.append(subfolder).append('/');
            }
            
            name_buffer.append(modId).append('.');
            
            return (type -> name_buffer + type.name().toLowerCase(Locale.ROOT));
        }
        
        //**************************************************************************************************************
        public Biased(final GroupResolver resolver, final String modId, final String subfolder)
        {
            this(resolver, Biased.uniform(modId, subfolder));
        }
        
        public Biased(final GroupResolver resolver, final String modId) { this(resolver, Biased.uniform(modId, "")); }
        
        public Biased(final String modId, final String subfolder)
        {
            this(Identifier::getPath, Biased.uniform(modId, subfolder));
        }
        
        public Biased(final String modId) { this(Identifier::getPath, Biased.uniform(modId, "")); }
        
        //==============================================================================================================
        @Override
        public List<? extends IConfigSink> create(final ProviderList providers)
        {
            return providers.getAll().entrySet().stream()
                .map(entry ->
                {
                    final Map<String, IConfigProvider<?>> groups = new HashMap<>();
                    
                    for (final var provider : entry.getValue())
                    {
                        final String             group_name = this.resolver.resolve(provider.getId());
                        final IConfigProvider<?> prev       = groups.get(group_name);
                        
                        if (prev != null)
                        {
                            throw new IllegalStateException(
                                "group resolver has produced duplicate name '%s' for providers '%s' and '%s'"
                                    .formatted(group_name, prev.getId(), provider.getId()));
                        }
                        
                        groups.put(group_name, provider);
                    }
                    
                    return IFileSet.optimisedFileSet(this.filenameStrategy.resolve(entry.getKey()), groups);
                })
                .toList();
        }
    }
    
    /// A configuration layout that puts all configurations into one singular monolithic file.
    /// @param resolver The group name resolver, which defines the keys that each provider in a single file gets
    ///                 associated with
    /// @param path     The relative path of the file (starting in the Minecraft config dir)
    record Monolithic(
        GroupResolver resolver,
        String        path
    ) implements IConfigLayout
    {
        //**************************************************************************************************************
        @Override
        public List<? extends IConfigSink> create(final ProviderList providers)
        {
            final Map<String, IConfigProvider<?>> groups = new HashMap<>();
            providers.streamAll().forEach(p ->
            {
                final IConfigProvider<?> provider   = p.getSecond();
                final String             group_name = this.resolver.resolve(provider.getId());
                final IConfigProvider<?> prev       = groups.get(group_name);
                
                if (prev != null)
                {
                    throw new IllegalStateException(
                        "group resolver has produced duplicate name '%s' for providers '%s' and '%s'"
                            .formatted(group_name, prev.getId(), provider.getId()));
                }
                
                groups.put(group_name, provider);
            });
            
            return List.of(IFileSet.optimisedFileSet(this.path, groups));
        }
    }
    
    /// A configuration layout that puts each single provider into their own file.
    /// @param filenameStrategy The [FilenameStrategy] that resolves the paths of the configuration files
    record Individual(FilenameStrategy filenameStrategy)
        implements IConfigLayout
    {
        //**************************************************************************************************************
        /// Creates a default file name strategy where each provider will have its ID as the path.
        /// (e.g. mymod:config/path/file -> "&lt;instance&gt;/config/mymod/config/path/file.ext")
        public Individual() { this(id -> (id.getNamespace() + '/' + id.getPath())); }
        
        //**************************************************************************************************************
        @Override
        public List<? extends IConfigSink> create(final ProviderList providers)
        {
            return providers.streamAll()
                .map(e -> new IFileSet.Single<>(this.filenameStrategy.resolve(e.getSecond().getId()), e.getSecond()))
                .toList();
        }
    }
    
    //******************************************************************************************************************
    List<? extends IConfigSink> create(ProviderList providers);
}
