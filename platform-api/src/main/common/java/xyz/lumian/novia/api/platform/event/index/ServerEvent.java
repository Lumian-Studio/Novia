/**
           .-----------------. .----------------.  .----------------.  .----------------.  .----------------.
          | .--------------. || .--------------. || .--------------. || .--------------. || .--------------. |
          | | ____  _____  | || |     ____     | || | ____   ____  | || |     _____    | || |      __      | |
          | ||_   \|_   _| | || |   .'    `.   | || ||_  _| |_  _| | || |    |_   _|   | || |     /  \     | |
          | |  |   \ | |   | || |  /  .--.  \  | || |  \ \   / /   | || |      | |     | || |    / /\ \    | |
          | |  | |\ \| |   | || |  | |    | |  | || |   \ \ / /    | || |      | |     | || |   / ____ \   | |
          | | _| |_\   |_  | || |  \  `--'  /  | || |    \ ' /     | || |     _| |_    | || | _/ /    \ \_ | |
          | ||_____|\____| | || |   `.____.'   | || |     \_/      | || |    |_____|   | || ||____|  |____|| |
          | |              | || |              | || |              | || |              | || |              | |
          | '--------------' || '--------------' || '--------------' || '--------------' || '--------------' |
           '----------------'  '----------------'  '----------------'  '----------------'  '----------------'

    MIT License

    Copyright (c) 2025 Lumian Studio

    Permission is hereby granted, free of charge, to any person obtaining a copy
    of this software and associated documentation files (the "Software"), to deal
    in the Software without restriction, including without limitation the rights
    to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
    copies of the Software, and to permit persons to whom the Software is
    furnished to do so, subject to the following conditions:

    The above copyright notice and this permission notice shall be included in all
    copies or substantial portions of the Software.

    THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
    IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
    FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
    AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
    LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
    OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
    SOFTWARE.
 */
package xyz.lumian.novia.api.platform.event.index;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.LevelAccessor;
import xyz.lumian.novia.api.platform.event.IPlatformEvent;
import xyz.lumian.novia.api.platform.event.wrapper.NativeEvent;



//**********************************************************************************************************************
public final class ServerEvent
{
    //******************************************************************************************************************
    @FunctionalInterface
    public interface DatapackSyncHandler
    {
        /// @param player   The player that is being synchronised
        /// @param isReload Whether the event is a reload event or a player join event
        void handle(ServerPlayer player, boolean isReload);
    }
    
    @FunctionalInterface
    public interface ServerLifecycleHandler
    {
        /// @param server The server that is currently going through this lifecycle event
        void handle(MinecraftServer server);
    }
    
    @FunctionalInterface
    public interface LevelSaveHandler
    {
        /// @param level The [LevelAccessor] of the event
        void handle(LevelAccessor level);
    }
    
    //******************************************************************************************************************
    /// Triggered when the server is about to start.
    public static final IPlatformEvent<ServerLifecycleHandler> STARTING = NativeEvent.SERVER_STARTING;
    
    /// Triggered when the server has started.
    public static final IPlatformEvent<ServerLifecycleHandler> STARTED = NativeEvent.SERVER_STARTED;
    
    /// Triggered when the server is about to shut down.
    public static final IPlatformEvent<ServerLifecycleHandler> STOPPING = NativeEvent.SERVER_STOPPING;
    
    /// Triggered when the server has shut down.
    public static final IPlatformEvent<ServerLifecycleHandler> STOPPED = NativeEvent.SERVER_STOPPED;
    
    /// Triggered whenever datapacks are synced to joining players or for all players upon a datapack reload.
    public static final IPlatformEvent<DatapackSyncHandler> DATAPACK_SYNC = NativeEvent.DATAPACK_SYNC;
    
    /// Triggered whenever a level has been saved.
    public static final IPlatformEvent<LevelSaveHandler> LEVEL_SAVED = NativeEvent.LEVEL_SAVED;
    
    //******************************************************************************************************************
    private ServerEvent() {}
}
