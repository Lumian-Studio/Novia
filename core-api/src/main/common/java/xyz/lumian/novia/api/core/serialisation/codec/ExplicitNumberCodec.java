package xyz.lumian.novia.api.core.serialisation.codec;

import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.codecs.PrimitiveCodec;

import java.util.function.Function;



//**********************************************************************************************************************
public class ExplicitNumberCodec<N extends Number>
    implements PrimitiveCodec<N>
{
    //******************************************************************************************************************
    private final Function<Number, N> getter;
    
    //******************************************************************************************************************
    public ExplicitNumberCodec(final Function<Number, N> getter) { this.getter = getter; }
    
    //==================================================================================================================
    @Override
    public <T> DataResult<N> read(final DynamicOps<T> ops, final T input)
    {
        return ops.getNumberValue(input).map(this.getter);
    }
    
    @Override public <T> T write(final DynamicOps<T> ops, final N value) { return ops.createNumeric(value); }
}
