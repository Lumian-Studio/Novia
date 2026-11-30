package xyz.lumian.novia.api.platform.event;



//**********************************************************************************************************************
public interface IPlatformEvent<Handler>
{
    //******************************************************************************************************************
    IEventAdapter<?> getAdapter();
    
    //==================================================================================================================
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
