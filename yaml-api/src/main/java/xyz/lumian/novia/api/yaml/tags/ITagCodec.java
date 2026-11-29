package xyz.lumian.novia.api.yaml.tags;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import org.snakeyaml.engine.v2.nodes.Node;
import xyz.lumian.novia.api.yaml.YamlOps;



//**********************************************************************************************************************
public sealed interface ITagCodec<T>
    permits
        ITagCodec.Primitive,
        ITagCodec.Sequence,
        ITagCodec.Dictionary
{
    //******************************************************************************************************************
    sealed interface Primitive<T>
        extends ITagCodec<T>
        permits
        TBool,
        TByte,
        TShort,
        TInt,
        TLong,
        TDouble,
        TFloat,
        TNumber,
        TString
    {
        //**************************************************************************************************************
        @Override
        default <U> U convertTo(final YamlOps inOps, final DynamicOps<U> outOps, final T input)
        {
            return this.create(outOps, input);
        }
        
        //==============================================================================================================
        <U> U create(final DynamicOps<U> outOps, final T input);
    }
    
    //==================================================================================================================
    @FunctionalInterface
    non-sealed interface TBool
         extends Primitive<Boolean>
    {
        //**************************************************************************************************************
        @Override
        default <U> U create(final DynamicOps<U> outOps, final Boolean input) { return outOps.createBoolean(input); }
    }
    
    @FunctionalInterface
    non-sealed interface TByte
         extends Primitive<Byte>
    {
        //**************************************************************************************************************
        @Override
        default <U> U create(final DynamicOps<U> outOps, final Byte input) { return outOps.createByte(input); }
    }
    
    @FunctionalInterface
    non-sealed interface TShort
         extends Primitive<Short>
    {
        //**************************************************************************************************************
        @Override
        default <U> U create(final DynamicOps<U> outOps, final Short input) { return outOps.createShort(input); }
    }
    
    @FunctionalInterface
    non-sealed interface TInt
         extends Primitive<Integer>
    {
        //**************************************************************************************************************
        @Override
        default <U> U create(final DynamicOps<U> outOps, final Integer input) { return outOps.createInt(input); }
    }
    
    @FunctionalInterface
    non-sealed interface TLong
         extends Primitive<Long>
    {
        //**************************************************************************************************************
        @Override
        default <U> U create(final DynamicOps<U> outOps, final Long input) { return outOps.createLong(input); }
    }
    
    @FunctionalInterface
    non-sealed interface TFloat
         extends Primitive<Float>
    {
        //**************************************************************************************************************
        @Override
        default <U> U create(final DynamicOps<U> outOps, final Float input) { return outOps.createFloat(input); }
    }
    
    @FunctionalInterface
    non-sealed interface TDouble
         extends Primitive<Double>
    {
        //**************************************************************************************************************
        @Override
        default <U> U create(final DynamicOps<U> outOps, final Double input) { return outOps.createDouble(input); }
    }
    
    @FunctionalInterface
    non-sealed interface TString
         extends Primitive<String>
    {
        //**************************************************************************************************************
        @Override
        default <U> U create(final DynamicOps<U> outOps, final String input) { return outOps.createString(input); }
    }
    
    @FunctionalInterface
    non-sealed interface TNumber
         extends Primitive<Number>
    {
        //**************************************************************************************************************
        @Override
        default <U> U create(final DynamicOps<U> outOps, final Number input) { return outOps.createNumeric(input); }
    }
    
    //==================================================================================================================
    @FunctionalInterface
    non-sealed interface Sequence
         extends ITagCodec<YamlOps.YamlSequence>
    {
        //**************************************************************************************************************
        @Override
        default <U> U convertTo(final YamlOps inOps, final DynamicOps<U> outOps,
                                final YamlOps.YamlSequence input)
        {
            return outOps.createList(input.stream().map(node -> inOps.convertTo(outOps, node)));
        }
    }
    
    @FunctionalInterface
    non-sealed interface Dictionary
         extends ITagCodec<YamlOps.YamlDictionary>
    {
        //**************************************************************************************************************
        @Override
        default <U> U convertTo(final YamlOps inOps, final DynamicOps<U> outOps,
                                final YamlOps.YamlDictionary input)
        {
            return outOps.createMap(input.entrySet().stream().map(e -> Pair.of(
                inOps.convertTo(outOps, e.getKey()),
                inOps.convertTo(outOps, e.getValue()))));
        }
    }
    
    //******************************************************************************************************************
    DataResult<T> parse(Node input);
    <U> U convertTo(YamlOps inOps, DynamicOps<U> outOps, T input);
}
