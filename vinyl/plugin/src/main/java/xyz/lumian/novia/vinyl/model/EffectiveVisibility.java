package xyz.lumian.novia.vinyl.model;

import java.lang.reflect.AccessFlag;
import java.util.Locale;
import java.util.Set;



//**********************************************************************************************************************
public enum EffectiveVisibility
{
    PRIVATE,
    PACKAGE_PRIVATE,
    PROTECTED,
    PUBLIC,
    ;
    
    //******************************************************************************************************************
    public static EffectiveVisibility determine(final Set<AccessFlag> flags)
    {
        if (flags.contains(AccessFlag.PRIVATE))
        {
            return PRIVATE;
        }
        
        if (flags.contains(AccessFlag.PUBLIC))
        {
            return PUBLIC;
        }
        
        if (flags.contains(AccessFlag.PROTECTED))
        {
            return PROTECTED;
        }
        
        return PACKAGE_PRIVATE;
    }
    
    //******************************************************************************************************************
    public String asString() { return this.name().toLowerCase(Locale.ROOT).replace('_', ' '); }
    
    //==================================================================================================================
    public boolean isRestricted() { return this != PUBLIC; }
}
