package xyz.lumian.novia.api.platform.registry;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.RegisterEvent;
import org.jetbrains.annotations.ApiStatus;
import org.jspecify.annotations.Nullable;
import xyz.lumian.novia.vinyl.api.PlatformTarget;
import xyz.lumian.novia.vinyl.api.PointType;
import xyz.lumian.noviaml.InitContext;
import xyz.lumian.noviaml.NeoForgeInitContext;
import xyz.lumian.noviaml.plugin.ISimpleMLProvider;

import java.util.*;



//**********************************************************************************************************************
@ApiStatus.Internal
public final class NeoForgeRegistryHooks
{
    //******************************************************************************************************************
    private static abstract class ModHolderImpl<T>
        extends ModHolder<T>
        implements ISimpleMLProvider<T>
    {
        //**************************************************************************************************************
        private Holder.@Nullable Reference<T> ref = null;
        
        //**************************************************************************************************************
        protected ModHolderImpl(final ResourceKey<T> key) { super(key); }
        
        //==============================================================================================================
        @Override
        @Nullable
        public T getOrNull()
        {
            final Holder<T> holder = this.reference();
            return (holder != null && holder.isBound() ? holder.value() : null);
        }
        
        @Override public @Nullable Reference<T> reference() { return this.ref; }
        
        //==============================================================================================================
        abstract Reference<T> createRegistryEntry(final Registry<T> registry, final ResourceKey<T> key);
        
        //==============================================================================================================
        @SuppressWarnings("unchecked")
        void bindToRegistry(final Registry<?> registry)
        {
            this.ref = this.createRegistryEntry((Registry<T>) registry, this.key);
        }
    }
    
    private static class ModRegisterImpl
        implements ModRegister
    {
        //**************************************************************************************************************
        @Nullable Map<ResourceKey<? extends Registry<?>>, List<ModHolderImpl<?>>> holders = new IdentityHashMap<>();
        
        private @Nullable ResourceKey<? extends Registry<?>> lastRegistry = null;
        private @Nullable List<ModHolderImpl<?>>             lastEntries  = null;
        private boolean                                      frozen       = false;
        
        //**************************************************************************************************************
        @Override public <T, U extends T> ModHolder<U> register(
            final ResourceKey<? extends Registry<T>> registryKey,
            final ResourceKey<T>                     key,
            final ObjectFactory<T, U>                objectFactory
        )
        {
            if (this.frozen)
            {
                throw new IllegalStateException("mod register has already been frozen");
            }
            
            if (registryKey != this.lastRegistry)
            {
                this.lastEntries  = Objects.requireNonNull(this.holders)
                    .computeIfAbsent(registryKey, (k -> new ArrayList<>()));
                this.lastRegistry = registryKey;
            }
            
            final ModHolderImpl<T> mod_holder = new ModHolderImpl<>(key)
            {
                @Override
                protected Reference<T> createRegistryEntry(final Registry<T> registry, final ResourceKey<T> key)
                {
                    return Registry.registerForHolder(registry, key, objectFactory.create(key));
                }
            };
            
            assert (this.lastEntries != null);
            this.lastEntries.add(mod_holder);
            
            //noinspection unchecked
            return (ModHolder<U>) mod_holder;
        }
        
        public void freeze() { this.frozen = true; }
        
        public void clean()
        {
            this.holders      = null;
            this.lastRegistry = null;
            this.lastEntries  = null;
        }
    }
    
    //******************************************************************************************************************
    @PlatformTarget(PointType.EXEC)
    public static ModRegister createModRegister(final InitContext context)
    {
        final ModRegisterImpl register = new ModRegisterImpl();
        
        final Map<ResourceKey<? extends Registry<?>>, List<ModHolderImpl<?>>> holders = register.holders;
        assert (holders != null);
        
        ((NeoForgeInitContext) context).modEventBus().addListener(RegisterEvent.class, (e ->
        {
            register.freeze();
            
            if (holders.isEmpty())
            {
                register.clean();
                return;
            }
            
            final List<ModHolderImpl<?>> holder_list = holders.remove(e.getRegistryKey());
            
            if (holder_list != null)
            {
                holder_list.forEach(holder -> holder.bindToRegistry(e.getRegistry()));
            }
        }));
        
        return register;
    }
    
    @PlatformTarget(PointType.EXEC)
    public static <T extends BlockEntity> BlockEntityType<T> createBlockEntity(
        final Collection<? extends Block>        blocks,
        final NoviaBlockEntityBuilder.Factory<T> factory,
        final boolean                            onlyOpCanSendNbt
    )
    {
        return new BlockEntityType<>(factory::create, onlyOpCanSendNbt, blocks.toArray(Block[]::new));
    }
}
