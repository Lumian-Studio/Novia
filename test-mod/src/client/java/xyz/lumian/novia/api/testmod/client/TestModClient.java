package xyz.lumian.novia.api.testmod.client;

import net.fabricmc.api.ClientModInitializer;
import xyz.lumian.novia.api.config.provider.StandaloneProvider;
import xyz.lumian.novia.api.testmod.TestMod;



//**********************************************************************************************************************
public class TestModClient
    implements ClientModInitializer
{
    //******************************************************************************************************************
    public static final StandaloneProvider<ClientTestConfig> CONFIG = StandaloneProvider.builder(ClientTestConfig.SPEC)
        .build(ClientTestConfig.ID);
    
    //------------------------------------------------------------------------------------------------------------------
    static
    {
        // Here we add the client provider to our config layout
        TestMod.addClientProvider(CONFIG);
    }
    
    //******************************************************************************************************************
    @Override public void onInitializeClient() {}
}
