package xyz.lumian.novia.api.platform.event.index;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import xyz.lumian.novia.api.platform.event.IPlatformEvent;
import xyz.lumian.novia.api.platform.event.wrapper.NativeEvent;



//**********************************************************************************************************************
public final class PlayerEvent
{
    //******************************************************************************************************************
    public interface LevelChangeHandler
    {
        /// @param player The player that got transported
        /// @param from   The previous level the player was in before being transported
        /// @param to     The new level the player got transported to
        void handle(ServerPlayer player, ServerLevel from, ServerLevel to);
    }
    
    //******************************************************************************************************************
    public static final IPlatformEvent<LevelChangeHandler> PLAYER_LEVEL_CHANGED = NativeEvent.PLAYER_CHANGED_LEVEL;
    
    //******************************************************************************************************************
    private PlayerEvent() {}
}
