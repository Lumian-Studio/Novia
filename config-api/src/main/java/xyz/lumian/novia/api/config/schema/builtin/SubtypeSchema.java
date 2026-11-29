package xyz.lumian.novia.api.config.schema.builtin;

import com.mojang.serialization.DataResult;
import xyz.lumian.novia.api.config.schema.IPropertySchema;

import java.util.Optional;



//**********************************************************************************************************************
public record SubtypeSchema<T>(
    Class<? extends T>           typeClass,
    Optional<IPropertySchema<T>> additionalSchema
) implements IPropertySchema<T>
{
    //******************************************************************************************************************
    @Override
    public DataResult<T> validateValue(final T value)
    {
        final Class<?> obj_class = value.getClass();
        
        if (!this.typeClass.isAssignableFrom(obj_class))
        {
            return this.compileError(value, (() -> "not a subtype of " + obj_class.getCanonicalName()));
        }
        
        return this.additionalSchema
            .map(schema -> schema.validateValue(value))
            .orElseGet(() -> DataResult.success(value));
    }
}
