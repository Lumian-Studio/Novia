package xyz.lumian.novia.api.platform.registry;

import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;

import java.util.function.*;



//**********************************************************************************************************************
public interface ModRegister
{
    //******************************************************************************************************************
    @FunctionalInterface
    interface ObjectFactory<T, U extends T>
    {
        U create(ResourceKey<T> key);
    }
    
    //******************************************************************************************************************
    <T, U extends T> ModHolder<U> register(ResourceKey<? extends Registry<T>> registryKey,
                                           ResourceKey<T> key,
                                           ObjectFactory<T, U> objectFactory);
    
    //==================================================================================================================
    default <T, U extends T> ModHolder<U> register(final ResourceKey<? extends Registry<T>> registryKey,
                                                   final Identifier id, final ObjectFactory<T, U> factory)
    {
        return this.register(registryKey, ResourceKey.create(registryKey, id), factory);
    }
    
    //==================================================================================================================
    default <T extends Block> ModHolder<T> registerBlock(final Identifier                             id,
                                                         final Function<BlockBehaviour.Properties, T> generator,
                                                         final BlockBehaviour.Properties              props)
    {
        return this.register(Registries.BLOCK, id, (k -> generator.apply(props.setId(k))));
    }
    
    default <T extends Block> ModHolder<T> registerBlock(final Identifier                             id,
                                                         final Function<BlockBehaviour.Properties, T> generator)
    {
        return this.registerBlock(id, generator, BlockBehaviour.Properties.of());
    }
    
    default ModHolder<Block> registerSimpleBlock(final Identifier id, final BlockBehaviour.Properties props)
    {
        return this.registerBlock(id, Block::new, props);
    }
    
    default ModHolder<Block> registerSimpleBlock(final Identifier id)
    {
        return this.registerBlock(id, Block::new);
    }
    
    //==================================================================================================================
    default <T extends Item> ModHolder<T> registerItem(final Identifier                   id,
                                                       final Function<Item.Properties, T> generator,
                                                       final Item.Properties              props)
    {
        return this.register(Registries.ITEM, id, (k -> generator.apply(props.setId(k))));
    }
    
    default <T extends Item> ModHolder<T> registerItem(final Identifier                   id,
                                                       final Function<Item.Properties, T> generator)
    {
        return this.registerItem(id, generator, new Item.Properties());
    }
    
    default ModHolder<Item> registerSimpleItem(final Identifier id, final Item.Properties props)
    {
        return this.registerItem(id, Item::new, props);
    }
    
    default ModHolder<Item> registerSimpleItem(final Identifier id) { return this.registerItem(id, Item::new); }
    
    //==================================================================================================================
    default <T extends BlockItem> ModHolder<T> registerBlockItem(
        final ModHolder<? extends Block>            block,
        final BiFunction<Block, Item.Properties, T> itemFactory,
        final Item.Properties                       properties
    )
    {
        return this.registerItem(
            block.unwrapKey().orElseThrow().identifier(),
            (p -> itemFactory.apply(block.value(), p
                .useBlockDescriptionPrefix()
                .requiredFeatures(block.value().requiredFeatures()))),
            properties);
    }
    
    default <T extends BlockItem> ModHolder<T> registerBlockItem(
        final ModHolder<? extends Block>            block,
        final BiFunction<Block, Item.Properties, T> itemFactory
    )
    {
        return this.registerBlockItem(block, itemFactory, new Item.Properties());
    }
    
    default ModHolder<BlockItem> registerBlockItem(final ModHolder<? extends Block>     block,
                                                   final UnaryOperator<Item.Properties> propertiesFunction)
    {
        return this.registerBlockItem(block, ((b, p) -> new BlockItem(b, propertiesFunction.apply(p))));
    }
    
    default ModHolder<BlockItem> registerBlockItem(final ModHolder<? extends Block> block,
                                                   final Item.Properties            properties)
    {
        return this.registerBlockItem(block, BlockItem::new, properties);
    }
    
    default ModHolder<BlockItem> registerBlockItem(final ModHolder<? extends Block> block)
    {
        return this.registerBlockItem(block, BlockItem::new);
    }
    
    default ModHolder<SpawnEggItem> registerSpawnEgg(final ModHolder<EntityType<?>> type)
    {
        return this.registerItem(
            type.unwrapKey().orElseThrow().identifier().withSuffix("_spawn_egg"),
            (p -> new SpawnEggItem(p.spawnEgg(type.value()))));
    }
    
    //==================================================================================================================
    default ModHolder<CreativeModeTab> registerCreativeTab(final Identifier                        id,
                                                           final Supplier<CreativeModeTab.Builder> builderSupplier,
                                                           final Consumer<Consumer<ItemLike>>      items)
    {
        return this.register(Registries.CREATIVE_MODE_TAB, id, (k -> builderSupplier.get()
            .displayItems((pars, out) -> items.accept(out::accept))
            .build()));
    }
    
    default <T> ModHolder<DataComponentType<T>> registerDataComponentType(
        final Identifier                             id,
        final UnaryOperator<DataComponentType.Builder<T>> builderSupplier
    )
    {
        return this.register(Registries.DATA_COMPONENT_TYPE, id, (k -> builderSupplier
            .apply(DataComponentType.builder())
            .build()));
    }
    
    default <T extends Entity> ModHolder<EntityType<T>> registerEntityType(
        final Identifier                      id,
        final Supplier<EntityType.Builder<T>> builderSupplier
    )
    {
        return this.register(Registries.ENTITY_TYPE, id, (k -> builderSupplier.get().build(k)));
    }
    
    default <T extends BlockEntity> ModHolder<BlockEntityType<T>> registerBlockEntity(
        final Identifier                 id,
        final NoviaBlockEntityBuilder<T> builder
    )
    {
        return this.register(Registries.BLOCK_ENTITY_TYPE, id, (k -> builder.build()));
    }
}
