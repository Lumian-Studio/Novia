package xyz.lumian.novia.api.core.util;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import xyz.lumian.novia.api.core.serialisation.Value;
import xyz.lumian.novia.api.core.serialisation.ValueOps;



//**********************************************************************************************************************
public class CodecUtil
{
    //******************************************************************************************************************
    public static <T> DataResult<T> deepCopy(final T value, final Codec<T> codec)
    {
        final DataResult<Value> result = codec.encodeStart(ValueOps.INSTANCE, value);
        
        if (result.isError())
        {
            return DataResult.error(() -> "codec could not encode value '" + value + "'");
        }
        
        return codec.parse(ValueOps.INSTANCE, result.getOrThrow());
    }
}
