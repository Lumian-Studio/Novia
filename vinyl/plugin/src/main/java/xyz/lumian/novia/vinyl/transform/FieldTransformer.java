package xyz.lumian.novia.vinyl.transform;

import lombok.Getter;
import org.gradle.api.GradleException;
import xyz.lumian.novia.vinyl.descriptor.CodeOp;
import xyz.lumian.novia.vinyl.descriptor.FieldDescriptor;
import xyz.lumian.novia.vinyl.descriptor.CodeDescriptor;
import xyz.lumian.novia.vinyl.descriptor.MethodDescriptor;
import xyz.lumian.novia.vinyl.model.TargetModel;

import java.lang.classfile.CodeBuilder;
import java.lang.constant.ConstantDescs;
import java.lang.reflect.AccessFlag;
import java.util.List;



//**********************************************************************************************************************
public class FieldTransformer
    implements CodeOp
{
    //******************************************************************************************************************
    @Getter private final CodeDescriptor point;
    @Getter private final TargetModel    target;
    
    private final CodeOp fieldOp;
    
    //******************************************************************************************************************
    public FieldTransformer(final CodeDescriptor point, final TargetModel target)
    {
        if (!point.isField())
        {
            throw new GradleException("not a field: " + point);
        }
        
        this.point  = point;
        this.target = target;
        
        final CodeDescriptor   descriptor = target.descriptor();
        final MethodDescriptor method     = (MethodDescriptor) descriptor.getSymbol();
        
        if (method.adapterType().equals(ConstantDescs.CD_void))
        {
            throw new GradleException("method descriptor does not return a value: " + method.asString());
        }
        
        final boolean is_interface = this.target.model().parent()
            .map(m -> m.flags().has(AccessFlag.INTERFACE))
            .orElseThrow(() -> new GradleException("unknown method model"));
        
        this.fieldOp = method
            .invoke(descriptor.getOwner(), is_interface, List.of())
            .then(((FieldDescriptor) this.point.getSymbol()).store(this.point.getOwner()));
    }
    
    //==================================================================================================================
    @Override public CodeBuilder build(final CodeBuilder builder) { return this.fieldOp.build(builder); }
}
