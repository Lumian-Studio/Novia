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
package xyz.lumian.novia.api.yaml;

import com.google.common.collect.ImmutableSet;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.*;
import org.apache.commons.compress.utils.Lists;
import org.jetbrains.annotations.Nullable;
import org.snakeyaml.engine.v2.common.FlowStyle;
import org.snakeyaml.engine.v2.common.ScalarStyle;
import org.snakeyaml.engine.v2.nodes.*;
import xyz.lumian.novia.api.core.util.NumberType;
import xyz.lumian.novia.api.yaml.tags.ITagCodec;
import xyz.lumian.novia.api.yaml.tags.YamlTag;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.nio.ByteBuffer;
import java.util.*;
import java.util.function.*;
import java.util.stream.Collector;
import java.util.stream.Collectors;
import java.util.stream.Stream;



//**********************************************************************************************************************
public class YamlOps
    implements DynamicOps<Node>
{
    //******************************************************************************************************************
    private class YamlRecordBuilder
        extends RecordBuilder.AbstractStringBuilder<Node, MappingNode>
    {
        //**************************************************************************************************************
        protected YamlRecordBuilder() { super(YamlOps.this); }

        //==============================================================================================================
        @Override
        protected MappingNode initBuilder()
        {
            return new MappingNode(Tag.MAP, Lists.newArrayList(), FlowStyle.BLOCK);
        }

        //==============================================================================================================
        @Override
        protected MappingNode append(final String key, final Node value, final MappingNode builder)
        {
            builder.getValue().add(new NodeTuple(new ScalarNode(Tag.STR, key, ScalarStyle.PLAIN), value));
            return builder;
        }

        //==============================================================================================================
        @Override
        protected DataResult<Node> build(final MappingNode builder, final Node prefix)
        {
            if (prefix.getTag().equals(Tag.NULL))
            {
                return DataResult.success(builder);
            }

            if (prefix instanceof MappingNode map_node)
            {
                return DataResult.success(new MappingNode(
                    Tag.MAP,
                    Stream.concat(map_node.getValue().stream(), builder.getValue().stream()).toList(),
                    FlowStyle.BLOCK));
            }

            return DataResult.error(() -> "mergeToMap called with not a map: " + prefix, prefix);
        }
    }
    
    private static final class SequenceBuilder
        implements ListBuilder<Node>
    {
        //**************************************************************************************************************
        private DataResult<SequenceNode> builder = DataResult.success(
            new SequenceNode(Tag.SEQ, Lists.newArrayList(), FlowStyle.BLOCK),
            Lifecycle.stable());

        //**************************************************************************************************************
        @Override
        public DynamicOps<Node> ops() { return INSTANCE; }

        //==============================================================================================================
        @Override
        public ListBuilder<Node> add(final Node value)
        {
            builder = builder.map(b -> { b.getValue().add(value); return b; });
            return this;
        }

        @Override
        public ListBuilder<Node> add(final DataResult<Node> value)
        {
            builder = builder.apply2stable((b, element) -> { b.getValue().add(element); return b; }, value);
            return this;
        }

        //==============================================================================================================
        @Override
        public ListBuilder<Node> withErrorsFrom(final DataResult<?> result)
        {
            builder = builder.flatMap(r -> result.map(v -> r));
            return this;
        }

        @Override
        public ListBuilder<Node> mapError(final UnaryOperator<String> onError)
        {
            builder = builder.mapError(onError);
            return this;
        }

        //==============================================================================================================
        @Override
        public DataResult<Node> build(final Node prefix)
        {
            final DataResult<Node> result = builder.flatMap(b ->
            {
                if (prefix.getTag().equals(Tag.NULL))
                {
                    return DataResult.success(b, Lifecycle.stable());
                }

                if (!(prefix instanceof SequenceNode seq_node))
                {
                    return DataResult.error((() -> "Cannot append a list to not a list: " + prefix), prefix);
                }

                final List<Node> seq = Stream.concat(seq_node.getValue().stream(), b.getValue().stream()).toList();
                return DataResult.success(
                    new SequenceNode(Tag.SEQ, seq, FlowStyle.BLOCK),
                    Lifecycle.stable());
            });

            builder = DataResult.success(
                new SequenceNode(Tag.SEQ, Lists.newArrayList(), FlowStyle.BLOCK),
                Lifecycle.stable());

            return result;
        }
    }
    
    //==================================================================================================================
    public static class YamlDictionary extends HashMap<Node, Node>
    {
        //**************************************************************************************************************
        public static <T> Collector<T, ?, YamlDictionary> collect(final Function<? super T, Node> keyMapper,
                                                                  final Function<? super T, Node> valueMapper)
        {
            return Collectors.toMap(keyMapper, valueMapper,
                                    ((m1, m2) -> { throw new IllegalStateException("duplicate key"); }),
                                    YamlDictionary::new);
        }
    }
    
    public interface YamlSequence extends Collection<Node>
    {
        //**************************************************************************************************************
        static Collector<Node, ?, YamlList> toList() { return Collectors.toCollection(YamlList::new); }
        static Collector<Node, ?, YamlSet>  toSet()  { return Collectors.toCollection(YamlSet::new); }
    }
    
    public static class YamlSet  extends HashSet<Node>   implements YamlSequence {}
    public static class YamlList extends ArrayList<Node> implements YamlSequence {}
    
    public record Parser<T>(
        YamlTag<T>   tag,
        ITagCodec<T> parser
    )
    {
        //**************************************************************************************************************
        public boolean validParser(final Node node, final Class<?> requiredClass)
        {
            return (node.getTag().equals(this.tag.tag) && requiredClass.isAssignableFrom(tag.typeClass));
        }
        
        //==============================================================================================================
        public DataResult<T> parse(final Node input) { return this.parser.parse(input); }
        
        public <U> DataResult<U> convertTo(final YamlOps inOps, final DynamicOps<U> outOps, final Node input)
        {
            return this.parse(input).map(node -> this.parser.convertTo(inOps, outOps, node));
        }
        
        //==============================================================================================================
        @Override
        public boolean equals(final Object obj)
        {
            if (obj == this)                       return true;
            if (!(obj instanceof Parser<?> other)) return false;
            return (this.tag.equals(other.tag));
        }
        
        @Override public int hashCode() { return this.tag.hashCode(); }
    }
    
    //------------------------------------------------------------------------------------------------------------------
    static final class YamlOpsWithTags
        extends YamlOps
    {
        //**************************************************************************************************************
        private interface Converter
        {
            //**********************************************************************************************************
            <T> DataResult<T> convert(DynamicOps<T> ops, Tag tag, Node node);
        }
        
        //**************************************************************************************************************
        private final ImmutableSet<Parser<?>> parsers;
        
        //**************************************************************************************************************
        public YamlOpsWithTags(final ImmutableSet<Parser<?>> tagParsers) { this.parsers = tagParsers; }
        
        //==============================================================================================================
        private <U> DataResult<U> convertTag(final DynamicOps<U> ops, final Tag tag, final Node node)
        {
            return this.parsers.stream()
                .filter(parser -> parser.tag.tag.equals(tag))
                .findFirst()
                .map(parser -> parser.convertTo(this, ops, node))
                .orElseGet(() -> YamlOps.nullConvert(ops, tag, node));
        }
        
        //==============================================================================================================
        @Override
        public <U> U convertTo(final DynamicOps<U> outOps, final Node input)
        {
            return this.convertTo_impl(outOps, input, this::convertTag);
        }
        
        //==============================================================================================================
        @Override
        protected <T> DataResult<T> getPossiblyTagged(final String typeName, final Node node,
                                                      final Class<? extends T> type)
        {
            final Optional<Parser<?>> parser = this.parsers.stream()
                .filter(p -> p.validParser(node, type))
                .findFirst();
            
            if (parser.isPresent())
            {
                return parser.orElseThrow().parse(node)
                    .map(type::cast);
            }
            
            return super.getPossiblyTagged(typeName, node, type);
        }
    }
    
    //******************************************************************************************************************
    public static final YamlOps INSTANCE = new YamlOps();
    
    //------------------------------------------------------------------------------------------------------------------
    private static final Node EMPTY = new ScalarNode(
        Tag.NULL,
        false,
        "null",
        ScalarStyle.PLAIN,
        Optional.empty(),
        Optional.empty());
    
    //******************************************************************************************************************
    public static YamlOps createWithTags(final Collection<Parser<?>> parsers)
    {
        return new YamlOpsWithTags(ImmutableSet.copyOf(parsers));
    }
    
    public static YamlOps createWithTags(final Parser<?> ...parsers)
    {
        return new YamlOpsWithTags(ImmutableSet.copyOf(parsers));
    }
    
    public static boolean areNodesEqual(final @Nullable Node node1, final @Nullable Node node2)
    {
        if (node1 == null || node2 == null)         return (node1 == node2);
        if (node1 == node2)                         return true;
        if (!node1.getTag().equals(node2.getTag())) return false;
        
        return switch (node1)
        {
            case ScalarNode sn1 -> (node2 instanceof ScalarNode sn2 && sn1.getValue().equals(sn2.getValue()));
            
            case SequenceNode cn1 ->
            {
                if (!(node2 instanceof SequenceNode cn2))
                {
                    yield false;
                }
                
                final List<Node> l1 = cn1.getValue();
                final List<Node> l2 = cn2.getValue();
                
                if (l1.size() != l2.size())
                {
                    yield false;
                }
                
                for (int i = 0; i < l1.size(); ++i)
                {
                    if (!YamlOps.areNodesEqual(l1.get(i), l2.get(i)))
                    {
                        yield false;
                    }
                }
                
                yield true;
            }
            
            case MappingNode mn1 ->
            {
                if (!(node2 instanceof MappingNode mn2))
                {
                    yield false;
                }
                
                final List<NodeTuple> l1 = mn1.getValue();
                final List<NodeTuple> l2 = mn2.getValue();
                
                if (l1.size() != l2.size())
                {
                    yield false;
                }
                
                for (final var t1 : l1)
                {
                    final Node v1 = t1.getValueNode();
                    Node       v2 = null;
                    
                    for (final var t2 : l2)
                    {
                        if (YamlOps.areNodesEqual(t1.getKeyNode(), t2.getKeyNode()))
                        {
                            v2 = t2.getValueNode();
                            break;
                        }
                    }
                    
                    if (v2 == null || !YamlOps.areNodesEqual(v1, v2))
                    {
                        yield false;
                    }
                }
                
                yield true;
            }
            
            default -> node1.equals(node2);
        };
    }
    
    //------------------------------------------------------------------------------------------------------------------
    private static <U> DataResult<U> nullConvert(final DynamicOps<U> ops, final Tag tag, final Node node)
    {
        return DataResult.error(() -> "Unknown tag: " + tag.getValue());
    }
    
    //******************************************************************************************************************
    @Override public Node empty() { return YamlOps.EMPTY; }
    
    //==================================================================================================================
    @Override
    public <U> U convertTo(final DynamicOps<U> outOps, final Node input)
    {
        return this.convertTo_impl(outOps, input, YamlOps::nullConvert);
    }

    //------------------------------------------------------------------------------------------------------------------
    <U> U convertTo_impl(final DynamicOps<U> outOps, final Node input, final YamlOpsWithTags.Converter fallback)
    {
        final Tag tag = input.getTag();

        return switch (input)
        {
            case MappingNode node ->
            {
                if (tag.equals(Tag.MAP))
                {
                    yield this.convertMap(outOps, node);
                }
                
                final DataResult<U> result = fallback.convert(outOps, node.getTag(), node);
                
                if (result.isError())
                {
                    if (tag.getValue().startsWith(Tag.PREFIX))
                    {
                        throw new IllegalStateException("Mismatching tag for YAML dictionary: " + tag.getValue());
                    }
                    
                    throw new IllegalStateException(result.error().orElseThrow().message());
                }
                
                yield result.getOrThrow();
            }
            
            case SequenceNode node ->
            {
                if (tag.equals(Tag.SEQ) || tag.equals(Tag.SET))
                {
                    yield this.convertList(outOps, node);
                }
                
                final DataResult<U> result = fallback.convert(outOps, node.getTag(), node);
                
                if (result.isError())
                {
                    if (tag.getValue().startsWith(Tag.PREFIX))
                    {
                        throw new IllegalStateException("Mismatching tag for YAML sequence: " + tag.getValue());
                    }
                    
                    throw new IllegalStateException(result.error().orElseThrow().message());
                }
                
                yield result.getOrThrow();
            }
            
            case ScalarNode node ->
            {
                if (tag.equals(Tag.NULL))  yield outOps.empty();
                if (tag.equals(Tag.STR))   yield outOps.createString (node.getValue());
                if (tag.equals(Tag.BOOL))  yield outOps.createBoolean(node.getValue().equalsIgnoreCase("true"));
                if (tag.equals(Tag.FLOAT)) yield outOps.createDouble (Double.parseDouble(node.getValue()));
                
                if (tag.equals(Tag.INT))
                {
                    final BigInteger value = new BigInteger(node.getValue());
                    final long       l     = value.longValue();
                    
                    yield ((((int) l) == l) ? outOps.createInt((int) l) : outOps.createLong(l));
                }
                
                if (tag.equals(Tag.BINARY))
                {
                    final ByteBuffer buffer = ByteBuffer.wrap(Base64.getDecoder().decode(node.getValue()));
                    yield outOps.createByteList(buffer);
                }
                
                if (tag.equals(Tag.ENV_TAG))
                {
                    final String value  = node.getValue();
                    final String result = System.getenv(value);
                    
                    if (result == null)
                    {
                        throw new IllegalStateException("Environment variable '" + value + "' is not defined");
                    }
                    
                    yield outOps.createString(result);
                }
                
                final DataResult<U> result = fallback.convert(outOps, tag, node);
                
                if (result.isError())
                {
                    if (tag.getValue().startsWith(Tag.PREFIX))
                    {
                        throw new IllegalStateException("Mismatching tag for YAML scalar: " + tag.getValue());
                    }
                    
                    throw new IllegalStateException(result.error().orElseThrow().message());
                }
                
                yield result.getOrThrow();
            }

            default -> throw new UnsupportedOperationException(
                "Don't know how to convert node of type " + input.getNodeType().name());
        };
    }
    
    //==================================================================================================================
    @Override
    public DataResult<Number> getNumberValue(final Node input)
    {
        if (input instanceof ScalarNode node)
        {
            if (input.getTag().equals(Tag.INT))
            {
                try
                {
                    final long l = Long.parseLong(node.getValue());
                    return DataResult.success((((int) l) == l) ? (int) l : l);
                }
                catch (final NumberFormatException ex)
                {
                    return DataResult.success(new BigInteger(node.getValue()).longValue());
                }
            }
            
            if (input.getTag().equals(Tag.FLOAT))
            {
                try
                {
                    return DataResult.success(Double.parseDouble(node.getValue()));
                }
                catch (final NumberFormatException ex)
                {
                    return DataResult.success(new BigDecimal(node.getValue()).doubleValue());
                }
            }
        }

        return this.getPossiblyTagged("number", input, Number.class);
    }

    @Override
    public DataResult<String> getStringValue(final Node input)
    {
        return (input.getTag().equals(Tag.STR)
            ? DataResult.success(((ScalarNode) input).getValue())
            : this.getPossiblyTagged("string", input, String.class));
    }

    @Override
    public DataResult<Boolean> getBooleanValue(final Node input)
    {
        if (input.getTag().equals(Tag.BOOL))
        {
            return DataResult.success(((ScalarNode) input).getValue().equalsIgnoreCase("true"));
        }

        return this.getPossiblyTagged("bool", input, Boolean.class);
    }

    @Override
    public DataResult<Stream<Pair<Node, Node>>> getMapValues(final Node input)
    {
        return this.getDictionary(input)
            .map(map -> map.entrySet().stream()
                .map(e -> Pair.of(e.getKey(), e.getValue())));
    }
    
    @Override
    public DataResult<Consumer<BiConsumer<Node, Node>>> getMapEntries(final Node input)
    {
        return this.getDictionary(input)
            .map(map -> map::forEach);
    }

    @Override
    public DataResult<MapLike<Node>> getMap(final Node input)
    {
        final DataResult<YamlDictionary> dictionary_res = this.getDictionary(input);
        
        if (dictionary_res.isError())
        {
            return DataResult.error(dictionary_res.error().orElseThrow()::message);
        }
        
        final YamlDictionary node_map = dictionary_res.getOrThrow();
        return DataResult.success(new MapLike<>()
        {
            //**********************************************************************************************************
            @Override
            public @Nullable Node get(final @Nullable Node key)
            {
                for (final var entry : node_map.entrySet())
                {
                    final Node key_node = entry.getKey();
                    
                    if (YamlOps.areNodesEqual(key_node, key))
                    {
                        return YamlOps.this.getNodeOrNull(entry.getValue());
                    }
                }
                
                return null;
            }

            @Override
            public @Nullable Node get(final @Nullable String key)
            {
                for (final var entry : node_map.entrySet())
                {
                    final Node key_node = entry.getKey();

                    if (
                        key_node.getTag().equals(Tag.STR)
                        && key_node instanceof ScalarNode scalar
                        && scalar.getValue().equals(key)
                    )
                    {
                        return YamlOps.this.getNodeOrNull(entry.getValue());
                    }
                }

                return null;
            }

            //==========================================================================================================
            @Override
            public Stream<Pair<Node, Node>> entries()
            {
                return node_map.entrySet().stream().map(entry -> Pair.of(entry.getKey(), entry.getValue()));
            }

            //==========================================================================================================
            @Override
            public String toString() { return "MapLike[" + input + "]"; }
        });
    }

    @Override
    public DataResult<Stream<Node>> getStream(final Node input)
    {
        return this.getSequence(input)
            .map(YamlSequence::stream);
    }
    
    @Override
    public DataResult<Consumer<Consumer<Node>>> getList(final Node input)
    {
        return this.getSequence(input)
            .map(seq -> seq::forEach);
    }

    @Override
    public DataResult<ByteBuffer> getByteBuffer(final Node input)
    {
        if (input.getTag().equals(Tag.BINARY))
        {
            return DataResult.success(ByteBuffer.wrap(Base64.getMimeDecoder().decode(((ScalarNode) input).getValue())));
        }

        return this.getPossiblyTagged("binary", input, ByteBuffer.class);
    }
    
    //------------------------------------------------------------------------------------------------------------------
    protected <T> DataResult<T> getPossiblyTagged(final String typeName, final Node node, final Class<? extends T> type)
    {
        if (node.getTag().getValue().startsWith(Tag.PREFIX))
        {
            return DataResult.error(() -> "Type mismatch, invalid tag '%s' for %s"
                .formatted(node.getTag().getValue(), typeName));
        }
        
        return DataResult.error(() -> "Either not a %s, or unknown tag: %s".formatted(typeName, node.toString()));
    }
    
    //------------------------------------------------------------------------------------------------------------------
    private @Nullable Node getNodeOrNull(final @Nullable Node node)
    {
        return ((node == null || node.getTag().equals(Tag.NULL)) ? null : node);
    }
    
    private DataResult<YamlDictionary> getDictionary(final Node input)
    {
        if (input.getTag().equals(Tag.MAP))
        {
            return DataResult.success(((MappingNode) input).getValue().stream()
                .collect(YamlDictionary.collect(NodeTuple::getKeyNode, NodeTuple::getValueNode)));
        }
        
        return this.getPossiblyTagged("YAML dictionary", input, YamlDictionary.class);
    }
    
    private DataResult<YamlSequence> getSequence(final Node input)
    {
        if (input.getTag().equals(Tag.SEQ))
        {
            return DataResult.success(((SequenceNode) input).getValue().stream().collect(YamlSequence.toList()));
        }
        
        if (input.getTag().equals(Tag.SET))
        {
            return DataResult.success(((SequenceNode) input).getValue().stream().collect(YamlSequence.toSet()));
        }
        
        return this.getPossiblyTagged("YAML sequence", input, YamlSequence.class);
    }

    //==================================================================================================================
    @Override
    public Node createNumeric(final Number i)
    {
        if (NumberType.isFloatingPoint(i))
        {
            return new ScalarNode(Tag.FLOAT, String.format("%f", i.doubleValue()), ScalarStyle.PLAIN);
        }
        
        return new ScalarNode(Tag.INT, i.toString(), ScalarStyle.PLAIN);
    }

    @Override public Node createString(final String value) { return new ScalarNode(Tag.STR, value, ScalarStyle.PLAIN); }

    @Override
    public Node createMap(final Stream<Pair<Node, Node>> map)
    {
        final List<NodeTuple> nodes = map.map(e -> new NodeTuple(e.getFirst(), e.getSecond())).toList();
        return new MappingNode(Tag.MAP, nodes, FlowStyle.BLOCK);
    }

    @Override
    public Node createList(final Stream<Node> input)
    {
        return new SequenceNode(Tag.SEQ, input.toList(), FlowStyle.BLOCK);
    }

    @Override
    public Node createBoolean(final boolean value)
    {
        return new ScalarNode(Tag.BOOL, Boolean.toString(value), ScalarStyle.PLAIN);
    }

    @Override
    public Node createByteList(final ByteBuffer input)
    {
        return new ScalarNode(Tag.BINARY, Base64.getEncoder().encodeToString(input.array()), ScalarStyle.PLAIN);
    }

    //==================================================================================================================
    @Override
    public DataResult<Node> mergeToPrimitive(final Node prefix, final Node value)
    {
        if (!prefix.getTag().equals(Tag.NULL))
        {
            return DataResult.error(() -> "Do not know how to append a primitive value " + value + " to "
                                          + prefix, value);
        }
        
        return DataResult.success(value);
    }
    
    @Override
    public DataResult<Node> mergeToList(final Node list, final Node value)
    {
        if (list.getTag().equals(Tag.NULL))
        {
            return DataResult.success(this.createList(Stream.of(value)));
        }
        
        if (!(list instanceof SequenceNode seq_node))
        {
            return DataResult.error(() -> "mergeToList called with not a list: " + list, list);
        }

        return DataResult.success(createList(Stream.concat(seq_node.getValue().stream(), Stream.of(value))));
    }

    @Override
    public DataResult<Node> mergeToList(final Node list, final List<Node> values)
    {
        if (list.getTag().equals(Tag.NULL))
        {
            return DataResult.success(createList(values.stream()));
        }

        if (!(list instanceof SequenceNode seq_node))
        {
            return DataResult.error(() -> "mergeToList called with not a list: " + list, list);
        }

        return DataResult.success(createList(Stream.concat(seq_node.getValue().stream(), values.stream())));
    }

    @Override
    public DataResult<Node> mergeToMap(final Node map, final Node key, final Node value)
    {
        if (map.getTag().equals(Tag.NULL))
        {
            return DataResult.success(createMap(Stream.of(new Pair<>(key, value))));
        }

        if (!(map instanceof MappingNode map_node))
        {
            return DataResult.error(() -> "mergeToMap called with not a map: " + map, map);
        }

        return DataResult.success(createMap(Stream.concat(
            map_node.getValue().stream().map(e -> Pair.of(e.getKeyNode(), e.getValueNode())),
            Stream.of(new Pair<>(key, value)))));
    }

    @Override
    public DataResult<Node> mergeToMap(final Node map, final MapLike<Node> values)
    {
        if (map.getTag().equals(Tag.NULL))
        {
            return DataResult.success(createMap(values.entries()));
        }

        if (!(map instanceof MappingNode map_node))
        {
            return DataResult.error(() -> "mergeToMap called with not a map: " + map, map);
        }

        return DataResult.success(this.createMap(Stream.concat(
            map_node.getValue().stream().map(e -> Pair.of(e.getKeyNode(), e.getValueNode())),
            values.entries())));
    }
    
    //==================================================================================================================
    @Override
    public Node remove(final Node input, final String key)
    {
        if (input instanceof MappingNode map_node)
        {
            return this.createMap(map_node.getValue().stream()
                .map(e -> Pair.of(e.getKeyNode(), e.getValueNode()))
                .filter(p -> (
                    !p.getFirst().getTag().equals(Tag.STR)
                    || !(p.getFirst() instanceof ScalarNode scalar)
                    || !scalar.getValue().equals(key)
                )));
        }

        return input;
    }

    //==================================================================================================================
    @Override public ListBuilder<Node>   listBuilder() { return new SequenceBuilder(); }
    @Override public RecordBuilder<Node> mapBuilder()  { return new YamlRecordBuilder(); }

    //==================================================================================================================
    @Override public String toString() { return "YAML"; }
}
