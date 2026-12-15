package xyz.lumian.novia.vinyl.descriptor;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.experimental.Accessors;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serial;
import java.lang.constant.ClassDesc;



//**********************************************************************************************************************
@Getter
@Accessors(fluent = true)
@AllArgsConstructor
public final class FieldDescriptor
    implements
        ISymbolDescriptor,
        IFieldProvider
{
    //******************************************************************************************************************
    private final     String    name;
    private transient ClassDesc adapterType;
    
    //******************************************************************************************************************
    @Override public Type   type()     { return Type.FIELD; }
    @Override public String asString() { return (this.name + ' ' + this.adapterType.descriptorString()); }
    
    //==================================================================================================================
    @Override public boolean test(final ClassDesc descriptor) { return this.adapterType.equals(descriptor); }
    
    //==================================================================================================================
    @Override
    public CodeOp load(final ClassDesc owner)
    {
        return (builder -> builder.getstatic(owner, this.name, this.adapterType));
    }
    
    @Override
    public CodeOp store(final ClassDesc owner)
    {
        return (builder -> builder.putstatic(owner, this.name, this.adapterType));
    }
    
    //==================================================================================================================
    @Serial
    private void writeObject(final ObjectOutputStream out)
        throws IOException
    {
        out.defaultWriteObject();
        out.writeUTF(this.adapterType.descriptorString());
    }
    
    @Serial
    private void readObject(final ObjectInputStream in)
        throws IOException, ClassNotFoundException
    {
        in.defaultReadObject();
        this.adapterType = ClassDesc.ofDescriptor(in.readUTF());
    }
}
