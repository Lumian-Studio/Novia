package xyz.lumian.novia.api.platform.event;

import xyz.lumian.novia.api.platform.event.wrapper.NativeEvent;
import xyz.lumian.novia.api.platform.event.wrapper.NativeEventAttorney;

import java.util.BitSet;
import java.util.HashSet;
import java.util.Set;



//**********************************************************************************************************************
public abstract class EventRegistration
    implements AutoCloseable
{
    //******************************************************************************************************************
    private final BitSet registered = new BitSet(NativeEvent.events().size());
    
    //******************************************************************************************************************
    protected <T, Handler> void register(final NativeEvent<Handler> key, final IEventAdapter<T> adapter,
                                         final BasePlatformEvent.AdapterFactory<T, Handler> factory)
    {
        if (this.registered.get(key.id()))
        {
            throw new IllegalArgumentException("event '" + key.name() + "' has already been bound");
        }
        
        NativeEventAttorney.setEvent(key, new BasePlatformEvent<>(adapter, factory));
        this.registered.set(key.id());
    }
    
    //==================================================================================================================
    public void validate()
    {
        final Set<NativeEvent<?>> missing = new HashSet<>();
        
        for (final var event : NativeEvent.events())
        {
            if (!this.registered.get(event.id()))
            {
                missing.add(event);
            }
        }
        
        if (!missing.isEmpty())
        {
            throw new RuntimeException("some events have not been bound: " + missing);
        }
    }
    
    //==================================================================================================================
    @Override public void close() { this.validate(); }
}
