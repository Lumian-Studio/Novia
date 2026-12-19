package xyz.lumian.novia.vinyl.api.impl;


import javax.lang.model.element.Element;
import javax.lang.model.element.Modifier;
import java.util.Set;



//**********************************************************************************************************************
enum Visibility
{
    PRIVATE,
    PACKAGE_PRIVATE,
    PUBLIC;
    
    //******************************************************************************************************************
    public static Visibility of(final Set<Modifier> modifiers)
    {
        if (modifiers.contains(Modifier.PRIVATE)) return Visibility.PRIVATE;
        if (modifiers.contains(Modifier.PUBLIC))  return Visibility.PUBLIC;
        return Visibility.PACKAGE_PRIVATE;
    }
    
    public static Visibility getEffectiveVisibility(final Element element)
    {
        Visibility current = Visibility.of(element.getModifiers());
        
        if (current == Visibility.PRIVATE)
        {
            return Visibility.PRIVATE;
        }
        
        Element parent = element.getEnclosingElement();
        
        while (parent != null && parent.getKind().isClass())
        {
            final Visibility parent_visibility = Visibility.of(parent.getModifiers());
            
            if (parent_visibility == Visibility.PRIVATE)
            {
                return Visibility.PRIVATE;
            }
            
            current = (parent_visibility.ordinal() < current.ordinal() ? parent_visibility : current);
            parent  = parent.getEnclosingElement();
        }
        
        return current;
    }
}
