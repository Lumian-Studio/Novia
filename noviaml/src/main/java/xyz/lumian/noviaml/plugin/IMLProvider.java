package xyz.lumian.noviaml.plugin;

import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;



//**********************************************************************************************************************
/// Provides a lazy
public interface IMLProvider<T>
{
    //******************************************************************************************************************
    boolean isEmpty();
    boolean isPresent();
    
    //==================================================================================================================
    <U> IMLProvider<T> map(Function<? super T, ? extends U> converter);
    <U> IMLProvider<T> flatMap(Function<? super T, ? extends IMLProvider<? extends U>> converter);
    T orElse(T fallback);
    T orElseGet(Supplier<? extends T> fallback);
    T orElseThrow();
    <E extends Throwable> T orElseThrow(Supplier<? extends E> throwableSupplier);
    
    //==================================================================================================================
    IMLProvider<T> filter(Predicate<? super T> filter);
}
