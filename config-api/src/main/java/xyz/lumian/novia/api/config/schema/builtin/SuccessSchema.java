package xyz.lumian.novia.api.config.schema.builtin;

import com.mojang.serialization.DataResult;
import xyz.lumian.novia.api.config.schema.IPropertySchema;



//**********************************************************************************************************************
public class SuccessSchema<T>
    implements IPropertySchema<T>
{
    //******************************************************************************************************************
    @Override public DataResult<T> validateValue(final T value) { return DataResult.success(value); }
}
