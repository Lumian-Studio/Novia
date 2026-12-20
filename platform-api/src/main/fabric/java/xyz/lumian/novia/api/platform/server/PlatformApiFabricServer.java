package xyz.lumian.novia.api.platform.server;

import net.fabricmc.api.DedicatedServerModInitializer;
import org.jetbrains.annotations.ApiStatus;
import xyz.lumian.novia.api.platform.PlatformApiFabric;



//**********************************************************************************************************************
@ApiStatus.Internal
public class PlatformApiFabricServer
    implements DedicatedServerModInitializer
{
    //******************************************************************************************************************
    @Override
    public void onInitializeServer()
    {
        PlatformApiFabric.initialiseMods(PlatformApiFabric.EntrypointType.SERVER);
    }
}
