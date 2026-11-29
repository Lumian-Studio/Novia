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
package xyz.lumian.novia.api.config.provider;

import net.minecraft.resources.Identifier;
import xyz.lumian.novia.api.config.property.Property;
import xyz.lumian.novia.api.config.property.PropertyAttorney;
import xyz.lumian.novia.api.config.spec.ConfigSpec;

import java.util.List;
import java.util.Objects;



//**********************************************************************************************************************
public final class StandaloneProvider<Container>
    implements IConfigProvider<Container>
{
    //******************************************************************************************************************
    @FunctionalInterface
    public interface Builder<Container>
    {
        //**************************************************************************************************************
        StandaloneProvider<Container> build(final Identifier id);
    }
    
    //******************************************************************************************************************
    public static <Container> Builder<Container> builder(final ConfigSpec<Container> spec)
    {
        return (id -> new StandaloneProvider<>(spec, id));
    }
    
    //******************************************************************************************************************
    @SuppressWarnings("unchecked")
    private static <T, U> void updateProperty(final Property<T> property, final Property<U> readProperty)
    {
        PropertyAttorney.setValueInternalUnchecked(property, (T) readProperty.getValue(), false, true);
    }
    
    //******************************************************************************************************************
    private final ConfigSpec<Container> spec;
    private final Identifier            id;
    private final Container             container;
    
    //******************************************************************************************************************
    private StandaloneProvider(final ConfigSpec<Container> spec, final Identifier id)
    {
        this.spec      = Objects.requireNonNull(spec);
        this.id        = Objects.requireNonNull(id);
        this.container = spec.create();
    }

    //==================================================================================================================
    @Override public ConfigSpec<Container> getSpec()             { return this.spec; }
    @Override public Container             getManagedContainer() { return this.container; }
    @Override public Identifier            getId()               { return this.id; }
    
    //==================================================================================================================
    @Override public boolean isSynced()   { return false; }
    @Override public boolean isOptional() { return false; }
    @Override public boolean isRemote()   { return false; }
    
    //==================================================================================================================
    @Override
    public void readFrom(final Container container)
    {
        for (final var spec : this.spec.flatPropertySpecs().values())
        {
            StandaloneProvider.updateProperty(spec.get(this.container), spec.get(container));
        }
    }
    
    @Override
    public void receiveUpdates(final List<BaseSharedProvider.SyncValue> updates, final boolean isRemote)
    {
        throw new UnsupportedOperationException();
    }
}
