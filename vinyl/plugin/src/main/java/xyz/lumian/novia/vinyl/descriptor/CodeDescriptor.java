package xyz.lumian.novia.vinyl.descriptor;

import lombok.Getter;

import javax.lang.model.SourceVersion;
import java.io.*;
import java.lang.classfile.FieldModel;
import java.lang.classfile.MethodModel;
import java.lang.constant.ClassDesc;
import java.lang.constant.ConstantDescs;
import java.lang.constant.MethodTypeDesc;
import java.lang.constant.PackageDesc;
import java.util.Optional;



//**********************************************************************************************************************
public final class CodeDescriptor
    implements Serializable
{
    //******************************************************************************************************************
    public static CodeDescriptor parseMethod(final String methodDescriptor)
    {
        final String[] parts = methodDescriptor.split(" ");
        
        if (parts.length != 3)
        {
            throw new RuntimeException("invalid method descriptor: " + methodDescriptor);
        }
        
        final ClassDesc      cdesc = ClassDesc.ofDescriptor(parts[0]);
        final String         name  = parts[1];
        final MethodTypeDesc mdesc = MethodTypeDesc.ofDescriptor(parts[2]);
        return new CodeDescriptor(cdesc, CodeDescriptor.createMethod(cdesc, name, mdesc), methodDescriptor);
    }
    
    public static CodeDescriptor parseField(final String fieldDescriptor)
    {
        final String[] parts = fieldDescriptor.split(" ");
        
        if (parts.length != 3)
        {
            throw new RuntimeException("invalid field descriptor: " + fieldDescriptor);
        }
        
        final ClassDesc cdesc = ClassDesc.ofDescriptor(parts[0]);
        final String    name  = parts[1];
        final ClassDesc adesc = ClassDesc.ofDescriptor(parts[2]);
        return new CodeDescriptor(cdesc, CodeDescriptor.createField(name, adesc), fieldDescriptor);
    }
    
    public static CodeDescriptor ofMethod(final ClassDesc owner, final String name, final MethodTypeDesc signature)
    {
        final String descriptor = (owner.descriptorString() + ' ' + name + ' ' + signature.descriptorString());
        return new CodeDescriptor(owner, CodeDescriptor.createMethod(owner, name, signature), descriptor);
    }
    
    public static CodeDescriptor ofField(final ClassDesc owner, final String name, final ClassDesc fieldType)
    {
        final String descriptor = (owner.descriptorString() + ' ' + name + ' ' + fieldType.descriptorString());
        return new CodeDescriptor(owner, CodeDescriptor.createField(name, fieldType), descriptor);
    }
    
    public static CodeDescriptor ofMethod(final MethodModel model)
    {
        return CodeDescriptor.ofMethod(
            model.parent().orElseThrow().thisClass().asSymbol(),
            model.methodName().stringValue(),
            model.methodTypeSymbol());
    }
    
    public static CodeDescriptor ofField(final FieldModel model)
    {
        return CodeDescriptor.ofField(
            model.parent().orElseThrow().thisClass().asSymbol(),
            model.fieldName().stringValue(),
            model.fieldTypeSymbol());
    }
    
    //------------------------------------------------------------------------------------------------------------------
    private static FieldDescriptor createField(final String name, final ClassDesc type)
    {
        if (!SourceVersion.isIdentifier(name))
        {
            throw new RuntimeException("invalid field descriptor, name is not a valid Java method name: " + name);
        }
        
        return new FieldDescriptor(name, type);
    }
    
    private static MethodDescriptor createMethod(final ClassDesc owner, final String name, final MethodTypeDesc sig)
    {
        if (name.equals(ConstantDescs.INIT_NAME))
        {
            return new MethodDescriptor.Constructor(sig, owner);
        }
        else
        {
            if (!SourceVersion.isIdentifier(name))
            {
                throw new RuntimeException("invalid method descriptor, name is not a valid Java identifier: " + name);
            }
            
            return new MethodDescriptor.Instance(name, sig);
        }
    }
    
    //******************************************************************************************************************
    @Getter private final     ISymbolDescriptor symbol;
    @Getter private transient ClassDesc         owner;
    
    private transient String fullDescriptor;
    
    //******************************************************************************************************************
    private CodeDescriptor(final ClassDesc owner, final ISymbolDescriptor desc, final String fullDescriptor)
    {
        this.owner          = owner;
        this.symbol         = desc;
        this.fullDescriptor = fullDescriptor;
    }
    
    //==================================================================================================================
    public Optional<PackageDesc> getPackageDesc()
    {
        final String package_name = this.owner.packageName();
        return (!package_name.isBlank() ? Optional.of(PackageDesc.of(package_name)) : Optional.empty());
    }
    
    //==================================================================================================================
    public boolean isMethod() { return (this.symbol.type() == ISymbolDescriptor.Type.METHOD); }
    public boolean isField()  { return (this.symbol.type() == ISymbolDescriptor.Type.FIELD);  }
    
    //==================================================================================================================
    @Override public String toString() { return this.fullDescriptor; }
    
    @Override public int hashCode() { return this.fullDescriptor.hashCode(); }
    
    @Override
    public boolean equals(final Object obj)
    {
        if (obj == this)                                 return true;
        if (!(obj instanceof CodeDescriptor other)) return false;
        return this.fullDescriptor.equals(other.fullDescriptor);
    }
    
    //==================================================================================================================
    @Serial
    private void writeObject(final ObjectOutputStream out)
        throws IOException
    {
        out.defaultWriteObject();
        out.writeUTF(this.owner.descriptorString());
    }
    
    @Serial
    private void readObject(final ObjectInputStream in)
        throws IOException, ClassNotFoundException
    {
        in.defaultReadObject();
        
        final String class_desc = in.readUTF();
        this.owner          = ClassDesc.ofDescriptor(class_desc);
        this.fullDescriptor = (class_desc + this.symbol.asString());
    }
}
