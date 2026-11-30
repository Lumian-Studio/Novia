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

import com.mojang.serialization.Codec;
import org.jetbrains.annotations.Nullable;
import xyz.lumian.novia.api.config.schema.IPropertySchema;
import xyz.lumian.novia.api.config.spec.PropertySpec;
import xyz.lumian.novia.api.core.util.JsonPointer;

import java.util.*;



//**********************************************************************************************************************
public class PropertyBuilder<T, Container>
    extends SpecBuilderBase<Container>
{
    //******************************************************************************************************************
    private final Codec<T>                codec;
    private final GroupBuilder<Container> parent;
    
    @Nullable
    private IPropertySchema<T> schema = null;
    
    @Nullable
    private PropertySpec.Getter<T, Container> getter = null;

    private boolean sync     = false;
    private boolean required = false;
    
    //******************************************************************************************************************
    PropertyBuilder(final GroupBuilder<Container> parent, final Codec<T> codec)
    {
        this.codec  = codec;
        this.parent = parent;
    }

    //==================================================================================================================
    /// Attaches a validation schema to a property, or removes it.
    /// @param schema The [IPropertySchema], or `null` to remove it
    /// @return `this`
    public PropertyBuilder<T, Container> setSchema(final @Nullable IPropertySchema<T> schema)
    {
        this.schema = schema;
        return this;
    }
    
    /// Determines whether the property should be synced to the client.
    /// Having this set to `false` is similar to Forge's common config, where the property is available on the server
    /// and client independently.
    ///
    /// If the property is part of a standalone provider and not of a shared provider, this does nothing.
    ///
    /// By default, no property is synchronised.
    ///
    /// @param shouldBeSynced Whether this property should be synced between client and server
    /// @return `this`
    public PropertyBuilder<T, Container> setSynced(final boolean shouldBeSynced)
    {
        this.sync = shouldBeSynced;
        return this;
    }
    
    /// Determines whether the property should be required to be specified in a configuration.
    /// By default, properties are not required.
    /// @param isRequired Whether this property should be required
    /// @return `this`
    public PropertyBuilder<T, Container> setRequired(final boolean isRequired)
    {
        this.required = false;
        return this;
    }
    
    //==================================================================================================================
    public GroupBuilder<Container> forGetter(final PropertySpec.Getter<T, Container> getter)
    {
        this.getter = getter;
        return this.parent;
    }
    
    //==================================================================================================================
    @Override
    protected PropertySpec<T, Container> build(final JsonPointer pointer)
    {
        return new PropertySpec<>(pointer, Objects.requireNonNull(this.getter), Optional.ofNullable(this.schema),
                                  this.codec, this.sync, this.required);
    }
}
