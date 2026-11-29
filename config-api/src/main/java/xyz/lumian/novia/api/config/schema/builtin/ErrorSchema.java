package xyz.lumian.novia.api.config.schema.builtin;

import com.mojang.serialization.DataResult;
import xyz.lumian.novia.api.config.schema.IPropertySchema;

import java.util.function.Function;



//**********************************************************************************************************************
public record ErrorSchema<T>(Function<T, String> message)
    implements IPropertySchema<T>
{
    //******************************************************************************************************************
    @Override
    public DataResult<T> validateValue(final T value)
    {
        return this.compileError(value, (() -> this.message.apply(value)));
    }
}
