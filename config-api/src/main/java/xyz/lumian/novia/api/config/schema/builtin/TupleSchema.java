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

import com.google.common.collect.ImmutableList;
import com.mojang.serialization.DataResult;
import xyz.lumian.novia.api.config.schema.IPropertySchema;

import java.util.*;



//**********************************************************************************************************************
public record TupleSchema<T>(ImmutableList<IPropertySchema<T>> schemas)
    implements IPropertySchema<List<T>>
{
    //******************************************************************************************************************
    public TupleSchema(final Collection<IPropertySchema<T>> schemas) { this(ImmutableList.copyOf(schemas)); }
    
    @SafeVarargs
    public TupleSchema(final IPropertySchema<T> ...schemas) { this(ImmutableList.copyOf(schemas)); }
    
    //==================================================================================================================
    @Override
    public DataResult<List<T>> validateValue(final List<T> value)
    {
        if (this.schemas.size() != value.size())
        {
            return this.compileError(value, (() -> "insufficient tuple elements, expected %s but got %s"
                .formatted(this.schemas.size(), value.size())));
        }
        
        for (int i = 0; i < this.schemas.size(); i++)
        {
            final DataResult<?> result = this.schemas.get(i).validateValue(value.get(i));
            
            if (result.isError())
            {
                final int pos = (i + 1);
                return this.compileError(value, (() -> "tuple element at index %s did not match schema"
                    .formatted(pos)));
            }
        }
        
        return DataResult.success(value);
    }
}
