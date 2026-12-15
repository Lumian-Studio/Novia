package xyz.lumian.novia.vinyl.descriptor;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.experimental.Accessors;
import org.gradle.api.GradleException;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serial;
import java.lang.constant.ClassDesc;
import java.lang.constant.ConstantDescs;
import java.lang.constant.MethodTypeDesc;
import java.util.Collection;



//**********************************************************************************************************************
public sealed interface MethodDescriptor
    extends
        ISymbolDescriptor,
        IMethodProvider
    permits
        MethodDescriptor.Constructor,
        MethodDescriptor.Instance
{
    //******************************************************************************************************************
    @Getter
    @Accessors(fluent = true)
    @AllArgsConstructor
    final class Constructor
        implements MethodDescriptor
    {
        //**************************************************************************************************************
        private transient MethodTypeDesc methodDesc;
        private transient ClassDesc      adapterType;
        
        //**************************************************************************************************************
        @Override public String  name()          { return ConstantDescs.INIT_NAME; }
        @Override public boolean isConstructor() { return true; }
        
        //==============================================================================================================
        @Override
        public CodeOp invoke(final ClassDesc owner, final boolean isInterface, final Collection<CodeOp> params)
        {
            return (builder ->
            {
                builder.new_(this.adapterType());
                builder.dup();
                
                if (this.methodDesc.parameterCount() > 0)
                {
                    if (this.methodDesc.parameterCount() != params.size())
                    {
                        throw new GradleException("argument instructions do not match method descriptor");
                    }
                    
                    for (final var par : params) par.build(builder);
                }
                
                return builder.invokespecial(this.adapterType, this.name(), this.methodDesc, isInterface);
            });
        }
        
        //==============================================================================================================
        @Serial
        private void writeObject(final ObjectOutputStream out)
            throws IOException
        {
            out.writeUTF(this.methodDesc .descriptorString());
            out.writeUTF(this.adapterType.descriptorString());
        }
        
        @Serial
        private void readObject(final ObjectInputStream in)
            throws IOException, ClassNotFoundException
        {
            this.methodDesc  = MethodTypeDesc.ofDescriptor(in.readUTF());
            this.adapterType = ClassDesc     .ofDescriptor(in.readUTF());
        }
    }
    
    @Getter
    @Accessors(fluent = true)
    @AllArgsConstructor
    final class Instance
        implements MethodDescriptor
    {
        //**************************************************************************************************************
        private final     String         name;
        private transient MethodTypeDesc methodDesc;
        
        //**************************************************************************************************************
        @Override public boolean isConstructor() { return false; }
        
        //==============================================================================================================
        @Override
        public CodeOp invoke(final ClassDesc owner, final boolean isInterface, final Collection<CodeOp> params)
        {
            return (builder ->
            {
                if (this.methodDesc.parameterCount() > 0)
                {
                    if (this.methodDesc.parameterCount() != params.size())
                    {
                        throw new GradleException("argument instructions do not match method descriptor");
                    }
                    
                    for (final var par : params) par.build(builder);
                }
                
                return builder.invokestatic(owner, this.name, this.methodDesc, isInterface);
            });
        }
        
        //==============================================================================================================
        @Serial
        private void writeObject(final ObjectOutputStream out)
            throws IOException
        {
            out.defaultWriteObject();
            out.writeUTF(this.methodDesc.descriptorString());
        }
        
        @Serial
        private void readObject(final ObjectInputStream in)
            throws IOException, ClassNotFoundException
        {
            in.defaultReadObject();
            this.methodDesc = MethodTypeDesc.ofDescriptor(in.readUTF());
        }
    }
    
    //******************************************************************************************************************
    MethodTypeDesc methodDesc();
    boolean isConstructor();
    
    //==================================================================================================================
    @Override default ISymbolDescriptor.Type type() { return ISymbolDescriptor.Type.METHOD; }
    @Override default ClassDesc adapterType() { return this.methodDesc().returnType(); }
    @Override default String asString() { return (this.name() + ' ' + this.methodDesc().descriptorString()); }
    
    //==================================================================================================================
    @Override default boolean test(final MethodTypeDesc descriptor) { return this.methodDesc().equals(descriptor); }
}
