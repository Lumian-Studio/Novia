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

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import xyz.lumian.novia.api.config.PropertyValidationException;
import xyz.lumian.novia.api.config.property.Property;
import xyz.lumian.novia.api.config.provider.IConfigProvider;
import xyz.lumian.novia.api.config.schema.IPropertySchema;
import xyz.lumian.novia.api.core.serialisation.Value;
import xyz.lumian.novia.api.core.util.JsonPointer;

import java.util.Optional;



//**********************************************************************************************************************
/// Describes a [Property] object.
/// @param pointer      The fully qualified name of this property specification
///                     (see [JSON Pointer](https://www.rfc-editor.org/info/rfc6901/)).
/// @param getter       The method reference that fetches a property from a config container.
/// @param schema       An optional schema that the spec will use to validate values upon modification.
/// @param codec        The [Codec] used to decode/encode values of [T].
/// @param synchronised If `true` and the provider a [Property] is part of returns [IConfigProvider#isSynced()] `true`,
///                     the property will be synchronised with the client; otherwise does nothing.
/// @param required     If this property is required in the configuration; if a property is required while a group is
///                     not, an error will only be emitted if the group has been specified
/// @param <Container> The container type this property specification is a part of
public record PropertySpec<T, Container>(
    JsonPointer                  pointer,
    Getter<T, Container>         getter,
    Optional<IPropertySchema<T>> schema,
    Codec<T>                     codec,
    boolean                      synchronised,
    boolean                      required
) implements IConfigSpec<Container>
{
    //******************************************************************************************************************
    /// Declares a property accessors that is independent of the actual [Container] instance.
    @FunctionalInterface
    public interface Getter<T, Container>
    {
        //**************************************************************************************************************
        /// Gets the [Property] for a given `container`.
        /// @param container The [Container] to get the [Property] for
        /// @return The [Property]
        Property<T> get(Container container);
        
        //==============================================================================================================
        /// Gets the [PropertySpec] for a [Property] with the given `container`.
        /// @param container The [Container] to get the [PropertySpec] for
        /// @return The [PropertySpec]
        @SuppressWarnings("unchecked")
        default PropertySpec<T, Container> getSpec(final Container container)
        {
            return (PropertySpec<T, Container>) this.get(container).getSpec();
        }
        
        /// Gets the cached value for a [Property] with the given `container`.
        /// @param container The [Container] to get the cached value for
        /// @return An optional containing the cached [Value] object, or an empty optional if the property was not bound
        ///         to a handler
        default Optional<Value> getCached(final Container container) { return this.get(container).getCached(); }
        
        /// Gets the current value for a [Property] with the given `container`.
        /// @param container The [Container] to get the current value for
        /// @return The current value of the property
        default T getValue(final Container container) { return this.get(container).getValue(); }
    }
    
    /// Declares a property accessor (like [Getter]), that is bound to a given [Container] instance.
    @FunctionalInterface
    public interface Reference<T, Container>
    {
        //**************************************************************************************************************
        /// Gets the referenced [Property] object.
        /// @return The referenced [Property]
        Property<T> get();
        
        //==============================================================================================================
        /// Gets [PropertySpec] of the referenced [Property] object.
        /// @return The [PropertySpec]
        @SuppressWarnings("unchecked")
        default PropertySpec<T, Container> getSpec() { return (PropertySpec<T, Container>) this.get().getSpec(); }
        
        /// Gets the cached value for the referenced [Property] object.
        /// @return An optional containing the cached [Value] object, or an empty optional if the property was not bound
        ///         to a handler
        default Optional<Value> getCached() { return this.get().getCached(); }
        
        /// Gets the current value for the referenced [Property] object.
        /// @return The current value
        default T getValue() { return this.get().getValue(); }
    }
    
    //******************************************************************************************************************
    /// Gets the [Property] instance for the given `container`.
    /// @param container The [Container] to get the [Property] for
    /// @return The [Property] object
    public Property<T> get(final Container container) { return this.getter.get(container); }
    
    @Override public String name() { return "property"; }
    
    /// Creates a new [Reference] that refers to this spec's pointed to property for the given `container`.
    /// @param container The [Container] to create the [Reference] for
    /// @return The new [Reference] object
    public Reference<T, Container> referTo(final Container container) { return (() -> this.get(container)); }
    
    /// Validates the given `value` against [PropertySpec#schema()].
    /// @param value The value to validate
    /// @return The [DataResult] returning the value if successful, or an error message otherwise
    public DataResult<T> validate(final T value)
    {
        return this.schema
            .map(schem -> schem.validateValue(value))
            .orElseGet(() -> DataResult.success(value));
    }
    
    /// Validates the given `value` against [#schema()]. Other than [#validate(Object)], this will throw
    /// an exception if the value didn't match the schema.
    /// @param value The value to validate
    /// @throws PropertyValidationException If the value didn't match [#schema()]
    public void tryValidate(final T value)
        throws PropertyValidationException
    {
        final DataResult<T> result = this.validate(value);
        
        if (!result.isSuccess())
        {
            throw new PropertyValidationException("invalid value '%s' for property '%s': %s"
                .formatted(value, this.pointer.toString(), result.error().orElseThrow().message()));
        }
    }
    
    //==================================================================================================================
    @Override
    public <U> DataResult<U> read(final Container context, final DynamicOps<U> ops, final U input)
    {
        final DataResult<T> result = this.schema
            .map(this.codec::validate)
            .orElse(this.codec)
            .parse(ops, input);
        
        if (result.isError())
        {
            return result.map(d -> ops.empty());
        }
        
        this.get(context).setValueUnchecked(result.getOrThrow());
        return DataResult.success(input);
    }
    
    @Override
    public <U> DataResult<U> write(final Container context, final DynamicOps<U> ops)
    {
        return this.codec.encodeStart(ops, this.get(context).getValue());
    }
}
