package xyz.lumian.noviaml.plugin;

import org.jetbrains.annotations.ApiStatus;



//**********************************************************************************************************************
public interface IMLObject
{
    //******************************************************************************************************************
    /// {@return `true` if this object is bound to a plugin instance}
    boolean isBound();
    
    //==================================================================================================================
    @ApiStatus.OverrideOnly
    void bind();
}
