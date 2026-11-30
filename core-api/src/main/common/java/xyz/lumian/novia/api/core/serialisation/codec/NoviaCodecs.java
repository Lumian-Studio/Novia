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
package xyz.lumian.novia.api.core.serialisation.codec;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.*;
import com.mojang.serialization.codecs.PrimitiveCodec;
import xyz.lumian.novia.api.core.util.NumberType;

import java.util.*;
import java.util.function.BiPredicate;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;



//**********************************************************************************************************************
/// Provides a number of useful DataFixerUpper codecs that Minecraft does not.
public abstract class NoviaCodecs
{
    //******************************************************************************************************************
    /// Provides a generic number codec that encodes/decodes any scalar number type.
    public static final PrimitiveCodec<Number> NUMBER;
    
    /// Provides a codec for parsing/serialising regex pattern objects.
    public static final Codec<Pattern> PATTERN = Codec.of(
        Codec.STRING.comap(Pattern::pattern),
        Codec.STRING.flatMap(str ->
        {
            try
            {
                return DataResult.success(Pattern.compile(str));
            }
            catch (final PatternSyntaxException e)
            {
                return DataResult.error(() -> "Invalid regular expression '" + str + "'");
            }
        }));
    
    //==================================================================================================================
    static
    {
        NUMBER = new PrimitiveCodec<>()
        {
            @Override
            public <T> DataResult<Number> read(final DynamicOps<T> ops, final T input)
            {
                return ops.getNumberValue(input);
            }

            @Override
            public <T> T write(final DynamicOps<T> ops, final Number value)
            {
                return switch (NumberType.of(value))
                {
                    case BYTE       -> ops.createByte   (value.byteValue());
                    case SHORT      -> ops.createShort  (value.shortValue());
                    case INT        -> ops.createInt    (value.intValue());
                    case LONG       -> ops.createLong   (value.longValue());
                    case FLOAT      -> ops.createFloat  (value.floatValue());
                    case DOUBLE     -> ops.createDouble (value.doubleValue());
                    case NON_SCALAR -> ops.createNumeric(value);
                };
            }

            @Override public String toString() { return "NumberScalar"; }
        };
    }
    
    //******************************************************************************************************************
    public static <N extends Number> ExplicitNumberCodec<N> explicitNumber(final Function<Number, N> converter)
    {
        return new ExplicitNumberCodec<>(converter);
    }
    
    /// Creates an enumeration codec for the given enum class.
    /// @param enumClass  The class of the enum
    /// @param ignoreCase Whether the string representation of an enum constant does not care about case sensitivity
    /// @return The enum codec
    public static <E extends Enum<E>> Codec<E> namedEnum(final Class<E> enumClass, final boolean ignoreCase)
    {
        final BiPredicate<E, String> compare_func = (ignoreCase
            ? ((e, s) -> e.name().equalsIgnoreCase(s))
            : ((e, s) -> e.name().equals(s)));
        return Codec.STRING.comapFlatMap(
            (str -> Arrays.stream(enumClass.getEnumConstants())
                .filter(e -> compare_func.test(e, str))
                .findFirst()
                .map(DataResult::success)
                .orElseGet(() -> DataResult.error(() -> "Enum constant '%s' does not exist in enum %s".formatted(
                    str, enumClass.getSimpleName())))),
            E::name);
    }
    
    public static <T> Codec<Optional<T>> optional(final Codec<T> valueCodec)
    {
        return new Codec<>()
        {
            @Override
            public <U> DataResult<Pair<Optional<T>, U>> decode(final DynamicOps<U> ops, final U input)
            {
                if (input.equals(ops.empty()))
                {
                    return DataResult.success(Pair.of(Optional.empty(), input));
                }
                
                return valueCodec.decode(ops, input)
                    .map(p -> p.mapFirst(Optional::of));
            }
            
            @Override
            public <U> DataResult<U> encode(final Optional<T> input, final DynamicOps<U> ops, final U prefix)
            {
                return input
                    .map(val -> valueCodec.encode(val, ops, prefix))
                    .orElseGet(() -> DataResult.success(ops.empty()));
            }
        };
    }
    
    public static <T> Codec<List<T>> tuple(final List<TupleCodec.CodecWithType<? extends T>> subCodecs)
    {
        return new TupleCodec<>(subCodecs);
    }
}
