package xyz.lumian.noviaml.plugin;

import java.util.Objects;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Stream;



//**********************************************************************************************************************
@FunctionalInterface
public interface ISimpleMLProvider<T>
    extends IMLProvider<T>
{
    //******************************************************************************************************************
    T getOrNull();
    
    //==================================================================================================================
    @Override default boolean isEmpty()   { return (this.getOrNull() == null); }
    @Override default boolean isPresent() { return (this.getOrNull() != null); }
    
    @Override
    default <U> IMLProvider<U> map(final Function<? super T, ? extends U> converter)
    {
        return (ISimpleMLProvider<U>) (() ->
        {
            final T before_mapped = ISimpleMLProvider.this.getOrNull();
            return (before_mapped != null ? converter.apply(before_mapped) : null);
        });
    }
    
    @Override
    default <U> IMLProvider<U> flatMap(Function<? super T, ? extends IMLProvider<? extends U>> converter)
    {
        return (ISimpleMLProvider<U>) (() ->
        {
            final T before_mapped = ISimpleMLProvider.this.getOrNull();
            return (before_mapped != null ? converter.apply(before_mapped).orElse(null) : null);
        });
    }
    
    @Override default T orElse(final T fallback) { return Objects.requireNonNullElse(this.getOrNull(), fallback); }
    
    @Override
    default T orElseGet(final Supplier<? extends T> fallback)
    {
        return Objects.requireNonNullElseGet(this.getOrNull(), fallback);
    }
    
    @Override default T orElseThrow() { return Objects.requireNonNull(this.getOrNull()); }
    
    @Override
    default <E extends Throwable> T orElseThrow(final Supplier<? extends E> throwableSupplier)
        throws E
    {
        final T obj = this.getOrNull();
        
        if (obj == null)
        {
            throw throwableSupplier.get();
        }
        
        return obj;
    }
    
    //******************************************************************************************************************
    @Override
    default IMLProvider<T> filter(final Predicate<? super T> filter)
    {
        return (ISimpleMLProvider<T>) (() ->
        {
            final T obj = ISimpleMLProvider.this.getOrNull();
            return ((obj != null && filter.test(obj)) ? obj : null);
        });
    }
    
    
    @Override default Stream<T> stream() { return Stream.ofNullable(this.getOrNull()); }
}
