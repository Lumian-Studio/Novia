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

import org.jetbrains.annotations.ApiStatus;
import xyz.lumian.novia.api.config.PropertyValidationException;
import xyz.lumian.novia.api.config.property.impl.IPropertyConfigHandler;
import xyz.lumian.novia.api.config.spec.PropertySpec;
import xyz.lumian.novia.api.core.serialisation.Value;



//**********************************************************************************************************************
@ApiStatus.Internal
public abstract class PropertyAttorney
{
    //******************************************************************************************************************
    public static <T, Container> void bindSpec(final Property<T> property, final PropertySpec<T, Container> spec)
    {
        property.bindSpecification(spec);
    }
    
    public static <T> void attachHandler(final Property<T> property, final IPropertyConfigHandler handler)
    {
        property.attachHandler(handler);
    }
    
    public static <T> void setCachedValidated(final Property<T> property, final Value value, final boolean shouldSync,
                                              final boolean notify)
        throws PropertyValidationException
    {
        property.setCached(value, true, shouldSync, notify);
    }
    
    public static <T> void setCachedUnchecked(final Property<T> property, final Value value, final boolean shouldSync,
                                              final boolean notify)
    {
        try { property.setCached(value, false, shouldSync, notify); }
        catch (final PropertyValidationException _) {}
    }
    
    public static <T> void setValueInternalValidated(final Property<T> property, final T value,
                                                     final boolean shouldSync, final boolean notify)
        throws PropertyValidationException
    {
        property.setValueImpl(value, true, shouldSync, notify);
    }
    
    public static <T> void setValueInternalUnchecked(final Property<T> property, final T value,
                                                     final boolean shouldSync, final boolean notify)
    {
        try { property.setValueImpl(value, false, shouldSync, notify); }
        catch (final PropertyValidationException _) {}
    }
}
