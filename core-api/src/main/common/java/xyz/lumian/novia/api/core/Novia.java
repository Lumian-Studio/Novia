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
package xyz.lumian.novia.api.core;

import net.minecraft.server.MinecraftServer;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.intellij.lang.annotations.Language;
import org.jetbrains.annotations.ApiStatus;
import org.jspecify.annotations.Nullable;
import xyz.lumian.novia.api.core.mutual.LogicalSide;
import xyz.lumian.novia.api.core.util.ReflectionException;
import xyz.lumian.novia.api.core.util.ReflectionUtil;
import xyz.lumian.novia.api.platform.Environment;
import xyz.lumian.novia.api.platform.IPlatform;
import xyz.lumian.novia.api.platform.PlatformDefine;
import xyz.lumian.novia.api.platform.event.index.ServerEvent;
import xyz.lumian.noviaml.mod.Entrypoint;
import xyz.lumian.noviaml.mod.IModEntrypoint;
import xyz.lumian.noviaml.mod.IMutualEntrypoint;

import java.nio.file.Path;
import java.util.*;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;



//**********************************************************************************************************************
/// The main entrypoint to the Novia library.
/// This class is mainly used to access side-agnostic utility functions, such as directories or threads that differ
/// between the physical client and server.
@Entrypoint(dependsOn = PlatformDefine.ID)
public final class Novia
    extends BaseEnvironmentHandler
    implements IMutualEntrypoint
{
    //******************************************************************************************************************
    @ApiStatus.Internal
    public static final Logger LOGGER = LogManager.getLogger(CoreDefine.ID);
    
    //------------------------------------------------------------------------------------------------------------------
    @Nullable
    private static Novia INSTANCE = null;
    
    //******************************************************************************************************************
    /// Gets the instance of the Novia class once it has been initialised.
    /// Make sure NOT to touch this before the mod's core initialisation.
    /// @return An instance of the [Novia] class
    public static Novia getInstance()
    {
        if (Novia.INSTANCE == null)
        {
            throw new InternalModException("Novia's environment handler has not yet been initialised");
        }
        
        return Novia.INSTANCE;
    }
    
    //==================================================================================================================
    public static <T> T getIfEnv(final Supplier<T> ifClient, final Supplier<T> ifServer)
    {
        return (IPlatform.getInstance().getEnvironment() == Environment.CLIENT ? ifClient.get() : ifServer.get());
    }
    
    public static <T> T getIfEnv(final T ifClient, final T ifServer)
    {
        return (IPlatform.getInstance().getEnvironment() == Environment.CLIENT ? ifClient : ifServer);
    }
    
    public static <T> Optional<T> getIfClient(final Supplier<T> supplier)
    {
        return Optional.ofNullable(IPlatform.getInstance().getEnvironment() == Environment.CLIENT
            ? supplier.get()
            : null);
    }
    
    public static <T> Optional<T> getIfClient(final T value)
    {
        return Optional.ofNullable(IPlatform.getInstance().getEnvironment() == Environment.CLIENT ? value : null);
    }
    
    public static <T> Optional<T> getIfServer(final T value)
    {
        return Optional.ofNullable(IPlatform.getInstance().getEnvironment() == Environment.SERVER ? value : null);
    }
    
    public static <T> void acceptIfEnv(final T value, final Consumer<T> ifClient, final Consumer<T> ifServer)
    {
        (IPlatform.getInstance().getEnvironment() == Environment.CLIENT ? ifClient : ifServer).accept(value);
    }
    
    public static <T> void acceptIfClient(final T value, final Consumer<T> consumer)
    {
        if (IPlatform.getInstance().getEnvironment() == Environment.CLIENT)
        {
            consumer.accept(value);
        }
    }
    
    public static <T> void acceptIfServer(final T value, final Consumer<T> consumer)
    {
        if (IPlatform.getInstance().getEnvironment() == Environment.SERVER)
        {
            consumer.accept(value);
        }
    }
    
    public static <T, U> U mapIfEnv(final T value, final Function<T, U> ifClient, final Function<T, U> ifServer)
    {
        return (IPlatform.getInstance().getEnvironment() == Environment.CLIENT
            ? ifClient.apply(value)
            : ifServer.apply(value));
    }
    
    public static void runIfDev(final Runnable runnable)
    {
        if (IPlatform.getInstance().isInDev())
        {
            runnable.run();
        }
    }
    
    //******************************************************************************************************************
    private final BaseEnvironmentHandler handler;
    
    //******************************************************************************************************************
    @ApiStatus.Internal
    public Novia()
    {
        if (Novia.INSTANCE != null)
        {
            throw new UnsupportedOperationException("Novia's mutual handler had already been initialised");
        }
        
        this.handler = this.getHandler(Novia.getIfEnv(
            "xyz.lumian.novia.api.core.client.NoviaClientHandler",
            "xyz.lumian.novia.api.core.NoviaServerHandler"
        ));
        
        Novia.INSTANCE = this;
    }
    
    //------------------------------------------------------------------------------------------------------------------
    private BaseEnvironmentHandler getHandler(@Language("jvm-class-name") final String handlerClass)
    {
        try
        {
            final Class<? extends BaseEnvironmentHandler> clazz = Class
                .forName(handlerClass)
                .asSubclass(BaseEnvironmentHandler.class);
            
            if (!IModEntrypoint.class.isAssignableFrom(clazz))
            {
                throw new ClassCastException("forgot to make " + handlerClass + " initialisable, hmm?");
            }
            
            return ReflectionUtil.instantiateClass(clazz);
        }
        catch (final ReflectionException | ClassNotFoundException ex)
        {
            throw new RuntimeException(ex);
        }
    }
    
    //==================================================================================================================
    @Override
    public void initialise(final InitContext ctx)
    {
        ((IModEntrypoint) this.handler).initialise(ctx);
        
        ServerEvent.STARTING.subscribe(this::initServer);
        ServerEvent.STOPPING.subscribe(this::shutdownServer);
    }
    
    //==================================================================================================================
    @Override public Optional<MinecraftServer> getServer()       { return this.handler.getServer(); }
    @Override public Path                      getDataFolder()   { return this.handler.getDataFolder(); }
    @Override public Environment               getPhysicalSide() { return this.handler.getPhysicalSide(); }
    
    //==================================================================================================================
    @Override public void initServer(final @Nullable MinecraftServer server) { this.handler.initServer(server); }

    @Override
    public void shutdownServer(final @Nullable MinecraftServer server)
    {
        this.handler.shutdownServer(server);
    }

    //==================================================================================================================
    @Override public boolean isRenderThread() { return this.handler.isRenderThread(); }
    @Override public boolean isServerThread() { return this.handler.isServerThread(); }
    @Override public boolean isInGame()       { return this.handler.isInGame(); }
    
    //==================================================================================================================
    @Override public @Nullable LogicalSide guessLogicalSide() { return this.handler.guessLogicalSide(); }
}
