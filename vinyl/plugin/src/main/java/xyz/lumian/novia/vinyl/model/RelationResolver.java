package xyz.lumian.novia.vinyl.model;

import org.jspecify.annotations.Nullable;

import java.lang.classfile.ClassModel;
import java.lang.classfile.constantpool.ClassEntry;
import java.lang.constant.ClassDesc;
import java.lang.constant.ConstantDescs;
import java.util.*;



//**********************************************************************************************************************
@FunctionalInterface
public interface RelationResolver
{
    //******************************************************************************************************************
    @Nullable ClassModel lookup(ClassDesc desc);
    
    //==================================================================================================================
    default boolean isAssignable(final ClassDesc toAssign, final ClassDesc assignFrom)
    {
        if (toAssign.equals(assignFrom))                        return true;
        if (toAssign.isPrimitive() || assignFrom.isPrimitive()) return false;
        if (toAssign.equals(ConstantDescs.CD_Object))           return true;
        
        if (toAssign.isArray() || assignFrom.isArray())
        {
            if (toAssign.isArray() != assignFrom.isArray()) return false;
            return this.isAssignable(toAssign.componentType(), assignFrom.componentType());
        }
        
        final ClassModel model = this.lookup(assignFrom);
        
        if (model == null)
        {
            return false;
        }
        
        final Set<ClassDesc>    visited = new HashSet<>(2);
        final Queue<ClassEntry> queue   = new ArrayDeque<>(2);
        model.superclass()
            .filter(e -> e.asSymbol().equals(ConstantDescs.CD_Object))
            .ifPresent(queue::add);
        queue.addAll(model.interfaces());
        
        ClassEntry c;
        
        while ((c = queue.poll()) != null)
        {
            final ClassDesc desc = c.asSymbol();
            
            if (!visited.add(desc))    continue;
            if (desc.equals(toAssign)) return true;
            
            final ClassModel model1 = this.lookup(desc);
            
            if (model1 != null)
            {
                final ClassEntry super_type = model1.superclass().orElse(null);
                
                if (super_type != null && !super_type.asSymbol().equals(ConstantDescs.CD_Object))
                {
                    queue.add(super_type);
                }
                
                queue.addAll(model1.interfaces());
            }
        }
        
        return false;
    }
}
