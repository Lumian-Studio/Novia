package xyz.lumian.novia.api.core.serialisation.codec;


import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.*;
import org.apache.commons.lang3.mutable.MutableInt;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.IntStream;



//**********************************************************************************************************************
public class TupleCodec<T>
    implements Codec<List<T>>
{
    //******************************************************************************************************************
    public record CodecWithType<T>(Class<T> codecClass, Codec<T> codec)
    {
        //**************************************************************************************************************
        public <U, V> DataResult<U> tryEncode(final V input, final DynamicOps<U> ops)
        {
            if (!this.codecClass.isAssignableFrom(input.getClass()))
            {
                return DataResult.error(() -> "input %s cannot be encoded as %s"
                    .formatted(input.getClass().getCanonicalName(), this.codecClass.getCanonicalName()));
            }
            
            return this.codec.encodeStart(ops, this.codecClass.cast(input));
        }
    }
    
    //******************************************************************************************************************
    private final List<CodecWithType<? extends T>> codecs;
    
    //******************************************************************************************************************
    public TupleCodec(final List<CodecWithType<? extends T>> codecs) { this.codecs = codecs; }
    
    //==================================================================================================================
    @Override
    public <U> DataResult<Pair<List<T>, U>> decode(final DynamicOps<U> ops, final U input)
    {
        final DataResult<Consumer<Consumer<U>>> list_res = ops.getList(input);
        
        if (list_res.isError())
        {
            return list_res.map(c -> Pair.of(List.of(), input));
        }
        
        final List<T>               result = new ArrayList<>();
        final Consumer<Consumer<U>> list   = list_res.getOrThrow();
        final MutableInt            i      = new MutableInt();
        
        try
        {
            list.accept(sub_input ->
            {
                final int index = i.getAndIncrement();
                
                if (index >= this.codecs.size())
                {
                    throw new IllegalStateException("list has too many elements, expected " + this.codecs.size());
                }
                
                final Codec<? extends T>      sub_codec = this.codecs.get(index).codec();
                final DataResult<? extends T> sub_res   = sub_codec.parse(ops, sub_input);
                
                if (sub_res.isError())
                {
                    throw new IllegalStateException("element at index %s failed to decode, %s"
                        .formatted(index, sub_res.error().orElseThrow().message()));
                }
                
                result.add(sub_res.getOrThrow());
            });
        }
        catch (final IllegalStateException ex)
        {
            return DataResult.error(ex::getMessage);
        }
        
        final int size = i.intValue();
        
        if (size < this.codecs.size())
        {
            return DataResult.error(() -> "list has too few elements, expected " + size);
        }
        
        return DataResult.success(Pair.of(result, input));
    }
    
    @Override
    public <U> DataResult<U> encode(final List<T> input, final DynamicOps<U> ops, final U prefix)
    {
        if (input.size() != this.codecs.size())
        {
            return DataResult.error(() -> "the number of codecs and elements did not match, expected "
                                          + this.codecs.size() + " but got " + input.size());
        }
        
        final ListBuilder<U> builder = ops.listBuilder();
        
        IntStream.range(0, input.size()).forEach(i
            -> builder.add(this.codecs.get(i).tryEncode(input.get(i), ops)));
        
        return builder.build(prefix);
    }
}
