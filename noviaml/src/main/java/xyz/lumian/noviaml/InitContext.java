package xyz.lumian.noviaml;

import xyz.lumian.noviaml.plugin.IMLPlugin;
import xyz.lumian.noviaml.plugin.IMLProvider;

import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;



//**********************************************************************************************************************
public final class InitContext
{
    //******************************************************************************************************************
    private static final AtomicBoolean                                 FROZEN  = new AtomicBoolean();
    private static final Map<String, IMLProvider<? extends IMLPlugin>> PLUGINS = Collections
        .synchronizedMap(new HashMap<>());
    
    //******************************************************************************************************************
    private final String modId;
    
    //******************************************************************************************************************
    public InitContext(final String modId) { this.modId = modId; }
    
    //==================================================================================================================
    public String getModId() { return this.modId; }
    
    //==================================================================================================================
    public <T extends IMLPlugin> IMLProvider<T> getPlugin(final Class<? extends T> pluginClass)
    {
    
    }
    
    public <T extends IMLPlugin> IMLProvider<T> getPlugin(final String pluginName)
    {
    
    }
    
    //==================================================================================================================
    private <T extends IMLPlugin> void providePlugin(final T plugin)
    {
        final IMLProvider<? extends IMLPlugin> provider = InitContext.PLUGINS.get(plugin.getName());
    }
}
