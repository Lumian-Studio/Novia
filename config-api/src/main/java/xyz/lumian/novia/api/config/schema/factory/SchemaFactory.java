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
package xyz.lumian.novia.api.config.schema.factory;

import org.intellij.lang.annotations.Language;
import xyz.lumian.novia.api.config.schema.IPropertySchema;
import xyz.lumian.novia.api.config.schema.builtin.*;

import java.util.*;
import java.util.function.Function;
import java.util.regex.Pattern;



//**********************************************************************************************************************
public class SchemaFactory
{
    //******************************************************************************************************************
    // STRING SCHEMAS
    public static PatternSchema patternSchema(@Language("RegExp") final String pattern)
    {
        return new PatternSchema(Pattern.compile(pattern));
    }
    
    public static PatternSchema patternSchema(final Pattern pattern) { return new PatternSchema(pattern); }
    
    //==================================================================================================================
    // NUMBER SCHEMAS
    public static <T extends Number & Comparable<T>> RangeSchema<T> rangeSchema(final T start, final T end)
    {
        return new RangeSchema<>(start, end);
    }
    
    //==================================================================================================================
    // LIST SCHEMAS
    @SafeVarargs
    public static <T> TupleSchema<T> tupleSchema(final IPropertySchema<T> ...schemas)
    {
        return new TupleSchema<>(schemas);
    }
    
    public static <T> TupleSchema<T> tupleSchema(final Collection<IPropertySchema<T>> schemas)
    {
        return new TupleSchema<>(schemas);
    }
    
    //==================================================================================================================
    // MAP SCHEMAS
    public static <T> PatternMapSchema<T> patternMapSchema(
        final Map<Pattern, IPropertySchema<T>> patternProperties
    )
    {
        return new PatternMapSchema<>(patternProperties);
    }
    
    //==================================================================================================================
    // VARIANT SCHEMAS
    public static <T> ConstantSchema<T> constantSchema(final T constant) { return new ConstantSchema<>(constant); }
    
    @SafeVarargs
    public static <E extends Enum<E>> EnumSchema<E> enumSchema(final E ...values)
    {
        return new EnumSchema<>(List.of(values));
    }
    
    public static <E extends Enum<E>> EnumSchema<E> enumSchema(final Collection<E> values)
    {
        return new EnumSchema<>(values);
    }
    
    public static <E extends Enum<E>> EnumSchema<E> enumSchema(final Class<E> enumClass)
    {
        return new EnumSchema<>(EnumSet.allOf(enumClass));
    }
}
