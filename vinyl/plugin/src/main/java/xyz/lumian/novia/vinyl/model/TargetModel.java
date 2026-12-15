package xyz.lumian.novia.vinyl.model;

import xyz.lumian.novia.vinyl.descriptor.InjectionTarget;
import xyz.lumian.novia.vinyl.descriptor.CodeDescriptor;

import java.lang.classfile.MethodModel;



//**********************************************************************************************************************
public record TargetModel(
    CodeDescriptor       descriptor,
    InjectionTarget.Type type,
    EffectiveVisibility  visibility,
    MethodModel          model
)
{
    //******************************************************************************************************************
    public boolean targetsField()  { return this.type == InjectionTarget.Type.INIT; }
    public boolean targetsMethod() { return this.type == InjectionTarget.Type.EXEC; }
    
    //==================================================================================================================
    public boolean isReachableBy(final CodeDescriptor pointingDescriptor)
    {
        return switch (this.visibility)
        {
            // TODO protected accessibility
            case PACKAGE_PRIVATE, PROTECTED ->
                pointingDescriptor.getPackageDesc().equals(this.descriptor.getPackageDesc());
            
            case PUBLIC  -> true;
            case PRIVATE -> false;
        };
    }
}
