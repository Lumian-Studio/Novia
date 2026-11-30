package xyz.lumian.novia.api.platform.event.wrapper;

import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;
import xyz.lumian.novia.api.platform.event.BasePlatformEvent;
import xyz.lumian.novia.api.platform.event.IPlatformEvent;

import java.util.EnumMap;
import java.util.EnumSet;import java.util.logging.Handler;



//**********************************************************************************************************************
@ApiStatus.Internal
public final class NativeEventAttorney
{
    //******************************************************************************************************************
    public static <Handler> void setEvent(final NativeEvent<Handler> key, final IPlatformEvent<Handler> event)
    {
        key.setEvent(event);
    }
    
    //******************************************************************************************************************
    private NativeEventAttorney() {}
}
