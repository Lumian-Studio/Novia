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
package xyz.lumian.novia.api.config.property;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import org.jetbrains.annotations.Nullable;
import xyz.lumian.novia.api.config.IPropertyChangeHandler;
import xyz.lumian.novia.api.config.property.impl.IPropertyConfigHandler;
import xyz.lumian.novia.api.config.spec.PropertySpec;
import xyz.lumian.novia.api.config.PropertyValidationException;

import xyz.lumian.novia.api.config.LockedPropertyChangeException;
import xyz.lumian.novia.api.core.serialisation.Value;
import xyz.lumian.novia.api.core.serialisation.ValueOps;
import xyz.lumian.novia.api.core.util.freezable.FreezableObject;

import java.util.*;



//**********************************************************************************************************************
/// Represents a configuration property used in configuration containers.<p>
/// Every property contains a value and reference to its specification, the specification houses all the attributes
/// of a property that do not directly belong to the property itself. (such as its validator)
public class Property<T>
{
    //******************************************************************************************************************
    private final T                                            defaultValue;
    private final Set<IPropertyChangeHandler<T>>               handlers = new HashSet<>();
    private final FreezableObject.Deferred<PropertySpec<T, ?>> spec     = new FreezableObject.Deferred<>();
    
    @Nullable
    private IPropertyConfigHandler handler = null;
    
    private T value;
    
    @Nullable
    private Value cached;
    
    //******************************************************************************************************************
    public Property(final T value)
    {
        this.defaultValue = value;
        this.value        = value;
    }

    //==================================================================================================================
    void bindSpecification(final PropertySpec<T, ?> spec)
    {
        if (this.spec.isSet())
        {
            throw new IllegalStateException("property has already been bound");
        }
        
        this.spec.set(spec);
    }
    
    void attachHandler(final IPropertyConfigHandler handler)
    {
        if (this.handler != null)
        {
            throw new IllegalStateException("the handler has already been attached");
        }
        
        this.handler = handler;
        this.cached  = this.spec.get().codec().encodeStart(ValueOps.INSTANCE, this.value).getOrThrow();
    }

    //==================================================================================================================
    /// Gets the value that this property is currently managing.
    ///
    /// Do note that, if the value returned is a mutable object, and this mutable object is modified, the config
    /// provider cannot synchronise to the client, as it does not know this property has been modified. For this reason,
    /// any modifications to the value of this property should always be done via passing a copy of this object to
    /// [#setValue(Object)] (e.g. maps or lists should first be copied before passing this property a new value).
    ///
    /// @return The managed property value
    public T getValue() { return this.value; }
    
    /// Gets this property's cached [Value] object.
    /// @return The cached [Value],s or `null` if the property is either not bound or not synchronised
    public Optional<Value> getCached() { return Optional.ofNullable(this.cached); }
    
    /// Gets the property's attached [PropertySpec].
    /// @return The property specification, or null if the property has not been bound to a specification
    public PropertySpec<T, ?> getSpec() { return this.spec.get(); }

    /// Gets the specified default value for this property.
    /// @return The value
    public T getDefaultValue() { return this.defaultValue; }
    
    /// Gets the class object of the property's stored content.
    /// @return The property's content [Class]
    @SuppressWarnings("unchecked")
    public Class<T> getType() { return (Class<T>) this.value.getClass(); }
    
    //==================================================================================================================
    /// Copies the current property's value to `copyTo`.
    ///
    /// This won't be a cheap operation, as property values are mutable and need to first be encoded and decoded to
    /// truly create a copy of its value.
    ///
    /// Also do note that if this property is currently not bound to a provider, it cannot be cloned from; as there
    /// is yet no specification
    ///
    /// @param copyTo The [Property] to copy this property's value to
    public void copyTo(final Property<T> copyTo)
        throws PropertyValidationException
    {
        if (copyTo == this || copyTo.value.equals(this.value))
        {
            return;
        }
        
        final T old_value = copyTo.value;
        
        if (!copyTo.spec.equals(this.spec))
        {
            copyTo.getSpec().tryValidate(this.value);
        }
        
        final Codec<T> codec = this.getSpec().codec();
        
        if (this.cached != null)
        {
            copyTo.value = codec.parse(ValueOps.INSTANCE, this.cached).getOrThrow();
            
            if (copyTo.handler != null)
            {
                copyTo.cached = this.cached;
                copyTo.notifyServer();
            }
        }
        else
        {
            final Value pre_temp = codec.encodeStart(ValueOps.INSTANCE, this.value).getOrThrow();
            copyTo.value = codec.parse(ValueOps.INSTANCE, pre_temp).getOrThrow();
            
            if (copyTo.handler != null)
            {
                copyTo.cached = pre_temp;
                copyTo.notifyServer();
            }
        }
        
        this.notifyHandlers(old_value);
    }
    
