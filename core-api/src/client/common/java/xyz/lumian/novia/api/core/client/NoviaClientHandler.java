package xyz.lumian.novia.api.core.client;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import org.jspecify.annotations.Nullable;
import xyz.lumian.novia.api.core.BaseEnvironmentHandler;
import xyz.lumian.novia.api.core.Novia;
import xyz.lumian.novia.api.core.mutual.LogicalSide;
import xyz.lumian.novia.api.platform.Environment;
import xyz.lumian.novia.api.platform.BasePlatform;
import xyz.lumian.novia.api.platform.mod.IModEntrypoint;
import xyz.lumian.novia.api.platform.mod.InitContext;

import java.nio.file.Path;



//**********************************************************************************************************************
/// The client-only side handler version of the [Novia] class.
/// This class should rarely be touched, as the main side-agnostic handler is the [Novia] class
/// (unless for client only functions that are not available in a side agnostic context).
public final class NoviaClientHandler
    extends BaseEnvironmentHandler
    implements IModEntrypoint
{
    //******************************************************************************************************************
    private static @Nullable NoviaClientHandler INSTANCE = null;
    
    //*******************************s***********************************************************************************
    private final Path serverDataFolder;
    
    private @Nullable MinecraftServer server = null;

    //******************************************************************************************************************
    public NoviaClientHandler()
    {
        if (NoviaClientHandler.INSTANCE != null)
        {
            throw new IllegalStateException("Handler had already been initialised");
        }

        NoviaClientHandler.INSTANCE = this;
        this.serverDataFolder       = BasePlatform.getInstance().getConfigDir().resolve("novia");
    }

    //==================================================================================================================
    @Override public void initialise(final InitContext ctx) {}

    //==================================================================================================================
    @Override public void initServer    (final @Nullable MinecraftServer server) { this.server = server; }
    @Override public void shutdownServer(final @Nullable MinecraftServer server) { this.server = null; }
    
    //==================================================================================================================
    @Override public @Nullable MinecraftServer getServer()       { return this.server; }
    @Override public Path                      getDataFolder()   { return this.serverDataFolder; }
    @Override public Environment               getPhysicalSide() { return Environment.CLIENT; }

    //==================================================================================================================
    @Override public boolean isRenderThread() { return RenderSystem.isOnRenderThread(); }
    
    @Override
    public boolean isInGame()
    {
        return !(Minecraft.getInstance().player == null || Minecraft.getInstance().level == null);
    }
    
    //==================================================================================================================
    @Override
    public @Nullable LogicalSide guessLogicalSide()
    {
        return (this.isServerThread() ? LogicalSide.SERVER : (this.isRenderThread() ? LogicalSide.CLIENT : null));
    }
}
