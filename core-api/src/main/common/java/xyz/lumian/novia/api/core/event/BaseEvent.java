package xyz.lumian.novia.api.core.event;

import java.util.Collection;
import java.util.List;
import java.util.function.Function;



//**********************************************************************************************************************
public abstract class BaseEvent<Handler>
    implements IEvent<Handler>
{
    //******************************************************************************************************************
    private final List<Handler> handlers;
    private final Handler       invoker;
    
    //******************************************************************************************************************
    protected BaseEvent(final List<Handler> handlers, final Function<Collection<Handler>, Handler> invokerFactory)
    {
        this.handlers = handlers;
        this.invoker  = invokerFactory.apply(this.handlers);
    }
    
    //==================================================================================================================
    @Override public Handler getInvoker() { return this.invoker; }
    
    //==================================================================================================================
    @Override
    public void subscribe(final Handler handler)
    {
        if (!this.handlers.contains(handler))
        {
            this.handlers.add(handler);
        }
    }
    
    public boolean unsubscribe(final Handler handler) { return this.handlers.remove(handler); }
}
