package xyz.lumian.novia.vinyl.transform;

import org.gradle.api.GradleException;
import org.jspecify.annotations.Nullable;
import xyz.lumian.novia.vinyl.descriptor.CodeDescriptor;

import java.lang.classfile.FieldModel;
import java.lang.classfile.MethodModel;
import java.lang.constant.ClassDesc;
import java.lang.constant.MethodTypeDesc;



//**********************************************************************************************************************
public class VinylInjectionException
    extends GradleException
{
    //******************************************************************************************************************
    public static class InfoBuilder
    {
        //**************************************************************************************************************
        private final ClassDesc owner;

        @Nullable
        private Throwable throwable = null;
        
        @Nullable
        private CodeDescriptor symbolDescriptor = null;
        
        private int lineNumber = -1;
        
        //**************************************************************************************************************
        private InfoBuilder(final ClassDesc owner) { this.owner = owner; }
        
        //==============================================================================================================
        public InfoBuilder withThrowable(final @Nullable Throwable throwable)
        {
            this.throwable = throwable;
            return this;
        }
        
        public InfoBuilder withField(final FieldModel model)
        {
            this.symbolDescriptor = CodeDescriptor.ofField(model);
            return this;
        }
        
        public InfoBuilder withMethod(final MethodModel model)
        {
            this.symbolDescriptor = CodeDescriptor.ofMethod(model);
            return this;
        }
        
        public InfoBuilder withField(final String name, final ClassDesc type)
        {
            this.symbolDescriptor = CodeDescriptor.ofField(this.owner, name, type);
            return this;
        }
        
        public InfoBuilder withMethod(final String name, final MethodTypeDesc sig)
        {
            this.symbolDescriptor = CodeDescriptor.ofMethod(this.owner, name, sig);
            return this;
        }
        
        public InfoBuilder withLine(final int lineNumber)
        {
            this.lineNumber = lineNumber;
            return this;
        }
        
        //==============================================================================================================
        public String build(final String message)
        {
            final StringBuilder builder = (new StringBuilder(message));
            
            builder
                .append(" (in class ")
                .append(this.owner.packageName()).append('.').append(this.owner.displayName())
            ;
            
            if (this.symbolDescriptor != null || this.lineNumber > -1)
            {
                if (this.lineNumber > -1)
                {
                    builder
                        .append(" at line ")
                        .append(this.lineNumber)
                    ;
                }
                
                if (this.symbolDescriptor != null)
                {
                    builder
                        .append(" for ").append(this.symbolDescriptor.isField() ? "field" : "method").append(": ")
                        .append(this.symbolDescriptor.getSymbol().asString())
                    ;
                }
            }
            
            builder.append(')');
            return builder.toString();
        }
    }
    
    //******************************************************************************************************************
    public static InfoBuilder info(final ClassDesc owner) { return new InfoBuilder(owner); }
    
    //******************************************************************************************************************
    public VinylInjectionException(final String message, final InfoBuilder info)
    {
        super(info.build(message), info.throwable);
    }
}
