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
package xyz.lumian.novia.api.core.serialisation;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.*;
import org.jetbrains.annotations.Nullable;
import xyz.lumian.novia.api.core.util.NumberType;

import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;
import java.util.stream.Stream;



//**********************************************************************************************************************
public class ValueOps
    implements DynamicOps<Value>
{
    //******************************************************************************************************************
    private static final class ArrayBuilder
        implements ListBuilder<Value>
    {
        //**************************************************************************************************************
        private DataResult<Value> builder = DataResult.success(new Value(List.of()), Lifecycle.stable());

        //**************************************************************************************************************
        @Override public DynamicOps<Value> ops() { return INSTANCE; }

        //==============================================================================================================
        @Override
        public ListBuilder<Value> add(final Value value)
        {
            this.builder = this.builder.map(b -> { b.getList().add(value); return b; });
            return this;
        }

        @Override
        public ListBuilder<Value> add(final DataResult<Value> value)
        {
            this.builder = this.builder.apply2stable((b, element) -> { b.getList().add(element); return b; }, value);
            return this;
        }

        //==============================================================================================================
        @Override
        public ListBuilder<Value> withErrorsFrom(final DataResult<?> result)
        {
            this.builder = this.builder.flatMap(r -> result.map(v -> r));
            return this;
        }

        @Override
        public ListBuilder<Value> mapError(final UnaryOperator<String> onError)
        {
            this.builder = this.builder.mapError(onError);
            return this;
        }

        //==============================================================================================================
        @Override
        public DataResult<Value> build(final Value prefix)
        {
            final DataResult<Value> result = this.builder.flatMap(b ->
            {
                if (!prefix.isList() && !prefix.isEmpty())
                {
                    return DataResult.error(() -> "Cannot append a list to not a list: " + prefix, prefix);
                }
                
                return DataResult.success(
                    new Value(Stream
                        .concat(prefix.asList().stream(), b.getList().stream())
                        .collect(ImmutableList.toImmutableList())),
                    Lifecycle.stable());
            });
            
            this.builder = DataResult.success(new Value(List.of()), Lifecycle.stable());
            return result;
        }
    }
    
    private class ValueRecordBuilder
        extends RecordBuilder.AbstractStringBuilder<Value, Value>
    {
        //**************************************************************************************************************
        protected ValueRecordBuilder() { super(ValueOps.this); }

        //==============================================================================================================
        @Override protected Value initBuilder() { return new Value(Map.of()); }

        //==============================================================================================================
        @Override
        protected Value append(final String key, final Value value, final Value builder)
        {
            builder.getMap().put(new Value(key), value);
            return builder;
        }

        //==============================================================================================================
        @Override
        protected DataResult<Value> build(final Value builder, final Value prefix)
        {
            if (!prefix.isMap())
            {
                return DataResult.error(() -> "mergeToMap called with not a map: " + prefix, prefix);
            }
            
            if (prefix.isEmpty()) return DataResult.success(builder);
            
            return DataResult.success(new Value(Stream
                .concat(prefix.getMap().entrySet().stream(), builder.getMap().entrySet().stream())
                .collect(ImmutableMap.toImmutableMap(Map.Entry::getKey, Map.Entry::getValue))));
        }
    }
    
    //******************************************************************************************************************
    public static final ValueOps INSTANCE = new ValueOps();
    
    //******************************************************************************************************************
    @Override public Value empty() { return Value.EMPTY; }

    //==================================================================================================================
    @Override
    public <U> U convertTo(final DynamicOps<U> outOps, final Value input)
    {
        return switch (input.getType())
        {
            case Value.Type.MAP     -> this.convertMap (outOps, input);
            case Value.Type.LIST    -> this.convertList(outOps, input);
            case Value.Type.BOOLEAN -> outOps.createBoolean(input.getBoolean());
            case Value.Type.STRING  -> outOps.createString(input.getString());
            case Value.Type.VOID    -> outOps.empty();
            case Value.Type.NUMBER  -> switch (NumberType.of(input.getNumber()))
            {
                case BYTE                -> outOps.createByte  (input.getNumber().byteValue());
                case SHORT               -> outOps.createShort (input.getNumber().shortValue());
                case INT                 -> outOps.createInt   (input.getNumber().intValue());
                case LONG                -> outOps.createLong  (input.getNumber().longValue());
                case FLOAT               -> outOps.createFloat (input.getNumber().floatValue());
                case NON_SCALAR, DOUBLE  -> outOps.createDouble(input.getNumber().doubleValue());
            };
        };
    }

    //==================================================================================================================
    @Override
    public DataResult<Number> getNumberValue(final Value input)
    {
        return (input.isNumber()
            ? DataResult.success(input.getNumber())
            : DataResult.error(() -> "Not a number: " + input));
    }

    @Override
    public DataResult<String> getStringValue(final Value input)
    {
        return (input.isString()
            ? DataResult.success(input.getString())
            : DataResult.error(() -> "Not a string: " + input));
    }

    @Override
    public DataResult<Boolean> getBooleanValue(final Value input)
    {
        return (input.isBoolean()
            ? DataResult.success(input.getBoolean())
            : DataResult.error(() -> "Not a boolean: " + input));
    }

    @Override
    public DataResult<Stream<Pair<Value, Value>>> getMapValues(final Value input)
    {
        return (input.isMap()
            ? DataResult.success(input.getMap().entrySet().stream()
                .map(e -> Pair.of(e.getKey(), e.getValue())))
            : DataResult.error(() -> "Not a map: " + input));
    }

    @Override
    public DataResult<Consumer<BiConsumer<Value, Value>>> getMapEntries(final Value input)
    {
        return (input.isMap()
            ? DataResult.success(input.getMap()::forEach)
            : DataResult.error(() -> "Not a map: " + input));
    }

    @Override
    public DataResult<MapLike<Value>> getMap(final Value input)
    {
        if (!input.isMap())
        {
            return DataResult.error(() -> "Not a map: " + input);
        }

        final Map<Value, Value> node_map = input.getMap();
        return DataResult.success(new MapLike<>()
        {
            //**********************************************************************************************************
            @Override public @Nullable Value get(final @Nullable Value key) { return node_map.get(key); }

            @Override
            public @Nullable Value get(final @Nullable String key)
            {
                return node_map.get(key != null ? new Value(key) : Value.EMPTY);
            }

            //==========================================================================================================
            @Override
            public Stream<Pair<Value, Value>> entries()
            {
                return node_map.entrySet().stream().map(entry -> Pair.of(entry.getKey(), entry.getValue()));
            }

            //==========================================================================================================
            @Override
            public String toString() { return "MapLike[" + node_map + "]"; }
        });
    }

    @Override
    public DataResult<Stream<Value>> getStream(final Value input)
    {
        return (input.isList()
            ? DataResult.success(input.getList().stream())
            : DataResult.error(() -> "Not a list: " + input));
    }

    @Override
    public DataResult<Consumer<Consumer<Value>>> getList(Value input)
    {
        return (input.isList()
            ? DataResult.success(input.getList()::forEach)
            : DataResult.error(() -> "Not a list: " + input));
    }

    //==================================================================================================================
    @Override public Value createNumeric(final Number i)     { return new Value(i); }
    @Override public Value createString (final String value) { return new Value(value); }

    @Override
    public Value createMap(final Stream<Pair<Value, Value>> map)
    {
        return new Value(map.collect(Collectors.toMap(Pair::getFirst, Pair::getSecond)));
    }

    @Override public Value createList   (final Stream<Value> input) { return new Value(input.toList()); }
    @Override public Value createBoolean(final boolean value)       { return new Value(value); }

    //==================================================================================================================
    @Override
    public DataResult<Value> mergeToList(final Value list, final Value value)
    {
        if (!list.isList() && !list.isEmpty())
        {
            return DataResult.error(() -> "mergeToList called with not a list: " + list, list);
        }
        
        return DataResult.success(this.createList(Stream.concat(list.asList().stream(), Stream.of(value))));
    }

    @Override
    public DataResult<Value> mergeToList(final Value list, final List<Value> values)
    {
        if (!list.isList() && !list.isEmpty())
        {
            return DataResult.error(() -> "mergeToList called with not a list: " + list, list);
        }
        
        return DataResult.success(this.createList(Stream.concat(list.asList().stream(), values.stream())));
    }

    @Override
    public DataResult<Value> mergeToMap(final Value map, final Value key, final Value value)
    {
        if (!map.isMap() && !map.isEmpty())
        {
            return DataResult.error(() -> "mergeToMap called with not a map: " + map, map);
        }
        
        if (map.isEmpty())
        {
            return DataResult.success(this.createMap(Stream.of(new Pair<>(key, value))));
        }
        
        return DataResult.success(this.createMap(Stream.concat(
            map.getMap().entrySet().stream().map(e -> Pair.of(e.getKey(), e.getValue())),
            Stream.of(new Pair<>(key, value)))));
    }

    @Override
    public DataResult<Value> mergeToMap(final Value map, final MapLike<Value> values)
    {
        if (!map.isMap() && !map.isEmpty())
        {
            return DataResult.error(() -> "mergeToMap called with not a map: " + map, map);
        }
        
        if (map.isEmpty())
        {
            return DataResult.success(this.createMap(values.entries()));
        }
        
        return DataResult.success(this.createMap(Stream.concat(
            map.getMap().entrySet().stream().map(e -> Pair.of(e.getKey(), e.getValue())),
            values.entries())));
    }

    //==================================================================================================================
    @Override
    public Value remove(final Value input, final String key)
    {
        if (!input.isMap())
        {
            return input;
        }
        
        return this.createMap(input.getMap().entrySet().stream()
            .filter(e -> (e.getKey().isString() && e.getKey().getString().equals(key)))
            .map   (e -> Pair.of(e.getKey(), e.getValue())));
    }

    //==================================================================================================================
    @Override public ListBuilder<Value>   listBuilder() { return new ArrayBuilder(); }
    @Override public RecordBuilder<Value> mapBuilder()  { return new ValueRecordBuilder(); }
    
    //==================================================================================================================
    @Override public String toString() { return "VALUE"; }
}
