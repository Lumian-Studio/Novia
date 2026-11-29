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
import java.util.function.BiPredicate;



//**********************************************************************************************************************
public record EnumSchema<T>(
    ImmutableList<T>  allowed,
    BiPredicate<T, T> comparator
) implements IPropertySchema<T>
{
    //******************************************************************************************************************
    public EnumSchema(final BiPredicate<T, T> comparator, final Collection<T> allowed)
    {
        this(ImmutableList.copyOf(allowed), comparator);
    }
    
    @SafeVarargs
    public EnumSchema(BiPredicate<T, T> comparator, T ...allowed) { this(ImmutableList.copyOf(allowed), comparator); }
    
    public EnumSchema(final ImmutableList<T> allowed) { this(allowed, Objects::equals); }
    
    public EnumSchema(final Collection<T> allowed) { this(ImmutableList.copyOf(allowed)); }
    
    @SafeVarargs
    public EnumSchema(T ...allowed) { this(ImmutableList.copyOf(allowed)); }
    
    //==================================================================================================================
    @Override
    public DataResult<T> validateValue(final T value)
    {
        return (this.allowed.stream().anyMatch(val -> this.comparator.test(val, value))
            ? DataResult.success(value)
            : this.compileError(value, (() -> "must be any of ["
                + String.join(", ", this.allowed.stream().map(Object::toString).toList()) + ']')));
    }
}
