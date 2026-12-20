package xyz.lumian.novia.api.platform.client;

import net.fabricmc.api.ClientModInitializer;
import org.jetbrains.annotations.ApiStatus;
import xyz.lumian.novia.api.platform.PlatformApiFabric;



//**********************************************************************************************************************
@ApiStatus.Internal
public class PlatformApiFabricClient
    implements ClientModInitializer
{
    //******************************************************************************************************************
    @Override
    public void onInitializeClient()
    {
        PlatformApiFabric.initialiseMods(PlatformApiFabric.EntrypointType.CLIENT);
    }
}
