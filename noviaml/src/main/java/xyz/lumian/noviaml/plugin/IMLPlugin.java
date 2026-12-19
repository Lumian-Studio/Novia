package xyz.lumian.noviaml.plugin;

import org.jetbrains.annotations.ApiStatus;
import xyz.lumian.noviaml.InitContext;



//**********************************************************************************************************************
public interface IMLPlugin<S extends IMLPlugin<S>>
{
    //******************************************************************************************************************
    /// {@return the name of the plugin}
    String getName();
    
    /// {@return the name of the mod providing the plugin}
    String getModId();
    
    //==================================================================================================================
    /// INTERNAL: Do not call.
    @ApiStatus.Internal
    void configure(InitContext context);
}
