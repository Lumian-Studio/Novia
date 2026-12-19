package xyz.lumian.novia.api.platform.registry;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import xyz.lumian.novia.vinyl.api.PlatformPoint;

import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;



//**********************************************************************************************************************
public class NoviaBlockEntityBuilder<T extends BlockEntity>
{
    //******************************************************************************************************************
    @PlatformPoint({
        "xyz.lumian.novia.api.platform.registry.FabricRegistryHooks",
        "xyz.lumian.novia.api.platform.registry.NeoForgeRegistryHooks"
    })
    private static native <T extends BlockEntity> BlockEntityType<T> createBlockEntity(
        Collection<? extends Block> blocks,
        Factory<T>                  factory,
        boolean                     onlyOpCanSendNbt
    );
    
    //******************************************************************************************************************
    @FunctionalInterface public interface Factory<T extends BlockEntity> { T create(BlockPos pos, BlockState state); }
    
    //******************************************************************************************************************
    private final Set<Holder<? extends Block>> blocks = new HashSet<>();
    private final Factory<T>                   factory;
    
    private boolean onlyOpCanSendNbt = false;
    
    //******************************************************************************************************************
    public NoviaBlockEntityBuilder(final Factory<T> factory) { this.factory = factory; }
    
    //==================================================================================================================
    /// Adds the given block to the block entity.
    public final NoviaBlockEntityBuilder<T> addHolder(final Holder<? extends Block> holder)
    {
        this.blocks.add(holder);
        return this;
    }
    
    /// Adds the given block to the block entity.
    /// Only use this for vanilla blocks, for mod blocks use [NoviaBlockEntityBuilder#addHolders(Holder\[\])].
    public final NoviaBlockEntityBuilder<T> addHolder(final Block block)
    {
        this.blocks.add(BuiltInRegistries.BLOCK.wrapAsHolder(block));
        return this;
    }
    
    /// Adds the given blocks to the block entity.
    public final NoviaBlockEntityBuilder<T> addHolders(final Collection<Holder<? extends Block>> blocks)
    {
        this.blocks.addAll(blocks);
        return this;
    }
    
    /// Adds the given blocks to the block entity.
    @SafeVarargs
    public final NoviaBlockEntityBuilder<T> addHolders(final Holder<? extends Block> ...blocks)
    {
        return this.addHolders(Arrays.asList(blocks));
    }
    
    /// Adds the given blocks to the block entity.
    /// Only use this for vanilla blocks, for mod blocks use [NoviaBlockEntityBuilder#addHolders(Holder\[\])].
    public NoviaBlockEntityBuilder<T> addBlocks(final Collection<? extends Block> blocks)
    {
        return this.addHolders(blocks.stream().map(BuiltInRegistries.BLOCK::wrapAsHolder).collect(Collectors.toList()));
    }
    
    /// Adds the given blocks to the block entity.
    /// Only use this for vanilla blocks, for mod blocks use [NoviaBlockEntityBuilder#addHolders(Holder\[\])].
    public NoviaBlockEntityBuilder<T> addBlocks(final Block ...blocks)
    {
        return this.addBlocks(Arrays.asList(blocks));
    }
    
    //==================================================================================================================
    public NoviaBlockEntityBuilder<T> setOnlyOpCanSetCustomNbtData(final boolean onlyOp)
    {
        this.onlyOpCanSendNbt = true;
        return this;
    }
    
    //==================================================================================================================
    public BlockEntityType<T> build()
    {
        return NoviaBlockEntityBuilder.createBlockEntity(
            this.blocks.stream().map(Holder::value).toList(),
            this.factory,
            this.onlyOpCanSendNbt);
    }
}
