/**
           .-----------------. .----------------.  .----------------.  .----------------.  .----------------.
          | .--------------. || .--------------. || .--------------. || .--------------. || .--------------. |
          | | ____  _____  | || |     ____     | || | ____   ____  | || |     _____    | || |      __      | |
          | ||_   \|_   _| | || |   .'    `.   | || ||_  _| |_  _| | || |    |_   _|   | || |     /  \     | |
          | |  |   \ | |   | || |  /  .--.  \  | || |  \ \   / /   | || |      | |     | || |    / /\ \    | |
          | |  | |\ \| |   | || |  | |    | |  | || |   \ \ / /    | || |      | |     | || |   / ____ \   | |
          | | _| |_\   |_  | || |  \  `--'  /  | || |    \ ' /     | || |     _| |_    | || | _/ /    \ \_ | |
          | ||_____|\____| | || |   `.____.'   | || |     \_/      | || |    |_____|   | || ||____|  |____|| |
          | |              | || |              | || |              | || |              | || |              | |
          | '--------------' || '--------------' || '--------------' || '--------------' || '--------------' |
           '----------------'  '----------------'  '----------------'  '----------------'  '----------------'

    MIT License

    Copyright (c) 2025 Lumian Studio

    Permission is hereby granted, free of charge, to any person obtaining a copy
    of this software and associated documentation files (the "Software"), to deal
    in the Software without restriction, including without limitation the rights
    to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
    copies of the Software, and to permit persons to whom the Software is
    furnished to do so, subject to the following conditions:

    The above copyright notice and this permission notice shall be included in all
    copies or substantial portions of the Software.

    THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
    IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
    FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
    AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
    LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
    OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
    SOFTWARE.
 */
package xyz.lumian.novia.api.config.registry;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;

import java.util.function.Consumer;
import java.util.function.Function;

import com.mojang.serialization.DynamicOps;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.Identifier;
import xyz.lumian.novia.api.config.PropertyId;
import xyz.lumian.novia.api.config.provider.IConfigProvider;
import xyz.lumian.novia.api.config.registry.loader.*;
import xyz.lumian.novia.api.config.spec.ConfigSpec;
import xyz.lumian.novia.api.config.spec.PropertySpec;
import xyz.lumian.novia.api.core.Novia;
import xyz.lumian.novia.api.config.provider.StandaloneProvider;
import xyz.lumian.novia.api.core.event.IEvent;
import xyz.lumian.novia.api.core.util.RefUtils;

import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;



//**********************************************************************************************************************
/// The ConfigRegistry is the central registry for the Novia configuration API.
public final class ConfigRegistry
{
    //******************************************************************************************************************
    /// Specifies the type of config a provider represents.
    public enum Type
    {
        /// Specifies that a provider shall only be available on the client.
        CLIENT,
        
        /// Specifies that a provider shall only be available on the server.
        SERVER,
        
        /// Specifies that a provider shall be available on both the client and the server.
        SHARED,
        ;
    }
    
    @FunctionalInterface
    public interface RegisterHandler
    {
        void handle(ConfigRegistry registry, IConfigProvider<?> provider);
    }
    
    @FunctionalInterface
    public interface RegistryFrozenHandler
    {
        void handle(ConfigRegistry registry);
    }
    
    //******************************************************************************************************************
    public static final Function<Identifier, String> DEFAULT_ID_TO_FILE_MAPPER
        = (id -> (id.getNamespace() + '/' + id.getPath()));
    
    //******************************************************************************************************************
    /// Looks up a [ConfigSpec] by its ID and returns it.
    /// @param specId The ID of the config specification
    /// @return The config specification or null if not found
    public static Optional<ConfigSpec<?>> getSpec(final Identifier specId) { return ConfigSpec.findSpec(specId); }
    
