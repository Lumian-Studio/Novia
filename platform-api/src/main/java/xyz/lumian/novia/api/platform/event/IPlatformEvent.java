package xyz.lumian.novia.api.platform.event;



//**********************************************************************************************************************
public interface IPlatformEvent<Handler>
{
    //******************************************************************************************************************
    IEventAdapter<?> getAdapter();
    
    //==================================================================================================================
    void subscribe(final Handler handler);
    
    /// Unsubscribes event with the given handler. The handler that is to be unsubscribed needs to be referencable,
    /// see [#subscribe(Handler)].
    ///
    /// @param handler The handler for this event
    boolean unsubscribe(final Handler handler);
}
