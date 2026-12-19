package xyz.lumian.novia.api.platform.registry;

import xyz.lumian.novia.api.platform.PlatformDefine;
import xyz.lumian.novia.vinyl.api.PlatformPoint;
import xyz.lumian.noviaml.InitContext;
import xyz.lumian.noviaml.plugin.IMLPlugin;



//**********************************************************************************************************************
public abstract class PlatformRegistryPlugin
    implements IMLPlugin<PlatformRegistryPlugin>
{
    //******************************************************************************************************************
    @PlatformPoint({
        "xyz.lumian.novia.api.platform.registry.FabricRegistryHooks",
        "xyz.lumian.novia.api.platform.registry.NeoForgeRegistryHooks"
    })
    private static native ModRegister createModRegister(InitContext context);
    
    @PlatformPoint({
        "xyz.lumian.novia.api.platform.registry.FabricRegistryHooks",
        "xyz.lumian.novia.api.platform.registry.NeoForgeRegistryHooks"
    })
    private static native void bindModRegister(InitContext context);
    
    //******************************************************************************************************************
    @Override public String getName()  { return "platform_registry"; }
    @Override public String getModId() { return PlatformDefine.ID;   }
    
    //==================================================================================================================
    @Override
    public void configure(final InitContext context)
    {
    
    }
}