    //******************************************************************************************************************
    /// Triggered whenever a new provider has successfully been registered.
    public final IEvent<RegisterHandler> providerRegisteredEvent = IEvent.createConcurrent(
        handlers -> ((registry, provider) -> handlers.forEach(handler -> handler.handle(registry, provider))));
    
    /// Triggered whenever the config registry has been frozen and as such allows no more registrations of further
    /// providers.
    public final IEvent<RegistryFrozenHandler> configFrozenEvent = IEvent.createConcurrent(
        handlers -> (registry -> handlers.forEach(handler -> handler.handle(registry))));
    
    //==================================================================================================================
    private final List<SinkContext<?>>                  sinks               = new ArrayList<>();
    private final Map<String, List<IConfigProvider<?>>> namespace2providers = new HashMap<>();
    private final Map<Identifier, SinkContext<?>>       id2sink             = new HashMap<>();
    private final Set<String>                           fileSet             = new HashSet<>();
    private final Map<Identifier, IConfigProvider<?>>   id2provider
        = new TreeMap<>(Comparator.comparing(Identifier::toString));
    
    private volatile boolean frozen = false;
    
    //******************************************************************************************************************
    public static boolean isProviderValidForEnvironment(final Type type, final IConfigProvider<?> provider)
    {
        if (type != ConfigRegistry.Type.SHARED)
        {
            if (type != Novia.getIfEnv(ConfigRegistry.Type.CLIENT, ConfigRegistry.Type.SERVER))
            {
                return false;
            }
            
            if (provider.isSynced() && FabricLoader.getInstance().isDevelopmentEnvironment())
            {
                Novia.LOGGER.warn("provider '{}' has synchronised properties but was added as a {} provider",
                   provider.getId(), type.name().toLowerCase(Locale.ROOT));
            }
        }
        
        return true;
    }
    
    //******************************************************************************************************************
    /// Gets a configuration provider by its ID.
    /// @param id The configuration ID
    /// @return The provider or null if none was registered for that ID
    public Optional<IConfigProvider<?>> getProvider(final Identifier id)
    {
        return Optional.ofNullable(this.id2provider.get(id));
    }
    
    /// Gets the path of the file registered for the provider with the given id. The file is relative to the Minecraft
    /// configuration directory and omits the file extension.
    /// @param id The id of the provider to lookup
    /// @return An optional containing the file path, or empty if no provider was registered for that ID
    public Optional<String> getRelativePathForProvider(final Identifier id)
    {
        return this.findSinkForProvider(id).map(ctx -> ctx.sink().getFilePath());
    }
    
    /// Finds a [PropertySpec] for the given property id.
    /// @param id The [PropertyId] to search for
    public Optional<PropertySpec<?, ?>> findProperty(final PropertyId id)
    {
        return this
            .getProvider(id.providerId())
            .map(prov -> prov.getSpec().flatPropertySpecs().get(id.pointer()));
    }
    
    public Optional<SinkContext<?>> findSinkForProvider(final Identifier providerId)
    {
        return Optional.ofNullable(this.id2sink.get(providerId));
    }
    
    public Codec<IConfigProvider<?>> providerCodec()
    {
        return Identifier.CODEC.comapFlatMap(
            (id -> this.getProvider(id)
                .map(DataResult::success)
                .orElseGet(() -> DataResult.error(() -> "No provider for id '" + id + "' found"))),
            IConfigProvider::getId);
    }
    
    public Codec<Pair<IConfigProvider<?>, PropertySpec<?, ?>>> propertyCodec()
    {
        return PropertyId.CODEC.comapFlatMap(
            (id -> this.getProvider(id.providerId())
                .<Pair<IConfigProvider<?>, PropertySpec<?, ?>>>flatMap(provider
                    -> provider.getSpec().findProperty(id.pointer()).map(spec -> Pair.of(provider, spec)))
                .map(DataResult::success)
                .orElseGet(() -> DataResult.error(() -> "no provider or property found for id '" + id + "'"))),
            (p -> new PropertyId(p.getFirst().getId(), p.getSecond().pointer())));
    }
    
