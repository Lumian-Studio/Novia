/**
           .-----------------. .----------------.  .----------------.  .----------------.  .----------------.
          | .--------------. || .--------------. || .--------------. || .--------------. || .--------------. |
          | | ____  _____  | || |     ____     | || | ____   ____  | || |     _____    | || |      __      | |
          | ||_   \|_   _| | || |   .'    `.   | || ||_  _| |_  _| | || |    |_   _|   | || |     /  \     | |
          | |  |   \ | |   | || |  /  .--.  \  | || |  \ \   / /   | || |      | |     | || |    / /\ \    | |
          | |  | |\ \| |   | || |  | |    | |  | || |   \ \ / /    | || |      | |     | || |   / ____ \   | |
          | | _| |_\   |_  | || |  \  `--'  /  | || |    \ ' /     | || |     _| |_    | || | _/ /    \ \_ | |
          | ||_____|\____| | || |   `.____.'   | || |     \_/      | || |    |_____|   | || ||____|  |____|| |
          | |              | || |              | || |              | || |              | || |              | |
          | '--------------' || '--------------' || '--------------' || '--------------' || '--------------' |
           '----------------'  '----------------'  '----------------'  '----------------'  '----------------'

    MIT License

    Copyright (c) 2025 Lumian Studio

    Permission is hereby granted, free of charge, to any person obtaining a copy
    of this software and associated documentation files (the "Software"), to deal
    in the Software without restriction, including without limitation the rights
    to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
    copies of the Software, and to permit persons to whom the Software is
    furnished to do so, subject to the following conditions:

    The above copyright notice and this permission notice shall be included in all
    copies or substantial portions of the Software.

    THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
    IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
    FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
    AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
    LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
    OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
    SOFTWARE.
 */
package xyz.lumian.novia.api.config.schema.builtin;

import com.google.common.collect.ImmutableMap;
import com.mojang.serialization.DataResult;
import xyz.lumian.novia.api.config.schema.IPropertySchema;

import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;



//**********************************************************************************************************************
public record PatternMapSchema<T>(
    ImmutableMap<Pattern, IPropertySchema<T>> patternProperties,
    Optional<IPropertySchema<T>>              additionalProperties
) implements IPropertySchema<Map<String, T>>
{
    //******************************************************************************************************************
    public PatternMapSchema(final ImmutableMap<Pattern, IPropertySchema<T>> patternProperties,
                            final IPropertySchema<T>                        additionalProperties)
    {
        this(patternProperties, Optional.of(additionalProperties));
    }
    
    public PatternMapSchema(final ImmutableMap<Pattern, IPropertySchema<T>> patternProperties)
    {
        this(patternProperties, Optional.of(new SuccessSchema<>()));
    }
    
    public PatternMapSchema(final Map<Pattern, IPropertySchema<T>> patternProperties,
                            final IPropertySchema<T>               additionalProperties)
    {
        this(ImmutableMap.copyOf(patternProperties), Optional.of(additionalProperties));
    }
    
    public PatternMapSchema(final Map<Pattern, IPropertySchema<T>> patternProperties)
    {
        this(ImmutableMap.copyOf(patternProperties), Optional.of(new SuccessSchema<>()));
    }
    
    //==================================================================================================================
    @Override
    public DataResult<Map<String, T>> validateValue(final Map<String, T> value)
    {
        for (final var entry : value.entrySet())
        {
            final String key      = entry.getKey();
            final T      property = entry.getValue();
            
            final Map<Pattern, IPropertySchema<T>> matching = this.patternProperties.entrySet().stream()
                .filter(e -> e.getKey().matcher(key).matches())
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
            
            if (matching.isEmpty())
            {
                if (this.additionalProperties.isPresent())
                {
                    final DataResult<T> additional_result = this.additionalProperties.orElseThrow()
                        .validateValue(property);
                    
                    return (additional_result.isSuccess()
                        ? DataResult.success(value)
                        : this.compileError(
                            value,
                           (() -> "key '%s' did not match any pattern, "
                            + "value did not match additional properties schema")));
                }
                
                return this.compileError(value, (() -> "none of property patterns match key '" + key + '\''));
            }
            
            if (matching.values().stream().noneMatch(schema -> schema.validateValue(property).isSuccess()))
            {
                return this.compileError(value, (() -> "none of schemas match property '" + entry.getKey() + '\''));
            }
        }
        
        return DataResult.success(value);
    }
}
