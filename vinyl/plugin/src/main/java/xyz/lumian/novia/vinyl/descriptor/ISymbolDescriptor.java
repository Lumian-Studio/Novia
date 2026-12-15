package xyz.lumian.novia.vinyl.descriptor;

import java.io.Serializable;
import java.lang.constant.ClassDesc;
import java.lang.constant.MethodTypeDesc;



//**********************************************************************************************************************
public sealed interface ISymbolDescriptor
    extends Serializable
    permits
        MethodDescriptor,
        FieldDescriptor
{
    //******************************************************************************************************************
    enum Type
    {
        METHOD,
        FIELD,
        ;
    }
    
    //******************************************************************************************************************
    Type type();
    
    /// Gets the name of the symbol.
    String name();
    
    /// {@return the symbol as a descriptor string}
    String asString();
    
    /// Gets the type that symbols can be connected with.
    /// For a method this is the return type, for a field this is the type of the field.
    ClassDesc adapterType();
    
    //==================================================================================================================
    /// Tests whether this symbol is a method and that it matches the given method descriptor.
    default boolean test(MethodTypeDesc methodDesc) { return false; }
    
    /// Tests whether this symbol is a field and that it matches the given class type.
    default boolean test(ClassDesc fieldDesc) { return false; }
}
