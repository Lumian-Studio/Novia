package xyz.lumian.novia.api.platform.event.index;

import net.minecraft.core.HolderLookup;
import xyz.lumian.novia.api.platform.event.IPlatformEvent;
import xyz.lumian.novia.api.platform.event.wrapper.NativeEvent;



//**********************************************************************************************************************
public final class CommonEvent
{
    //******************************************************************************************************************
    @FunctionalInterface
    public interface TagsUpdatedHandler
    {
        /// @param lookup   The tag lookup
        /// @param isClient `true` if this event represents a client tag update from the server,
        ///                 `false` if it represents a server tag reload event
        void handle(HolderLookup.Provider lookup, boolean isClient);
    }
    
    //******************************************************************************************************************
    /// Triggered when the tag registry entries change. This event can happen on both server or client.
    public static final IPlatformEvent<TagsUpdatedHandler> TAGS_UPDATED = NativeEvent.TAGS_UPDATED;
    
    //******************************************************************************************************************
    private CommonEvent() {}
}
