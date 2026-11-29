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
package xyz.lumian.novia.api.config.spec.builder;

import com.google.common.collect.Maps;
import com.mojang.serialization.Codec;
import xyz.lumian.novia.api.config.ConfigBuildException;
import xyz.lumian.novia.api.config.spec.GroupSpec;
import xyz.lumian.novia.api.config.spec.IConfigSpec;
import xyz.lumian.novia.api.config.spec.PropertySpec;
import xyz.lumian.novia.api.config.spec.PropertySpecMap;
import xyz.lumian.novia.api.core.serialisation.Value;
import xyz.lumian.novia.api.core.serialisation.codec.NoviaCodecs;
import xyz.lumian.novia.api.core.util.JsonPointer;

import java.util.*;
import java.util.function.Function;
import java.util.function.UnaryOperator;



//**********************************************************************************************************************
public class GroupBuilder<Container>
    extends SpecBuilderBase<Container>
{
    //******************************************************************************************************************
    protected final PropertySpecMap<Container> flatSpecs;
    
    //------------------------------------------------------------------------------------------------------------------
    private final Map<String, SpecBuilderBase<Container>> subBuilders = new HashMap<>();
    
    private boolean syncedByDefault;
    private boolean requiredByDefault;
    private boolean required;
    
    //******************************************************************************************************************
    GroupBuilder(final PropertySpecMap<Container> flatSpecs, final boolean syncedByDefault,
                 final boolean requiredByDefault)
    {
        this.flatSpecs         = flatSpecs;
        this.syncedByDefault   = syncedByDefault;
        this.requiredByDefault = requiredByDefault;
    }
    
    //==================================================================================================================
    private <T> PropertyBuilder<T, Container> create(final Codec<T> codec)
    {
        return (new PropertyBuilder<>(this, codec))
            .setSynced(this.syncedByDefault)
            .setRequired(this.requiredByDefault);
    }
    
    //==================================================================================================================
    /// Sets whether newly added properties should be marked synced by default.
    ///
    /// This will also apply to subgroups added after this function call.
    /// @param shouldBeSynced
    /// @return `this`
    public GroupBuilder<Container> setSyncedByDefault(final boolean shouldBeSynced)
    {
        this.syncedByDefault = true;
        return this;
    }
    
    /// Sets whether newly added properties should be marked required by default.
    ///
    /// This will also apply to subgroups added after this function call.
    /// @param isRequired
    /// @return `this`
    public GroupBuilder<Container> setRequiredByDefault(final boolean isRequired)
    {
        this.requiredByDefault = isRequired;
        return this;
    }
    
    /// Sets whether this group should be marked required.
    ///
    /// If this is `true`, this will always override [#setRequiredByDefault(boolean)], if it is `false` it will become
    /// whatever [#setRequiredByDefault(boolean)] is set to.
    /// @param isRequired
    /// @return `this`
    public GroupBuilder<Container> setRequired(final boolean isRequired)
    {
        this.required = isRequired;
        return this;
    }
    
    //==================================================================================================================
    /// Specifies a new config group with a builder that allows allocating subgroups and properties.
    /// @param name    The name of the subgroup
    /// @param builder A builder function that takes a new group builder that can be used
    ///                to add more subgroups and properties
    /// @return `this`
    public GroupBuilder<Container> withGroup(final String name, final UnaryOperator<GroupBuilder<Container>> builder)
    {
        if (this.subBuilders.containsKey(name))
        {
            throw new ConfigBuildException("duplicate spec  '" + name + "'");
        }

        final GroupBuilder<Container> sub_builder
            = new GroupBuilder<>(this.flatSpecs, this.syncedByDefault, this.requiredByDefault);
        this.addSubSpec(name, builder.apply(sub_builder));
        return this;
    }
    
    /// Specifies a new config property.
    /// @param name  The name of the property
    /// @param codec The property codec
    /// @return A new [PropertyBuilder]
    public <T> PropertyBuilder<T, Container> withProperty(final String name, final Codec<T> codec)
    {
        final PropertyBuilder<T, Container> builder = this.create(codec);
        this.addSubSpec(name, builder);
        
        return builder;
    }
    
    public <T> GroupBuilder<Container> withProperty(final String name, final Codec<T> codec,
                                                    final PropertySpec.Getter<T, Container> getter)
    {
        return this.withProperty(name, codec).forGetter(getter);
    }
    
    public PropertyBuilder<String, Container> withString(final String name)
    {
        return this.withProperty(name, Codec.STRING);
    }
    
    public GroupBuilder<Container> withString(final String name, final PropertySpec.Getter<String, Container> getter)
    {
        return this.withString(name).forGetter(getter);
    }
    
    public PropertyBuilder<Number, Container> withNumber(final String name)
    {
        return this.withProperty(name, NoviaCodecs.NUMBER);
    }
    
    public GroupBuilder<Container> withNumber(final String name, final PropertySpec.Getter<Number, Container> getter)
    {
        return this.withNumber(name).forGetter(getter);
    }
    
    public <N extends Number> PropertyBuilder<N, Container> withNumber(final String              name,
                                                                       final Function<Number, N> converter)
    {
        return this.withProperty(name, NoviaCodecs.explicitNumber(converter));
    }
    
    public <N extends Number> GroupBuilder<Container> withNumber(final String                            name,
                                                                 final Function<Number, N>               converter,
                                                                 final PropertySpec.Getter<N, Container> getter
    )
    {
        return this.withProperty(name, NoviaCodecs.explicitNumber(converter)).forGetter(getter);
    }
    
    public PropertyBuilder<Integer, Container> withInt(final String name)
    {
        return this.withProperty(name, Codec.INT);
    }
    
    public GroupBuilder<Container> withInt(final String name, final PropertySpec.Getter<Integer, Container> getter)
    {
        return this.withInt(name).forGetter(getter);
    }
    
    public PropertyBuilder<Float, Container> withFloat(final String name)
    {
        return this.withProperty(name, Codec.FLOAT);
    }
    
    public GroupBuilder<Container> withFloat(final String name, final PropertySpec.Getter<Float, Container> getter)
    {
        return this.withFloat(name).forGetter(getter);
    }
    
    public PropertyBuilder<Double, Container> withDouble(final String name)
    {
        return this.withProperty(name, Codec.DOUBLE);
    }
    
    public GroupBuilder<Container> withDouble(final String name, final PropertySpec.Getter<Double, Container> getter)
    {
        return this.withDouble(name).forGetter(getter);
    }
    
    public PropertyBuilder<Boolean, Container> withBool(final String name)
    {
        return this.withProperty(name, Codec.BOOL);
    }
    
    public GroupBuilder<Container> withBool(final String name, final PropertySpec.Getter<Boolean, Container> getter)
    {
        return this.withBool(name).forGetter(getter);
    }
    
    public <E extends Enum<E>> PropertyBuilder<E, Container> withEnum(final String name, final Class<E> enumClass)
    {
        return this.withProperty(name, NoviaCodecs.namedEnum(enumClass, true));
    }
    
    public <E extends Enum<E>> GroupBuilder<Container> withEnum(final String                            name,
                                                                final Class<E>                          enumClass,
                                                                final PropertySpec.Getter<E, Container> getter)
    {
        return this.withEnum(name, enumClass).forGetter(getter);
    }
    
    public PropertyBuilder<Value, Container> withVar(final String name) { return this.withProperty(name, Value.CODEC); }
    
    public GroupBuilder<Container> withVar(final String name, final PropertySpec.Getter<Value, Container> getter)
    {
        return this.withVar(name).forGetter(getter);
    }
    
    public <T> PropertyBuilder<Optional<T>, Container> withOptional(final String name, final Codec<T> valueCodec)
    {
        return this.withProperty(name, NoviaCodecs.optional(valueCodec));
    }
    
    public <T> GroupBuilder<Container> withOptional(final String                                      name,
                                                    final Codec<T>                                    valueCodec,
                                                    final PropertySpec.Getter<Optional<T>, Container> getter)
    {
        return this.withOptional(name, valueCodec).forGetter(getter);
    }
    
    //==================================================================================================================
    @Override
    protected GroupSpec<Container> build(final JsonPointer pointer)
    {
        final Map<String, IConfigSpec<Container>> rendered_specs = Maps.newHashMap();
        
        for (final var entry : this.subBuilders.entrySet())
        {
            final String                 key       = entry.getKey();
            final JsonPointer            child_ptr = pointer.getChild(key);
            final IConfigSpec<Container> spec      = entry.getValue().build(child_ptr);
            
            this.tryEmplaceProperty(child_ptr, spec);
            rendered_specs.put(key, spec);
        }
        
        return new GroupSpec<>(pointer, rendered_specs, this.required);
    }
    
    //------------------------------------------------------------------------------------------------------------------
    private void tryEmplaceProperty(final JsonPointer pointer, final IConfigSpec<Container> spec)
    {
        if (spec instanceof PropertySpec<?, Container> pspec)
        {
            this.flatSpecs.put(pointer, pspec);
        }
    }
    
    private void addSubSpec(final String name, final SpecBuilderBase<Container> spec)
    {
        if (this.subBuilders.containsKey(name))
        {
            throw new IllegalArgumentException("specification with key '%s' already exists");
        }
        
        this.subBuilders.put(name, spec);
    }
}