    /// {@return a set of identifiers for each registered provider}
    public Set<Identifier> identifiers() { return Set.copyOf(this.id2provider.keySet()); }
    
    /// Gets a map with each element being a list of providers that share the same namespace mapped to that namespace.
    /// @return The namespaced map
    public Map<String, List<IConfigProvider<?>>> namespaced() { return Map.copyOf(this.namespace2providers); }
    
    /// {@return a set containing all registered providers}
    public Set<IConfigProvider<?>> providers() { return Set.copyOf(this.id2provider.values()); }
    
    /// {@return a set of identifiers mapped to their registered providers}
    public Set<Map.Entry<Identifier, IConfigProvider<?>>> entries() { return Set.copyOf(this.id2provider.entrySet()); }
    
    public Stream<SinkContext<?>> streamSinks() { return this.sinks.stream(); }
    
    //==================================================================================================================
    /// Determines whether this registry contains any providers.
    /// @return True if there is at least one provider
    public boolean isEmpty() { return this.id2provider.isEmpty(); }
    
    /// Gets whether this registry had already been frozen and does not allow new entries to be made.
    /// @return `true` if the registry had already been frozen
    public boolean isFrozen() { return this.frozen; }
    
    /// Returns the number of providers in this registry.
    /// @return The number of providers
    public int size() { return this.id2provider.size(); }
    
    /// Determines whether this registry contains a provider with that ID.
    /// @param id The ID to search
    /// @return True if there is a provider by that ID
    public boolean contains(final Identifier id)
    {
        Objects.requireNonNull(id, "id must not be null");
        return this.id2provider.containsKey(id);
    }
    
    //==================================================================================================================
    /// Registers a single provider with the given file destination.
    ///
    /// Do note that if type is [Type#SHARED], it is best NOT to use [StandaloneProvider] unless custom thread-safety
    /// measures are established.
    ///
    /// @param type          The [Type] of the configuration
    /// @param provider      The [IConfigProvider] to register
    /// @param ops           The [DynamicOps] instance used to encode/decode the provider
    /// @param pathConverter The path generator for the provider; the path is relative to the Minecraft `config`
    ///                      directory and should not suffix a file extension
    public void registerProvider(final Type type, final IConfigProvider<?> provider, final DynamicOps<?> ops,
                                 final Function<Identifier, String> pathConverter)
    {
        if (!ConfigRegistry.isProviderValidForEnvironment(type, provider))
        {
            return;
        }
        
        final Identifier id = provider.getId();
        
        if (this.id2provider.containsKey(id))
        {
            throw new ConfigRegistryException("configuration registry has provider with id '" + id
                                                  + "' already registered");
        }
        
        final String file_path = pathConverter.apply(id);
        
        if (!this.fileSet.add(file_path))
        {
            throw new ConfigRegistryException(
                "destination file '%s' for provider '%s' was already registered for a different provider"
                    .formatted(file_path, id));
        }
        
        final SinkContext<?> sink = new SinkContext<>(
            new IFileSet.Single<>(file_path, provider),
            ops);
        this.id2sink.put(id, sink);
        this.sinks.add(sink);
        
        this.id2provider.put(id, provider);
        this.namespace2providers
            .computeIfAbsent(id.getNamespace(), (k -> new ArrayList<>()))
            .add(provider);
        
        this.providerRegisteredEvent.getInvoker().handle(this, provider);
    }
    
    /// Registers a single provider with the provider's ID as file location.
    ///
    /// Do note that if type is [Type#SHARED], it is best NOT to use [StandaloneProvider] unless custom thread-safety
    /// measures are established.
    ///
    /// @param type     The [Type] of the configuration
    /// @param provider The [IConfigProvider] to register
    /// @param ops      The [DynamicOps] instance used to encode/decode the provider
    public void registerProvider(final Type type, final IConfigProvider<?> provider, final DynamicOps<?> ops)
    {
        this.registerProvider(type, provider, ops, ConfigRegistry.DEFAULT_ID_TO_FILE_MAPPER);
    }
    
