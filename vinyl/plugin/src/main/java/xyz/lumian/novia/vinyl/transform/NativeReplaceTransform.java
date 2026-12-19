package xyz.lumian.novia.vinyl.transform;

import xyz.lumian.novia.vinyl.descriptor.CodeOp;

import java.lang.classfile.*;
import java.lang.reflect.AccessFlag;



//**********************************************************************************************************************
public class NativeReplaceTransform
    implements MethodTransform
{
    //******************************************************************************************************************
    public static MethodTransform nativeReplaceTransformer(final CodeOp transformer)
    {
        return new NativeReplaceTransform(transformer);
    }
    
    //******************************************************************************************************************
    private final CodeOp transformer;
    
    //******************************************************************************************************************
    private NativeReplaceTransform(final CodeOp transformer) { this.transformer = transformer; }
    
    //==================================================================================================================
    @Override
    public void accept(final MethodBuilder builder, final MethodElement element)
    {
        if (element instanceof AccessFlags flags)
        {
            builder.withFlags(flags.flagsMask() & ~AccessFlag.NATIVE.mask());
            return;
        }
        
        builder.with(element);
    }
    
    @Override public void atEnd(final MethodBuilder builder) { builder.withCode(this.transformer::build); }
}
