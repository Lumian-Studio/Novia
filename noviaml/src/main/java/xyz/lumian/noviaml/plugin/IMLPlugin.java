package xyz.lumian.noviaml.plugin;

import xyz.lumian.noviaml.InitContext;



//**********************************************************************************************************************
public interface IMLPlugin
{
    //******************************************************************************************************************
    /// {@return the name of the plugin}
    String getName();
    
    /// {@return the name of the mod providing the plugin}
    String getProviderId();
    
    //==================================================================================================================
    void apply(InitContext context);
}