    /// Registers all providers from the list with the given file destinations.
    /// @param providers     The list of providers to register
    /// @param ops           The [DynamicOps] instance used to encode/decode the providers
    /// @param pathConverter The path generator for the provider; the path is relative to the Minecraft `config`
    ///                      directory and should not suffix a file extension
    public void registerAllProviders(final ProviderList providers, final DynamicOps<?> ops,
                                     final Function<Identifier, String> pathConverter)
    {
        this.registerAllProviders_impl(providers, (provider ->
        {
            final Identifier id        = provider.getId();
            final String     file_path = pathConverter.apply(id);
            
            final SinkContext<?> sink = new SinkContext<>(
                new IFileSet.Single<>(file_path, provider),
                ops);
            this.id2sink.put(id, sink);
            this.sinks.add(sink);
        }));
    }
    
    /// Registers all providers from the list with the providers IDs as their file locations.
    /// @param providers The list of providers to register
    /// @param ops       The [DynamicOps] instance used to encode/decode the providers
    public void registerAllProviders(final ProviderList providers, final DynamicOps<?> ops)
    {
        this.registerAllProviders(providers, ops, ConfigRegistry.DEFAULT_ID_TO_FILE_MAPPER);
    }
    
    /// Registers a complex configuration layout that may group providers into the same file if so desired.
    /// @param providers The list of providers to register
    /// @param ops       The [DynamicOps] instance used to encode/decode the providers
    /// @param layout    The [IConfigLayout] factory describing the file sets for all the providers
    public void registerLayout(final ProviderList providers, final DynamicOps<?> ops, final IConfigLayout layout)
    {
        this.registerAllProviders_impl(providers, RefUtils.emptyConsumer());
        
        final List<? extends IConfigSink> sinks = layout.create(providers);
        
        for (final var sink : sinks)
        {
            final String path = sink.getFilePath();
            
            if (!this.fileSet.add(path))
            {
                throw new ConfigRegistryException("destination file '" + path
                                                      + "' was already registered for a different provider");
            }
            
            final SinkContext<?> sink_ctx = new SinkContext<>(sink, ops);
            this.id2sink.putAll(sink.streamProviders()
                .collect(Collectors.toMap(IConfigProvider::getId, (e -> sink_ctx))));
            this.sinks.add(sink_ctx);
        }
    }
    
    //------------------------------------------------------------------------------------------------------------------
    private void registerAllProviders_impl(final ProviderList providers, final Consumer<IConfigProvider<?>> applicator)
    {
        providers.freeze();
        
        List<IConfigProvider<?>> ns_providers   = null;
        String                   last_namespace = "";
        
        for (final var provider : providers.getProviderMap().values())
        {
            final Identifier id = provider.getId();
            
            if (this.id2provider.containsKey(id))
            {
                throw new ConfigRegistryException("configuration registry has provider with id '" + id
                                                      + "' already registered");
            }
            
            applicator.accept(provider);
            
            this.id2provider.put(id, provider);
            
            if (!id.getNamespace().equals(last_namespace))
            {
                last_namespace = id.getNamespace();
                ns_providers   = this.namespace2providers.computeIfAbsent(last_namespace, (k -> new ArrayList<>()));
            }
            
            Objects.requireNonNull(ns_providers).add(provider);
            this.providerRegisteredEvent.getInvoker().handle(this, provider);
        }
    }
    
    //==================================================================================================================
    /// Freezes the registry.
    /// @return The collection of provider entries in this registry
    public void freeze()
    {
        if (this.frozen)
        {
            throw new ConfigRegistryException("The configuration registry has already been frozen");
        }
        
        this.frozen = true;
        this.configFrozenEvent.getInvoker().handle(this);
    }
}
