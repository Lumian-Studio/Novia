package xyz.lumian.novia.api.platform.event;

import java.util.function.Consumer;
import java.util.function.Supplier;



//**********************************************************************************************************************
public interface ByRef<T>
{
    //******************************************************************************************************************
    static <T> ByRef<T> alias(final Supplier<T> getter, final Consumer<T> setter)
    {
        return new ByRef<>() {
            @Override public T get() { return getter.get(); }
            @Override public void set(final T newValue) { setter.accept(newValue); }
        };
    }
    
    //******************************************************************************************************************
    T get();
    void set(T newValue);
}