    //==================================================================================================================
    /// Sets the value of this property without validating the new value.
    ///
    /// This method should only ever be used when there is some manual checking before the value is being set,
    /// otherwise [Property#setValue(T)]] should almost always be preferred over this one.
    ///
    /// If the new value is different to current, this will signal the attached handler to send updates.
    ///
    /// If this property is part of a non-standalone config container, this method should never be called on a client
    /// container, instead, the mutual server container should handle the update.
    /// It should also never be called on the render or any other thread that is not the server thread.
    ///
    /// For standalone config containers, it should be called on the thread it was designated for.
    ///
    /// @param newValue The new newValue of this property
    /// @throws LockedPropertyChangeException If the property is part of a client container of a mutual configuration
    public void setValueUnchecked(final T newValue)
    {
        try
        {
            this.setValueImpl(newValue, false, true, true);
        }
        catch (PropertyValidationException _) {}
    }

    /// Sets the value of this property.
    ///
    /// If the new value is different to current, this will signal the attached handler to send updates.
    ///
    /// If this property is part of a non-standalone config container, this method should never be called on a client
    /// container, instead, the mutual server container should handle the update.
    /// It should also never be called on the render or any other thread that is not the server thread.
    ///
    /// For standalone config containers, it should be called on the thread it was designated for.
    ///
    /// @param newValue The new newValue of this property
    /// @throws PropertyValidationException If the associated validator failed validation of the new value
    /// @throws LockedPropertyChangeException If the property is part of a client container of a mutual configuration
    public void setValue(final T newValue)
        throws PropertyValidationException
    {
        this.setValueImpl(newValue, true, true, true);
    }

    /// Resets the value of this property to its default. If the default is different to the current,
    /// this will signal the attached handler to send updates.
    ///
    /// If this property is part of a non-standalone config container, this method should never be called on a client
    /// container, instead, the mutual server container should handle the update. It should also never be called on the
    /// render or any other thread that is not the server thread.
    ///
    /// For standalone config containers, it should be called on the thread it was designated for.
    ///
    /// @throws LockedPropertyChangeException If the property is part of a client container of a mutual configuration
    public void reset() { this.setValueUnchecked(this.defaultValue); }
    
    //------------------------------------------------------------------------------------------------------------------
    void setCached(final Value newValue, final boolean validate, final boolean shouldSync, final boolean notify)
        throws PropertyValidationException
    {
        if (this.handler == null)
        {
            throw new IllegalStateException("trying to modify non-synchronised property");
        }
        
        if (newValue.equals(this.cached))
        {
            return;
        }
        
        final PropertySpec<T, ?> spec = this.spec.get();
        
        @SuppressWarnings("unchecked")
        final DataResult<T> new_value_res = (this.value instanceof Value
            ? DataResult.success((T) newValue)
            : spec.codec().parse(ValueOps.INSTANCE, newValue));
        
        if (new_value_res.isError())
        {
            throw new IllegalStateException("decoding of property '%s' failed for value '%s': %s".formatted(
                spec.pointer(), new_value_res.getOrThrow(), new_value_res.error().orElseThrow().message()));
        }
        
        final T new_value_decoded = new_value_res.getOrThrow();
        
        if (validate)
        {
            spec.tryValidate(new_value_decoded);
        }
        
        final T old_value = this.value;
        this.value  = new_value_decoded;
        this.cached = newValue;
        
        if (shouldSync)
        {
            this.notifyServer();
        }
        
        if (notify)
        {
            this.notifyHandlers(old_value);
        }
    }
    
    void setValueImpl(final T newValue, final boolean validate, final boolean shouldSync, final boolean notify)
        throws PropertyValidationException
    {
        if (this.value.equals(newValue))
        {
            return;
        }
        
        final PropertySpec<T, ?> spec = this.spec.get();
        
        if (validate)
        {
            spec.tryValidate(newValue);
        }
        
        final T old_value = this.value;
        this.value = newValue;
        
        if (this.handler != null)
        {
            final DataResult<Value> new_value_res = (newValue instanceof Value new_value_value
                ? DataResult.success(new_value_value)
                : spec.codec().encodeStart(ValueOps.INSTANCE, newValue));
        
            if (new_value_res.isError())
            {
                throw new IllegalStateException("encoding of property '%s' failed for value '%s': %s".formatted(
                    spec.pointer(), new_value_res.getOrThrow(), new_value_res.error().orElseThrow().message()));
            }
            
            this.cached = new_value_res.getOrThrow();
        
            if (shouldSync)
            {
                this.notifyServer();
            }
        }
        
        if (notify)
        {
            this.notifyHandlers(old_value);
        }
    }
    
    //==================================================================================================================
    private void notifyServer()
    {
        Objects.requireNonNull(this.handler).notify(this, this.cached);
    }
    
    private void notifyHandlers(final T oldValue)
    {
        this.handlers.forEach(handler -> handler.propertyChanged(this, oldValue));
    }
    
    //==================================================================================================================
    public void registerChangeHandler(final IPropertyChangeHandler<T> handler) { this.handlers.add(handler); }
}
