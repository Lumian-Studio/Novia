package xyz.lumian.novia.api.config.registry.loader;

import com.google.common.collect.ImmutableMap;
import com.mojang.serialization.*;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;
import xyz.lumian.novia.api.config.provider.IConfigProvider;
import xyz.lumian.novia.api.core.serialisation.dynops.CodecSerialisationException;
import xyz.lumian.novia.api.core.util.RefUtils;

import java.awt.*;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.Stream;



//**********************************************************************************************************************
public interface IFileSet<Res>
    extends IConfigSink
{
    //******************************************************************************************************************
    class Multi
        implements IFileSet<List<Multi.ContainerData<?>>>
    {
        //**************************************************************************************************************
        public record ContainerData<Container>(
            String                     groupName,
            IConfigProvider<Container> provider,
            Container                  instance
        )
        {
            //**********************************************************************************************************
            public static <Container> Codec<ContainerData<Container>> createCodec(
                final String                     groupName,
                final IConfigProvider<Container> provider
            )
            {
                return provider.getSpec().createUnboundCodec()
                    .xmap((c -> new ContainerData<>(groupName, provider, c)), ContainerData::instance);
            }
            
            //**********************************************************************************************************
            public ContainerData(final String groupName, final IConfigProvider<Container> provider)
            {
                this(groupName, provider, provider.getManagedContainer());
            }
            
            //==========================================================================================================
            public void apply() { this.provider.readFrom(this.instance); }
        }
        
        private interface Encode<Container>
        {
            //**********************************************************************************************************
            static <Container> Encode<Container> create(final String name, final IConfigProvider<Container> provider)
            {
                final Codec<ContainerData<Container>> codec = ContainerData.createCodec(name, provider);
                return new Encode<>()
                {
                    @Override public Codec<ContainerData<Container>> codec() { return codec; }
                    
                    @Override
                    public <T, U> DataResult<T> encode(final DynamicOps<T> ops, final ContainerData<U> data)
                    {
                        //noinspection unchecked
                        return codec.encodeStart(ops, (ContainerData<Container>) data);
                    }
                };
            }
            
            //**********************************************************************************************************
            Codec<ContainerData<Container>> codec();
            <T, U> DataResult<T> encode(DynamicOps<T> ops, ContainerData<U> data);
        }
        
        //**************************************************************************************************************
        private static Codec<List<ContainerData<?>>> createDatasetCodec(final Map<String, IConfigProvider<?>> providers)
        {
            final Map<String, Encode<?>> codecs;
            {
                final ImmutableMap.Builder<String, Encode<?>> builder = ImmutableMap
                    .builderWithExpectedSize(providers.size());
                
                for (final var entry : providers.entrySet())
                {
                    builder.put(entry.getKey(), Encode.create(entry.getKey(), entry.getValue()));
                }
                
                codecs = builder.build();
            }
            
            return Codec.of(
                new Encoder<>()
                {
                    //**************************************************************************************************
                    @Override
                    public <T> DataResult<T> encode(final List<ContainerData<?>> input, final DynamicOps<T> ops,
                                                    final T prefix)
                    {
                        final RecordBuilder<T> builder = ops.mapBuilder();
                        
                        for (final var sub_input : input)
                        {
                            final Encode<?> codec = Objects.requireNonNull(codecs.get(sub_input.groupName));
                            builder.add(sub_input.groupName, codec.encode(ops, sub_input));
                        }
                        
                        return builder.build(prefix);
                    }
                },
                Codec
                    .dispatchedMap(
                        Codec.STRING,
                        (name -> Objects.requireNonNull(codecs.get(name)).codec()))
                    .map(map -> List.copyOf(map.values())));
        }
        
        private record CachedProvider<Container>(
            IConfigProvider<Container> provider,
            Supplier<Codec<Container>> codec
        )
        {
            //**********************************************************************************************************
            public CachedProvider(IConfigProvider<Container> provider)
            {
                this(provider, RefUtils.cachedSupplier(provider.getSpec()::createUnboundCodec));
            }
        }
        
        //**************************************************************************************************************
        private final String                              path;
        private final Map<String, CachedProvider<?>>      providers;
        private final Codec<List<Multi.ContainerData<?>>> codec;
        
        @Nullable
        private Object cached = null;
        
        @Nullable
        private DynamicOps<?> lastOps = null;
        
        //**************************************************************************************************************
        public Multi(final String path, final Map<String, IConfigProvider<?>> providers)
        {
            this.path      = path;
            this.providers = providers.entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, (e -> new CachedProvider<>(e.getValue()))));
            this.codec     = Multi.createDatasetCodec(providers);
        }
        
        //==============================================================================================================
        @Override public String                        path()  { return this.path; }
        @Override public Codec<List<ContainerData<?>>> codec() { return this.codec; }
        
        @Override
        public List<ContainerData<?>> createResult()
        {
            return this.providers.entrySet().stream()
                .<ContainerData<?>>map(e -> new ContainerData<>(e.getKey(), e.getValue().provider))
                .toList();
        }
        
        //==============================================================================================================
        @Override
        public Stream<IConfigProvider<?>> streamProviders()
        {
            return this.providers.values().stream().map(CachedProvider::provider);
        }
        
        //==============================================================================================================
        @Override public void applyResult(final List<ContainerData<?>> result) { result.forEach(ContainerData::apply); }
        
        //==============================================================================================================
        @Override
        public <T> T saveProvider(final Identifier id, final DynamicOps<T> ops)
            throws CodecSerialisationException
        {
            if (this.cached == null || this.lastOps != ops)
            {
                return this.saveAll(ops);
            }
            
            final Map.Entry<String, CachedProvider<?>> entry = this.providers.entrySet().stream()
                .filter(e -> e.getValue().provider().getId().equals(id))
                .findFirst()
                .orElseThrow();
            return this.modifyCache(entry.getKey(), entry.getValue(), ops);
        }
        
        @Override
        public <T> void loadProvider(final Identifier id, final T input, final DynamicOps<T> ops)
            throws CodecSerialisationException
        {
            if (this.cached == null || this.lastOps != ops)
            {
                this.loadAll(input, ops);
                return;
            }
            
            final Map.Entry<String, CachedProvider<?>> entry = this.providers.entrySet().stream()
                .filter(e -> e.getValue().provider().getId().equals(id))
                .findFirst()
                .orElseThrow();
            
            this.updateCachedProvider(entry.getKey(), entry.getValue(), input, ops);
            this.cached = input;
        }
        
        @Override
        public <T> T saveAll(final DynamicOps<T> ops)
            throws CodecSerialisationException
        {
            final T result = IFileSet.super.serialise(ops);
            
            this.cached  = result;
            this.lastOps = ops;
            
            return result;
        }
        
        @Override
        public <T> void loadAll(final T input, final DynamicOps<T> ops)
            throws CodecSerialisationException
        {
            this.cached  = IFileSet.super.deserialise(input, ops);
            this.lastOps = ops;
        }
        
        //--------------------------------------------------------------------------------------------------------------
        private <T, Container> T modifyCache(final String group, final CachedProvider<Container> provider,
                                             final DynamicOps<T> ops)
            throws CodecSerialisationException
        {
            final DataResult<T> result = provider.codec().get()
                .encodeStart(ops, provider.provider().getManagedContainer());
            
            if (result.isError())
            {
                throw new CodecSerialisationException(result);
            }
            
            //noinspection unchecked
            final T modified = ops.set(Objects.requireNonNull((T) this.cached), group, result.getOrThrow());
            this.cached = modified;
            
            return modified;
        }
        
        private <T, Container> void updateCachedProvider(final String group, final CachedProvider<Container> provider,
                                                         final T input, final DynamicOps<T> ops)
            throws CodecSerialisationException
        {
            final DataResult<Container> result = ops.get(input, group)
                .flatMap(input2 -> provider.codec().get().parse(ops, input2));
            
            if (result.isError())
            {
                throw new CodecSerialisationException(result);
            }
            
            provider.provider().readFrom(result.getOrThrow());
        }
    }
    
    record Single<Container>(
        String                     path,
        IConfigProvider<Container> provider,
        Codec<Container>           codec
    ) implements IFileSet<Container>
    {
        //**************************************************************************************************************
        public Single(final String path, final IConfigProvider<Container> provider)
        {
            this(path, provider, provider.getSpec().createUnboundCodec());
        }
        
        //==============================================================================================================
        @Override public Container createResult() { return this.provider.getManagedContainer(); }
        
        //==============================================================================================================
        @Override public Stream<IConfigProvider<?>> streamProviders() { return Stream.of(this.provider); }
        
        //==============================================================================================================
        @Override public void applyResult(final Container result) { this.provider.readFrom(result); }
        
        //==============================================================================================================
        @Override
        public <T> T saveProvider(final Identifier id, final DynamicOps<T> ops)
            throws CodecSerialisationException
        {
            return this.saveAll(ops);
        }
        
        @Override
        public <T> void loadProvider(final Identifier id, final T input, final DynamicOps<T> ops)
            throws CodecSerialisationException
        {
            this.loadAll(input, ops);
        }
    }
    
    //******************************************************************************************************************
    static IFileSet<?> optimisedFileSet(final String path, final Map<String, IConfigProvider<?>> providers)
    {
        if (providers.size() == 1)
        {
            final IConfigProvider<?> provider = providers.values().stream().findFirst().orElseThrow();
            return new IFileSet.Single<>(path, provider);
        }
        
        return new IFileSet.Multi(path, providers);
    }
    
    //******************************************************************************************************************
    String path();
    Codec<Res> codec();
    Res createResult();
    
    @Override default String getFilePath() { return this.path(); }
    
    //==================================================================================================================
    Stream<IConfigProvider<?>> streamProviders();
    
    //==================================================================================================================
    void applyResult(Res result);
    
    //==================================================================================================================
    @Override
    default <T> void loadAll(final T input, final DynamicOps<T> ops)
        throws CodecSerialisationException
    {
        this.deserialise(input, ops);
    }
    
    @Override
    default <T> T saveAll(final DynamicOps<T> ops)
        throws CodecSerialisationException
    {
        return this.serialise(ops);
    }
    
    //==================================================================================================================
    private <T> T serialise(final DynamicOps<T> ops)
        throws CodecSerialisationException
    {
        final DataResult<T> input = this.codec().encodeStart(ops, this.createResult());
        
        if (input.isError())
        {
            throw new CodecSerialisationException(input);
        }
        
        return input.getOrThrow();
    }
    
    private <T> T deserialise(final T input, final DynamicOps<T> ops)
        throws CodecSerialisationException
    {
        final DataResult<Res> result = this.codec().parse(ops, input);
        
        if (result.isError())
        {
            throw new CodecSerialisationException(result);
        }
        else
        {
            this.applyResult(result.getOrThrow());
        }
        
        return input;
    }
}
