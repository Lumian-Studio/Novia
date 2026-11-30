package xyz.lumian.novia.api.core.event;


import java.util.ArrayList;
import java.util.Collection;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;



//**********************************************************************************************************************
public interface IEvent<Handler>
{
    //******************************************************************************************************************
    /// Creates a new event that is not thread-safe.
    /// @see #createConcurrent(Function) 
    static <Handler> IEvent<Handler> createSimple(final Function<Collection<Handler>, Handler> invokerFactory)
    {
        return new BaseEvent<>(new ArrayList<>(), invokerFactory) {};
    }
    
    /// Creates a new event that can thread-safely add or remove handlers.
    /// @see #createSimple(Function)
    static <Handler> IEvent<Handler> createConcurrent(final Function<Collection<Handler>, Handler> invokerFactory)
    {
        return new BaseEvent<>(new CopyOnWriteArrayList<>(), invokerFactory) {};
    }
    
    //******************************************************************************************************************
    /// Gets the event handle that can be used to invoke the event.
    ///
    /// This handler object should not be stored and always freshly fetched upon invoking an event, as depending on the
    /// implementation, the handler object may change.
    ///
    /// @return The [Handler]
    Handler getInvoker();
    
    //******************************************************************************************************************
    /// Subscribes the event with the given handler.
    ///
    /// If this [Handler] should be removable later, it needs to be stored somewhere or defined with a distinguishable
    /// [Object#equals(Object)] override.
    ///
    /// @param handler The handler for this event
    void subscribe(final Handler handler);
    
    /// Unsubscribes event with the given handler. The handler that is to be unsubscribed needs to be referencable,
    /// see [#subscribe(Handler)].
    ///
    /// @param handler The handler for this event
    boolean unsubscribe(final Handler handler);
}
