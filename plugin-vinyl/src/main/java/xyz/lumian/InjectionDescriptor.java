package xyz.lumian;

import org.gradle.internal.Either;

import javax.lang.model.SourceVersion;
import java.lang.constant.ClassDesc;
import java.lang.constant.MethodTypeDesc;
import java.util.Optional;



//**********************************************************************************************************************
public record InjectionDescriptor(
    ClassDesc                                            classDesc,
    Optional<Either<String, InjectionDescriptor.Method>> injectionName,
    String                                               stringRepresentation
)
{
    //******************************************************************************************************************
    public record Method(
        String         name,
        MethodTypeDesc methodDesc
    ) {}
    
    //******************************************************************************************************************
    public static InjectionDescriptor ofMethod(final String methodDescriptor)
    {
        final int hash_index = methodDescriptor.indexOf('#');
        
        if (hash_index == -1)
        {
            final ClassDesc desc = ClassDesc.ofDescriptor(methodDescriptor);
            return new InjectionDescriptor(desc, Optional.empty(), methodDescriptor);
        }
        
        final ClassDesc desc   = ClassDesc.ofDescriptor(methodDescriptor.substring(0, hash_index));
        final String    method = methodDescriptor.substring(hash_index + 1);
        final int       start  = method.indexOf('(');
        
        if (start == -1)
        {
            throw new RuntimeException("invalid method descriptor: " + method);
        }
        
        final String name = method.substring(0, start);
        
        if (name.isBlank() || !SourceVersion.isIdentifier(name))
        {
            throw new RuntimeException("invalid method descriptor, name is not a valid Java Identifier: " + name);
        }
        
        final MethodTypeDesc desc1 = MethodTypeDesc.ofDescriptor(method.substring(start));
        return new InjectionDescriptor(desc, Optional.of(Either.right(new Method(name, desc1))), methodDescriptor);
    }
    
    public static InjectionDescriptor ofField(final String fieldDescriptor)
    {
        final String[] parts = fieldDescriptor.split("#");
        
        if (parts.length != 2)
        {
            throw new RuntimeException("invalid field, expected a fully qualified field descriptor: "
                                       + fieldDescriptor);
        }
        
        final ClassDesc desc = ClassDesc.ofDescriptor(parts[0]);
        final String    fld  = parts[1];
        
        if (!SourceVersion.isIdentifier(fld))
        {
            throw new RuntimeException("invalid field, not a valid Java Identifier: " + fld);
        }
        
        return new InjectionDescriptor(desc, Optional.of(Either.left(fld)), fieldDescriptor);
    }
    
    //******************************************************************************************************************
    public boolean isTargetingConstructor() { return this.injectionName.isEmpty(); }
}
