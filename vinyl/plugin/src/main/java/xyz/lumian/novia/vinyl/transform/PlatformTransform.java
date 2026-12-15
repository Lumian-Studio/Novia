package xyz.lumian.novia.vinyl.transform;

import org.gradle.api.GradleException;
import xyz.lumian.novia.vinyl.api.Vinyl;
import xyz.lumian.novia.vinyl.descriptor.CodeDescriptor;
import xyz.lumian.novia.vinyl.descriptor.CodeOp;
import xyz.lumian.novia.vinyl.descriptor.ISymbolDescriptor;

import java.lang.classfile.*;
import java.lang.classfile.attribute.ConstantValueAttribute;
import java.lang.classfile.constantpool.MethodRefEntry;
import java.lang.constant.ConstantDescs;
import java.lang.constant.MethodTypeDesc;
import java.lang.reflect.AccessFlag;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Map;



//**********************************************************************************************************************
public class PlatformTransform
    implements ClassTransform
{
    //******************************************************************************************************************
    public static final CodeDescriptor PLATFORM_NATIVE;
    
    //------------------------------------------------------------------------------------------------------------------
    private static final String PLATFORM_NATIVE_NAME = "pnative";
    
    //==================================================================================================================
    static
    {
        final Class<Vinyl> vinyl_class = Vinyl.class;
        
        try
        {
            final Method         pnative      = vinyl_class.getDeclaredMethod(PLATFORM_NATIVE_NAME);
            final MethodTypeDesc pnative_desc = MethodTypeDesc.of(
                pnative.getReturnType().describeConstable().orElseThrow(),
                Arrays.stream(pnative.getParameterTypes())
                    .map(clazz -> clazz.describeConstable().orElseThrow())
                    .toList());
            
            if (!pnative_desc.returnType().equals(ConstantDescs.CD_Object) || pnative_desc.parameterCount() > 0)
            {
                throw new AssertionError("pnative is incompatible");
            }
            
            PLATFORM_NATIVE = CodeDescriptor.ofMethod(
                vinyl_class.describeConstable().orElseThrow(),
                PLATFORM_NATIVE_NAME,
                pnative_desc);
        }
        catch (final Exception ex)
        {
            throw new GradleException(
                "could not initialise Vinyl class transformer, are you sure vinyl-api is on the class-path?",
                ex);
        }
    }
    
    //******************************************************************************************************************
    public static boolean referencesPnative(final ClassModel model)
    {
        final CodeDescriptor    desc   = PlatformTransform.PLATFORM_NATIVE;
        final ISymbolDescriptor symbol = desc.getSymbol();
        
        for (final var e : model.constantPool())
        {
            if (e instanceof MethodRefEntry mre)
            {
                if (
                    mre.owner().asSymbol().equals(desc.getOwner())
                    && mre.name().equalsString(symbol.name())
                    && symbol.test(mre.typeSymbol())
                )
                {
                    return true;
                }
            }
        }
        
        return false;
    }
    
    //******************************************************************************************************************
    private final Map<String, CodeOp> fieldTransforms;
    private final Map<String, CodeOp> methodTransforms;
    private final boolean             initPresent;
    
    //******************************************************************************************************************
    public PlatformTransform(final ClassModel model, final Map<String, CodeOp> fieldTransforms,
                             final Map<String, CodeOp> methodTransforms)
    {
        this.fieldTransforms  = fieldTransforms;
        this.methodTransforms = methodTransforms;
        this.initPresent      = model.methods().stream()
            .anyMatch(mmodel -> mmodel.methodName().equalsString(ConstantDescs.CLASS_INIT_NAME));
    }
    
    //==================================================================================================================
    @Override
    public void accept(final ClassBuilder builder, final ClassElement element)
    {
        if (element instanceof FieldModel fm && this.fieldTransforms.containsKey(fm.fieldName().stringValue()))
        {
            builder.transformField(fm, FieldTransform.dropping(field -> field instanceof ConstantValueAttribute));
            return;
        }
        
        if (element instanceof MethodModel mm)
        {
            if (mm.methodName().equalsString(ConstantDescs.CLASS_INIT_NAME) && !this.fieldTransforms.isEmpty())
            {
                builder.transformMethod(mm, MethodTransform.transformingCode(
                    InitCodeTransform.clinitInjectionTransformer(this.fieldTransforms, mm)));
                return;
            }
            
            final CodeOp transformer = this.methodTransforms.get(mm.methodName().stringValue());
            
            if (transformer != null)
            {
                builder.transformMethod(mm, NativeReplaceTransform.nativeReplaceTransformer(transformer, mm));
                return;
            }
            
            if (mm.code().isPresent())
            {
                builder.transformMethod(mm, MethodTransform.transformingCode(InitCodeTransform.pnativeValidator(mm)));
                return;
            }
        }
        
        builder.with(element);
    }
    
    @Override
    public void atEnd(final ClassBuilder builder)
    {
        if (this.initPresent || this.fieldTransforms.isEmpty())
        {
            return;
        }
        
        // This shouldn't happen, but if it does for some reason we need to initialise
        builder.withMethodBody(ConstantDescs.CLASS_INIT_NAME, ConstantDescs.MTD_void, AccessFlag.STATIC.mask(), (b ->
        {
            for (final var transform : this.fieldTransforms.values())
            {
                transform.build(b);
            }
            
            b.return_();
        }));
    }
}
