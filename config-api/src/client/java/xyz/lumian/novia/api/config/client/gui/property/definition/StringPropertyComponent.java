package xyz.lumian.novia.api.config.client.gui.property.definition;

import xyz.lumian.novia.api.config.PropertyId;
import xyz.lumian.novia.api.config.client.document.ComponentStyle;
import xyz.lumian.novia.api.config.client.gui.property.IComponentFactory;
import xyz.lumian.novia.api.config.client.gui.property.IPropertyComponent;

import java.util.Optional;



//**********************************************************************************************************************
public class StringPropertyComponent
    implements IPropertyComponent<String>
{
    //******************************************************************************************************************
    @Override
    public Optional<IComponentFactory<?>> createFactory(PropertyId id, ComponentStyle<String> style)
    {
        return Optional.empty();
    }
    
    @Override public Class<String> getRequiredType() { return String.class; }
}
