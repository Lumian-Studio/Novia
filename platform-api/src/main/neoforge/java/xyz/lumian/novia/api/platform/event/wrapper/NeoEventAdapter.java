package xyz.lumian.novia.api.platform.event.wrapper;

import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import xyz.lumian.novia.api.platform.event.BasePlatformEvent;
import xyz.lumian.novia.api.platform.event.EventRegistration;
import xyz.lumian.novia.api.platform.event.IEventAdapter;

import java.util.function.Consumer;
import java.util.function.Function;



//**********************************************************************************************************************
public class NeoEventAdapter<T extends Event>
    implements IEventAdapter<Consumer<T>>
{
    //******************************************************************************************************************
    public final static class Registry
        extends EventRegistration
    {
        //**************************************************************************************************************
        public <T extends Event, Handler> void register(
            final NativeEvent<Handler>                                   key,
            final Class<T>                                               originalEvent,
            final BasePlatformEvent.AdapterFactory<Consumer<T>, Handler> factory
        )
        {
            super.register(key, new NeoEventAdapter<>(), factory);
        }
    }
    
    //******************************************************************************************************************
    @Override public IEventBus adapter() { return NeoForge.EVENT_BUS; }
    @Override public void register(final Consumer<T> handler) { this.adapter().addListener(handler); }
    @Override public String asString() { return (this.adapter().getClass() + "[ Consumer<Event> ]"); }
}
