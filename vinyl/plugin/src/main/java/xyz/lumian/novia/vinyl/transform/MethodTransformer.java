package xyz.lumian.novia.vinyl.transform;

import lombok.Getter;
import org.apache.commons.lang3.mutable.MutableInt;
import org.gradle.api.GradleException;
import xyz.lumian.novia.vinyl.descriptor.*;
import xyz.lumian.novia.vinyl.model.RelationResolver;
import xyz.lumian.novia.vinyl.model.TargetModel;

import java.lang.classfile.CodeBuilder;
import java.lang.classfile.TypeKind;
import java.lang.constant.ClassDesc;
import java.lang.constant.ConstantDescs;
import java.lang.reflect.AccessFlag;
import java.util.ArrayList;
import java.util.List;



//**********************************************************************************************************************
public class MethodTransformer
    implements CodeOp
{
    //******************************************************************************************************************
    @Getter private final CodeDescriptor point;
    @Getter private final TargetModel    target;
    
    private final CodeOp codeOp;
    
    //******************************************************************************************************************
    public MethodTransformer(final CodeDescriptor point, final TargetModel target, final RelationResolver relations)
    {
        if (!point.isMethod())
        {
            throw new GradleException("not a method: " + point);
        }
        
        this.point  = point;
        this.target = target;
        
        final ISymbolDescriptor p_symbol = point.getSymbol();
        final ClassDesc[]       pars     = ((MethodDescriptor) p_symbol).methodDesc().parameterArray();
        final MutableInt        slot     = new MutableInt();
        final List<CodeOp>      par_ops  = new ArrayList<>();
        
        for (final var par : pars)
        {
            final TypeKind kind  = TypeKind.from(par);
            final int      slot_ = slot.getAndAdd(kind.slotSize());
            par_ops.add(b -> b.loadLocal(kind, slot_));
        }
        
        final boolean is_interface = this.target.model().parent()
            .map(m -> m.flags().has(AccessFlag.INTERFACE))
            .orElseThrow(() -> new GradleException("unknown method model"));
        CodeOp op = ((MethodDescriptor) target.descriptor().getSymbol())
            .invoke(target.descriptor().getOwner(), is_interface, par_ops);
        
        final ClassDesc p_adapter = p_symbol.adapterType();
        final ClassDesc t_adapter = target.descriptor().getSymbol().adapterType();
        
        if (p_adapter.equals(ConstantDescs.CD_void))
        {
            final int slot_size = TypeKind.from(t_adapter).slotSize();
            
            if (slot_size > 0)
            {
                op = op.then(slot_size == 1 ? CodeBuilder::pop : CodeBuilder::pop2);
            }
        }
        else if (!relations.isAssignable(p_adapter, t_adapter))
        {
            op = op.then(b -> b.checkcast(p_adapter));
        }
        
        final TypeKind ret_kind = TypeKind.from(p_adapter);
        this.codeOp = op.then(b -> b.return_(ret_kind));
    }
    
    //==================================================================================================================
    @Override public CodeBuilder build(final CodeBuilder builder) { return this.codeOp.build(builder); }
}
