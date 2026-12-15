package xyz.lumian.novia.vinyl.transform;

import xyz.lumian.novia.vinyl.descriptor.CodeOp;

import java.lang.classfile.*;
import java.lang.constant.ClassDesc;
import java.lang.reflect.AccessFlag;



//**********************************************************************************************************************
public class NativeReplaceTransform
    implements MethodTransform
{
    //******************************************************************************************************************
    public static MethodTransform nativeReplaceTransformer(final CodeOp transformer, final MethodModel model)
    {
        return new NativeReplaceTransform(transformer, model);
    }
    
    //******************************************************************************************************************
    private final CodeOp      transformer;
    private final ClassDesc   owner;
    private final MethodModel model;
    
    //******************************************************************************************************************
    private NativeReplaceTransform(final CodeOp transformer, final MethodModel methodModel)
    {
        this.owner       = methodModel.parent().orElseThrow().thisClass().asSymbol();
        this.transformer = transformer;
        this.model       = methodModel;
    }
    
    //==================================================================================================================
    @Override
    public void accept(final MethodBuilder builder, final MethodElement element)
    {
        if (element instanceof AccessFlags flags)
        {
            builder.withFlags(flags.flagsMask() & ~AccessFlag.NATIVE.mask());
        }
        
        builder.with(element);
    }
    
    @Override public void atEnd(final MethodBuilder builder) { builder.withCode(this.transformer::build); }
    
    //==================================================================================================================
    private VinylInjectionException.InfoBuilder createInfo()
    {
        return VinylInjectionException.info(this.owner)
            .withMethod(this.model);
    }
}
