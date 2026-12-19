package xyz.lumian.noviaml.plugin;

import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Stream;



//**********************************************************************************************************************
/// Provides a lazy
public interface IMLProvider<T>
{
    //******************************************************************************************************************
    boolean isEmpty();
    boolean isPresent();
    
    //==================================================================================================================
    <U> IMLProvider<U> map(Function<? super T, ? extends U> converter);
    <U> IMLProvider<U> flatMap(Function<? super T, ? extends IMLProvider<? extends U>> converter);
    T orElse(T fallback);
    T orElseGet(Supplier<? extends T> fallback);
    T orElseThrow();
    <E extends Throwable> T orElseThrow(Supplier<? extends E> throwableSupplier) throws E;
    
    //==================================================================================================================
    IMLProvider<T> filter(Predicate<? super T> filter);
    Stream<T> stream();
}
