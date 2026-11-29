package xyz.lumian.novia.api.config.registry.loader;

import com.mojang.datafixers.util.Pair;
import net.minecraft.resources.Identifier;
import xyz.lumian.novia.api.config.provider.IConfigProvider;
import xyz.lumian.novia.api.config.provider.StandaloneProvider;
import xyz.lumian.novia.api.config.registry.ConfigRegistry;

import java.util.*;
import java.util.function.BiConsumer;
import java.util.stream.Collectors;
import java.util.stream.Stream;



//**********************************************************************************************************************
public class ProviderList
{
    //******************************************************************************************************************
    /// Creates a new [ProviderList] that will discard any providers that do not match their environment.
    public static ProviderList lenient()  { return new ProviderList(false); }
    
    /// Creates a new [ProviderList] that will throw an exception when it encounters a mismatched environment.
    public static ProviderList explicit() { return new ProviderList(true); }
    
    //******************************************************************************************************************
    private final EnumMap<ConfigRegistry.Type, Map<Identifier, IConfigProvider<?>>> providers
        = new EnumMap<>(ConfigRegistry.Type.class);
    
    private final Map<Identifier, IConfigProvider<?>> byIdProvider = new HashMap<>();
    private final boolean                             explicit;
    
    private boolean frozen = false;
    
    //******************************************************************************************************************
    private ProviderList(final boolean explicit) { this.explicit = explicit; }
    
    //------------------------------------------------------------------------------------------------------------------
    public Optional<IConfigProvider<?>> get(final ConfigRegistry.Type type, final Identifier id)
    {
        return Optional.ofNullable(this.providers
            .getOrDefault(type, Map.of())
            .get(id));
    }
    
    public Map<ConfigRegistry.Type, List<IConfigProvider<?>>> getAll()
    {
        return this.providers.entrySet().stream()
            .collect(Collectors.toMap(Map.Entry::getKey, (e -> List.copyOf(e.getValue().values()))));
    }
    
    public Map<Identifier, IConfigProvider<?>> getProviderMap() { return Map.copyOf(this.byIdProvider); }
    
    public Stream<IConfigProvider<?>> stream(final ConfigRegistry.Type type)
    {
        return this.providers.getOrDefault(type, Map.of()).values().stream();
    }
    
    public Stream<Pair<ConfigRegistry.Type, IConfigProvider<?>>> streamAll()
    {
        return this.providers.entrySet().stream()
            .flatMap(e -> e.getValue().values().stream().map(provider -> Pair.of(e.getKey(), provider)));
    }
    
    public void forEach(final BiConsumer<ConfigRegistry.Type, IConfigProvider<?>> consumer)
    {
        this.providers.forEach((type, list) -> list.values().forEach(provider -> consumer.accept(type, provider)));
    }
    
    //==================================================================================================================
    public void freeze() { this.frozen = true; }
    
    //==================================================================================================================
    /// Adds a non-syncing provider that shall be available only on a client environment.
    /// @param provider The [IConfigProvider] to add
    /// @return `this`
    public <Container> ProviderList addClient(final IConfigProvider<Container> provider)
    {
        return this.addProvider(ConfigRegistry.Type.CLIENT, provider);
    }
    
    /// Adds a non-syncing provider that shall be available only on a server environment.
    /// @param provider The [IConfigProvider] to add
    /// @return `this`
    public <Container> ProviderList addServer(final IConfigProvider<Container> provider)
    {
        return this.addProvider(ConfigRegistry.Type.SERVER, provider);
    }
    
    /// Adds a syncing or non-syncing provider that shall be available on server and client environments.
    /// Do note that it is best NOT to use [StandaloneProvider] unless custom thread-safety measures are established.
    ///
    /// @param provider The [IConfigProvider] to add
    /// @return `this`
    public <Container> ProviderList addShared(final IConfigProvider<Container> provider)
    {
        return this.addProvider(ConfigRegistry.Type.SHARED, provider);
    }
    
    /// Adds a syncing or non-syncing provider that shall be available on the by `type` specified environment.
    ///
    /// Do note that if type is [ConfigRegistry.Type#SHARED], it is best NOT to use [StandaloneProvider] unless custom
    /// thread-safety measures are established.
    ///
    /// @param provider The [IConfigProvider] to add
    /// @return `this`
    public <Container> ProviderList addProvider(final ConfigRegistry.Type type,
                                                final IConfigProvider<Container> provider)
    {
        if (this.frozen)
        {
            throw new IllegalStateException("this provider list does not accept any more providers");
        }
        
        if (!ConfigRegistry.isProviderValidForEnvironment(type, provider))
        {
            if (this.explicit)
            {
                throw new IllegalStateException("mismatched environment, tried adding provider '%s' on %s"
                    .formatted(provider.getId(), type.name()));
            }
            
            return this;
        }
        
        final Identifier id = provider.getId();
        
        if (this.byIdProvider.putIfAbsent(id, provider) != null)
        {
            throw new IllegalArgumentException("%s provider '%s' was already registered"
                .formatted(type.name().toLowerCase(Locale.ROOT), provider.getId()));
        }
        
        this.providers
            .computeIfAbsent(type, (t -> new HashMap<>()))
            .put(provider.getId(), provider);
        
        return this;
    }
}
