package xyz.lumian.novia.api.platform.registry;

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderOwner;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.jetbrains.annotations.ApiStatus;
import org.jspecify.annotations.Nullable;
import xyz.lumian.novia.vinyl.api.PlatformTarget;
import xyz.lumian.novia.vinyl.api.PointType;
import xyz.lumian.noviaml.InitContext;
import xyz.lumian.noviaml.plugin.ISimpleMLProvider;

import java.util.Collection;
import java.util.stream.Stream;



//**********************************************************************************************************************
@ApiStatus.Internal
public class FabricRegistryHooks
{
    //******************************************************************************************************************
    private static class ModHolderImpl<T>
        extends ModHolder<T>
        implements ISimpleMLProvider<T>
    {
        //**************************************************************************************************************
        private final Holder.Reference<T> ref;
        
        //**************************************************************************************************************
        protected ModHolderImpl(final Holder.Reference<T> reference, final ResourceKey<T> key)
        {
            super(key);
            this.ref = reference;
        }
        
        //==============================================================================================================
        @Override public @Nullable T getOrNull() { return (this.ref.isBound() ? this.ref.value() : null); }
        @Override public T value() { return this.ref.value(); }
        
        //==============================================================================================================
        @Override public Stream<TagKey<T>> tags()       { return this.ref.tags(); }
        @Override public DataComponentMap  components() { return this.ref.components(); }
        
        //==============================================================================================================
        @Override public boolean isBound()            { return this.ref.isBound(); }
        @Override public boolean areComponentsBound() { return this.ref.areComponentsBound(); }
        
        //==============================================================================================================
        @Override public Reference<T> reference() { return this.ref; }
        
        //==============================================================================================================
        @Override public boolean is(final TagKey<T> tag) { return this.ref.is(tag); }
        
        @Override
        public boolean canSerializeIn(final HolderOwner<T> registry)
        {
            return this.ref.canSerializeIn(registry);
        }
    }
    
    //******************************************************************************************************************
    @PlatformTarget(PointType.EXEC)
    public static ModRegister createModRegister(final InitContext context)
    {
        return new ModRegister()
        {
            @Nullable ResourceKey<? extends Registry<?>> last_key      = null;
            @Nullable Registry<?>                        last_registry = null;
            
            @Override
            public <T, U extends T> ModHolder<U> register(
                final ResourceKey<? extends Registry<T>> registryKey,
                final ResourceKey<T>                     key,
                final ObjectFactory<T, U>                objectFactory
            )
            {
                if (this.last_key != registryKey)
                {
                    this.last_registry = BuiltInRegistries.REGISTRY.get(registryKey.identifier()).orElseThrow().value();
                    this.last_key      = registryKey;
                }
                
                @SuppressWarnings("unchecked")
                final Holder.Reference<T> ref = Registry.registerForHolder((Registry<T>) this.last_registry, key,
                                                                           objectFactory.create(key));
                //noinspection unchecked
                return (ModHolder<U>) new ModHolderImpl<>(ref, key);
            }
        };
    }
    
    @PlatformTarget(PointType.EXEC)
    public static <T extends BlockEntity> BlockEntityType<T> createBlockEntity(
        Collection<? extends Block>        blocks,
        NoviaBlockEntityBuilder.Factory<T> factory,
        boolean                            onlyOpCanSendNbt
    )
    {
        return FabricBlockEntityTypeBuilder.create(factory::create)
            .addBlocks(blocks)
            .canPotentiallyExecuteCommands(onlyOpCanSendNbt)
            .build();
    }
}
