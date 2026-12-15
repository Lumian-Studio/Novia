package xyz.lumian.novia.vinyl.transform;

import com.google.common.collect.Sets;
import org.apache.commons.lang3.mutable.MutableInt;
import org.jspecify.annotations.Nullable;
import xyz.lumian.novia.vinyl.api.Vinyl;
import xyz.lumian.novia.vinyl.descriptor.CodeOp;
import xyz.lumian.novia.vinyl.util.DescriptorUtil;

import java.lang.classfile.*;
import java.lang.classfile.instruction.FieldInstruction;
import java.lang.classfile.instruction.InvokeInstruction;
import java.lang.classfile.instruction.LineNumber;
import java.lang.classfile.instruction.TypeCheckInstruction;
import java.lang.constant.ClassDesc;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;



//**********************************************************************************************************************
class InitCodeTransform
    implements CodeTransform
{
    //******************************************************************************************************************
    /// Creates a method body validator that verifies that there is no [Vinyl#pnative()] calls outside its intended
    /// scope.
    /// @param model The method model that is being processed
    public static CodeTransform pnativeValidator(final MethodModel model)
    {
        return CodeTransform.ofStateful(() ->
        {
            final MutableInt line = new MutableInt(-1);
            
            return ((builder, element) ->
            {
                if (element instanceof LineNumber li)
                {
                    line.setValue(li.line());
                }
                
                if (
                    element instanceof InvokeInstruction ii
                    && DescriptorUtil.doesStaticInvokeDescriptor(ii, PlatformTransform.PLATFORM_NATIVE)
                )
                {
                    throw new VinylInjectionException(
                        "encountered rogue pnative call without injection point",
                        VinylInjectionException.info(model.parent().orElseThrow().thisClass().asSymbol())
                            .withLine(line.intValue())
                            .withMethod(model));
                }
                
                builder.with(element);
            });
        });
    }
    
    public static CodeTransform clinitInjectionTransformer(final Map<String, CodeOp> transformers,
                                                           final MethodModel         model)
    {
        return new InitCodeTransform(transformers, model);
    }
    
    //==================================================================================================================
    private static @Nullable FieldInstruction getFieldIfValid(final ClassDesc owner, final CodeElement element)
    {
        if (
            element instanceof FieldInstruction fi
            && fi.opcode() == Opcode.PUTSTATIC
            && fi.owner().asSymbol().equals(owner)
        )
        {
            return fi;
        }
        
        return null;
    }
    
    //******************************************************************************************************************
    private final Map<String, CodeOp> transformers;
    private final Set<String>         uninitialised;
    private final ClassDesc           owner;
    
    private boolean startExpression;
    private int     lastLine    = -1;
    private int     lastPnative = -1;
    
    //******************************************************************************************************************
    private InitCodeTransform(final Map<String, CodeOp> transformers, final MethodModel methodModel)
    {
        this.owner         = methodModel.parent().orElseThrow().thisClass().asSymbol();
        this.transformers  = transformers;
        this.uninitialised = Sets.difference(transformers.keySet(), methodModel.code().orElseThrow().elementStream()
            .flatMap(elm ->
            {
                final FieldInstruction field = InitCodeTransform.getFieldIfValid(owner, elm);
                
                if (field == null)
                {
                    return Stream.empty();
                }
                
                return Stream.of(field.name().stringValue());
            })
            .collect(Collectors.toSet())
        );
    }
    
    //==================================================================================================================
    @Override
    public void atStart(final CodeBuilder builder)
    {
        if (this.uninitialised.isEmpty())
        {
            return;
        }
        
        // This shouldn't happen, but if it does for some reason we need to initialise
        for (final var field : this.uninitialised)
        {
            this.transformers.get(field).build(builder);
        }
    }
    
    @Override
    public void accept(final CodeBuilder builder, final CodeElement element)
    {
        if (this.startExpression)
        {
            if (element instanceof TypeCheckInstruction tci && tci.opcode() == Opcode.CHECKCAST)
            {
                return;
            }
            
            if (element instanceof LineNumber ln)
            {
                this.lastLine = ln.line();
                builder.with(element);
                return;
            }
            
            final FieldInstruction fi = InitCodeTransform.getFieldIfValid(this.owner, element);
            
            if (fi != null)
            {
                final String name = fi.name().stringValue();
                final CodeOp op   = this.transformers.get(name);
                
                if (op == null)
                {
                    throw new VinylInjectionException(
                        "encountered pnative on non-injected field",
                        this.createInfo().withField(fi.name().stringValue(), fi.typeSymbol()));
                }
                
                op.build(builder);
                this.startExpression = false;
                
                return;
            }
            
            throw new VinylInjectionException("encountered invalid usage of pnative", this.createInfo());
        }
        
        final FieldInstruction fi = InitCodeTransform.getFieldIfValid(this.owner, element);
        
        if (fi != null && this.transformers.containsKey(fi.name().stringValue()))
        {
            throw new VinylInjectionException(
                "encountered field injection with missing pnative initialiser",
                this.createInfo().withField(fi.name().stringValue(), fi.typeSymbol()));
        }
        
        // we told our users we need the pnative initialisation, otherwise this won't work
        if (
            element instanceof InvokeInstruction ii
            && DescriptorUtil.doesStaticInvokeDescriptor(ii, PlatformTransform.PLATFORM_NATIVE)
        )
        {
            this.startExpression = true;
            this.lastPnative     = this.lastLine;
            
            return;
        }
        
        if (element instanceof LineNumber ln)
        {
            this.lastLine = ln.line();
        }
        
        builder.with(element);
    }
    
    @Override
    public void atEnd(final CodeBuilder builder)
    {
        if (this.startExpression)
        {
            throw new VinylInjectionException(
                "encountered rogue pnative call",
                this.createInfo().withLine(this.lastPnative));
        }
    }
    
    //==================================================================================================================
    private VinylInjectionException.InfoBuilder createInfo()
    {
        return VinylInjectionException.info(this.owner)
            .withLine(this.lastLine);
    }
}
