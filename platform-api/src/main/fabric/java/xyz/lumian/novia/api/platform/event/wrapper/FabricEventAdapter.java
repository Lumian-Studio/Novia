package xyz.lumian.novia.api.platform.event.wrapper;

import net.fabricmc.fabric.api.event.Event;
import xyz.lumian.novia.api.platform.event.BasePlatformEvent;
import xyz.lumian.novia.api.platform.event.EventRegistration;
import xyz.lumian.novia.api.platform.event.IEventAdapter;



//**********************************************************************************************************************
public record FabricEventAdapter<T>(Event<T> adapter)
    implements IEventAdapter<T>
{
    //******************************************************************************************************************
    public final static class Registry
        extends EventRegistration
    {
        //**************************************************************************************************************
        public <T, Handler> void register(final NativeEvent<Handler> key, final Event<T> event,
                                          final BasePlatformEvent.AdapterFactory<T, Handler> factory)
        {
            super.register(key, new FabricEventAdapter<>(event), factory);
        }
    }
    
    //******************************************************************************************************************
    @Override public void register(final T t) { this.adapter.register(t); }
    
    @Override
    public String asString()
    {
        return this.adapter.getClass() + "[ " + this.adapter.invoker().getClass() + " ]";
    }
}
