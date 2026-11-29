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
package xyz.lumian.novia.api.config.spec;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;
import xyz.lumian.novia.api.config.PropertyValidationException;
import xyz.lumian.novia.api.config.property.Property;
import xyz.lumian.novia.api.config.property.PropertyAttorney;
import xyz.lumian.novia.api.config.registry.ConfigRegistryException;
import xyz.lumian.novia.api.config.property.impl.IPropertyConfigHandler;
import xyz.lumian.novia.api.config.spec.builder.ConfigSpecBuilder;
import xyz.lumian.novia.api.config.spec.builder.GroupBuilder;
import xyz.lumian.novia.api.core.serialisation.Value;
import xyz.lumian.novia.api.core.util.JsonPointer;

import java.util.*;
import java.util.function.Consumer;
import java.util.function.Supplier;



//**********************************************************************************************************************
/// Describes a specification for a config container type.
/// @param flatPropertySpecs A flat map of property specifications mapped to their JSON pointer in the configuration.
/// @param rootGroupSpec     The root group specification that contains all the properties and groups on the first level.
/// @param id                The ID of the specification
/// @param generator         The container generator function that creates new instances of the [Container]
///                          (do not use this directly, see [#create()]).
/// @param containerClass    The class type of the container
/// @param <Container>       The container type this property specification is a part of
public record ConfigSpec<Container>(
    PropertySpecMap<Container> flatPropertySpecs,
    GroupSpec<Container>       rootGroupSpec,
    Identifier                 id,
    Supplier<Container>        generator,
    Class<Container>           containerClass
)
{
    //******************************************************************************************************************
    private static final Map<Identifier, ConfigSpec<?>> REGISTRY = new HashMap<>();
    
    //******************************************************************************************************************
    /// Tries to find a given [ConfigSpec] for the given id.
    /// @param id The [Identifier] of the specification
    /// @return An [Optional] containing the [ConfigSpec] for that id, or an empty optional if not found
    public static Optional<ConfigSpec<?>> findSpec(final Identifier id)
    {
        return Optional.ofNullable(ConfigSpec.REGISTRY.get(id));
    }
    
    /// Creates a new [ConfigSpecBuilder].
    /// @param containerClass The class object of the specification's container type
    /// @param rootBuilder    The [GroupBuilder] for the root object
    /// @return The new [ConfigSpecBuilder]
    public static <Container> ConfigSpecBuilder<Container> builder(final Class<Container> containerClass,
                                                                   final Consumer<GroupBuilder<Container>> rootBuilder)
    {
        return ConfigSpecBuilder.create(containerClass, rootBuilder);
    }
    
    //------------------------------------------------------------------------------------------------------------------
    @SuppressWarnings("unchecked")
    private static <T> void copyProperty(final Property<?> copyTo, final Property<T> copyFrom)
    {
        try { copyFrom.copyTo((Property<T>) copyTo); }
        catch (final PropertyValidationException ignore) {}
    }
    
    private static <T, Container> void validateProperty(final PropertySpec.Reference<T, Container> ref)
        throws PropertyValidationException
    {
        ref.getSpec().tryValidate(ref.getValue());
    }
    
    private static <T, Container> void bindProperty(final PropertySpec<T, Container> spec, final Container container,
                                                    final @Nullable IPropertyConfigHandler handler)
    {
        final Property<T> property = spec.get(container);
        PropertyAttorney.bindSpec(property, spec);
        
        if (handler != null)
        {
            PropertyAttorney.attachHandler(property, handler);
        }
    }
    
    //******************************************************************************************************************
    public ConfigSpec
    {
        if (ConfigSpec.REGISTRY.containsKey(id))
        {
            throw new ConfigRegistryException("config specification with id '%s' is already registered".formatted(id));
        }
        
        final Container test_container = generator.get();
        
        try
        {
            for (final var prop_spec : flatPropertySpecs.values())
            {
                ConfigSpec.validateProperty(prop_spec.referTo(test_container));
            }
        }
        catch (final PropertyValidationException ex)
        {
            throw new RuntimeException(
                "could not build config specification '%s', some property's default values do not satisfy their schema"
                    .formatted(id),
                ex);
        }
        
        ConfigSpec.REGISTRY.put(id, this);
    }
    
    //==================================================================================================================
    /// Creates a [Codec] that can create and dump [Container] objects.
    ///
    /// Note, the [Container] created by this codec will not be spec bound, if you want it to be spec bound use
    /// [#createBoundCodec()] instead.
    ///
    /// @return The new [Container]
    public Codec<Container> createUnboundCodec() { return this.createCodec_impl(this.generator); }
    
    /// Creates a [Codec] that can create and dump [Container] objects.
    ///
    /// Note, the [Container] created by this codec WILL be spec bound, which may be unnecessary overhead if you are
    /// just using it as a temporary container. In these cases use [#createUnboundCodec()] instead.
    ///
    /// @return The new [Container]
    public Codec<Container> createBoundCodec() { return this.createCodec_impl(this::create); }
    
    //------------------------------------------------------------------------------------------------------------------
    private Codec<Container> createCodec_impl(final Supplier<Container> generator)
    {
        return new Codec<>()
        {
            //**********************************************************************************************************
            @Override
            public <T> DataResult<Pair<Container, T>> decode(final DynamicOps<T> ops, final T input)
            {
                final Container container = generator.get();
                return ConfigSpec.this.rootGroupSpec.read(container, ops, input)
                    .map(t -> Pair.of(container, t));
            }
            
            @Override
            public <T> DataResult<T> encode(final Container input, final DynamicOps<T> ops, final T prefix)
            {
                return ConfigSpec.this.rootGroupSpec.write(input, ops);
            }
        };
    }
    
    //==================================================================================================================
    public Optional<PropertySpec<?, Container>> findProperty(final JsonPointer pointer)
    {
        return Optional.ofNullable(this.flatPropertySpecs.get(pointer));
    }
    
    //==================================================================================================================
    /// Creates a new instance of the container class and binds its properties to this specification.
    ///
    /// This should ALWAYS be used instead of [#generator()] directly, as there is some additional logic that needs to
    /// be processed.
    ///
    /// @return The new (bound) container instance
    public Container create() { return this.create(null); }
    
    /// Creates a new instance of the container class and binds its properties to this specification. This will
    /// also directly attach a config handler to each property.
    ///
    /// This should ALWAYS be used instead of [#generator()] directly, as there is some additional logic that needs to
    /// be processed.
    ///
    /// @param handler The change handler to attach to the new container
    /// @return The new (bound) container instance
    public Container create(final @Nullable IPropertyConfigHandler handler)
    {
        final Container container = this.generator.get();
        this.flatPropertySpecs.values().forEach(spec -> ConfigSpec.bindProperty(spec, container, handler));
        return container;
    }
    
    /// Creates a new [Container] instance and clones `copyFrom` into the new instance.
    ///
    /// This is not a cheap operation, as to truly copy a property's value it will need to decode its internal [Value]
    /// object (and worse if it has to encode it first), which are inherently resource heavy operations.
    ///
    /// @param copyFrom The [Container] instance to copy from
    /// @return The new cloned [Container] instance
    public Container copy(final Container copyFrom)
    {
        final Container cloned = this.create();
        this.flatPropertySpecs.values().forEach(spec -> ConfigSpec.copyProperty(spec.get(cloned), spec.get(copyFrom)));
        return cloned;
    }
}
