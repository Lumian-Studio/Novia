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
package xyz.lumian.novia.api.platform.event.wrapper;

import org.jetbrains.annotations.Nullable;
import xyz.lumian.novia.api.platform.event.IEventAdapter;
import xyz.lumian.novia.api.platform.event.IPlatformEvent;

import xyz.lumian.novia.api.platform.event.index.PlayerEvent.*;
import xyz.lumian.novia.api.platform.event.index.ServerEvent.*;
import xyz.lumian.novia.api.platform.event.index.CommonEvent.*;
import xyz.lumian.novia.api.platform.event.index.LivingEntityEvent.*;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;



//**********************************************************************************************************************
public abstract class NativeEvent<Handler>
    implements IPlatformEvent<Handler>
{
    //******************************************************************************************************************
    private static final List<NativeEvent<?>> ALL_EVENTS = new ArrayList<>();
    
    private static int COUNTER = 0;
    
    //==================================================================================================================
    // SERVER
    public static final NativeEvent<ServerLifecycleHandler> SERVER_STARTING = create("Server Starting");
    public static final NativeEvent<ServerLifecycleHandler> SERVER_STARTED  = create("Server Started");
    public static final NativeEvent<ServerLifecycleHandler> SERVER_STOPPING = create("Server Stopping");
    public static final NativeEvent<ServerLifecycleHandler> SERVER_STOPPED  = create("Server Stopped");
    public static final NativeEvent<DatapackSyncHandler>    DATAPACK_SYNC   = create("Datapack Sync");
    public static final NativeEvent<LevelSaveHandler>       LEVEL_SAVED     = create("Level Saved");
    
    // COMMON
    public static final NativeEvent<TagsUpdatedHandler> TAGS_UPDATED = create("Tags Updated");
    
    // LIVING ENTITY
    public static final NativeEvent<DyingHandler>            LIVING_ENTITY_DYING = create("Entity Dying");
    public static final NativeEvent<TakeDamageHandler>       LIVING_TAKE_DAMAGE  = create("Entity Damage");
    public static final NativeEvent<AfterDamageTakenHandler> LIVING_AFTER_DAMAGE = create("Entity Damage Post");
    
    // PLAYER EVENT
    public static final NativeEvent<LevelChangeHandler> PLAYER_CHANGED_LEVEL = create("Player Level Changed");
    
    //******************************************************************************************************************
    public static Collection<NativeEvent<?>> events() { return NativeEvent.ALL_EVENTS; }
    
    //==================================================================================================================
    private static <Handler> NativeEvent<Handler> create(final String name)
    {
        return new NativeEvent<>(NativeEvent.COUNTER++)
        {
            @Override public String name() { return name; }
        };
    }
    
    //******************************************************************************************************************
    @Nullable IPlatformEvent<Handler> event = null;
    
    //------------------------------------------------------------------------------------------------------------------
    private final int id;
    
    //******************************************************************************************************************
    private NativeEvent(final int id)
    {
        this.id = id;
        NativeEvent.ALL_EVENTS.add(this);
    }
    
    //==================================================================================================================
    void setEvent(final IPlatformEvent<Handler> event)
    {
        if (this.event != null)
        {
            throw new IllegalStateException("event '%s' was already bound to %s"
                .formatted(this.name(), this.event.getAdapter().asString()));
        }
        
        this.event = event;
    }
    
    //==================================================================================================================
    public abstract String name();
    
    //==================================================================================================================
    public int id() { return this.id; }
    
    //==================================================================================================================
    @SuppressWarnings("NullableProblems")
    @Override public IEventAdapter<?> getAdapter() { return Objects.requireNonNull(this.event).getAdapter(); }
    @Override public void subscribe(final Handler handler) { Objects.requireNonNull(this.event).subscribe(handler); }
    
    @Override
    public boolean unsubscribe(final Handler handler)
    {
        return Objects.requireNonNull(this.event).unsubscribe(handler);
    }
}
