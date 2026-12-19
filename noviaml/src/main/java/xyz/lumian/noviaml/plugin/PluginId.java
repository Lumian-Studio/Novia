package xyz.lumian.noviaml.plugin;

import org.jspecify.annotations.NonNull;



//**********************************************************************************************************************
public record PluginId(
    String modId,
    String name
)
{
    //******************************************************************************************************************
    public static PluginId of(final IMLPlugin plugin) { return new PluginId(plugin.getModId(), plugin.getName()); }
    
    //******************************************************************************************************************
    @Override public @NonNull String toString() { return (this.modId + ':' + this.name); }
}
