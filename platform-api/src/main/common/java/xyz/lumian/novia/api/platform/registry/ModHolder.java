package xyz.lumian.novia.api.platform.registry;

import com.mojang.datafixers.util.Either;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderOwner;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import org.jspecify.annotations.Nullable;
import xyz.lumian.noviaml.plugin.IMLProvider;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Stream;



//**********************************************************************************************************************
/// Represents a [Holder] that contains a Minecraft registry object.
public abstract class ModHolder<T>
    implements
        Holder<T>,
        IMLProvider<T>
{
    //******************************************************************************************************************
    protected final ResourceKey<T> key;
    
    //******************************************************************************************************************
    protected ModHolder(final ResourceKey<T> key) { this.key = key; }
    
    //==================================================================================================================
    /// Gets the internal Minecraft [Holder.Reference] object, or `null` if it wasn't bound to a registry yet.
    public abstract Holder.@Nullable Reference<T> reference();
    
    //==================================================================================================================
    @Override
    public T value()
    {
        return Objects
            .requireNonNull(this.reference(), "Holder is not yet bound to a registry")
            .value();
    }
    
    @Override public Either<ResourceKey<T>, T> unwrap()    { return Either.left(this.key); }
    @Override public Optional<ResourceKey<T>>  unwrapKey() { return Optional.of(this.key); }
    @Override public Kind                      kind()      { return Kind.REFERENCE; }
    
    //==================================================================================================================
    @Override
    public Stream<TagKey<T>> tags()
    {
        final Holder<T> holder = this.reference();
        return (holder != null ? holder.tags() : Stream.empty());
    }
    
    @Override
    public DataComponentMap components()
    {
        final Holder<T> holder = this.reference();
        return (holder != null ? holder.components() : DataComponentMap.EMPTY);
    }
    
    //==================================================================================================================
    @Override
    public boolean isBound()
    {
        final Holder<T> holder = this.reference();
        return (holder != null && holder.isBound());
    }
    
    @Override
    public boolean areComponentsBound()
    {
        final Holder<T> holder = this.reference();
        return (holder != null && holder.areComponentsBound());
    }
    
    @Override public boolean is(final Identifier key)                      { return this.key.identifier().equals(key); }
    @Override public boolean is(final ResourceKey<T> key)                  { return this.key == key; }
    @Override public boolean is(final Predicate<ResourceKey<T>> predicate) { return predicate.test(this.key); }
    @Override public boolean is(final Holder<T> holder)                    { return holder.is(this.key); }
    
    @Override
    public boolean is(final TagKey<T> tag)
    {
        final Holder<T> holder = this.reference();
        return (holder != null && holder.is(tag));
    }
    
    @Override
    public boolean canSerializeIn(final HolderOwner<T> registry)
    {
        final Holder<T> holder = this.reference();
        return (holder != null && holder.canSerializeIn(registry));
    }
}
