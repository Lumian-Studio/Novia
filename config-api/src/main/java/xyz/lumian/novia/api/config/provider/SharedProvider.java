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

import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import org.jetbrains.annotations.Nullable;
import xyz.lumian.novia.api.config.LockedPropertyChangeException;
import xyz.lumian.novia.api.config.PropertyValidationException;
import xyz.lumian.novia.api.config.property.Property;
import xyz.lumian.novia.api.config.property.PropertyAttorney;
import xyz.lumian.novia.api.config.spec.ConfigSpec;
import xyz.lumian.novia.api.config.spec.PropertySpec;
import xyz.lumian.novia.api.core.Novia;
import xyz.lumian.novia.api.core.serialisation.Value;
import net.minecraft.world.entity.player.Player;

import java.util.*;
import java.util.function.Function;



//**********************************************************************************************************************
public class SharedProvider<Container>
    extends BaseSharedProvider<Container>
{
    //******************************************************************************************************************
    public static class Builder<Container>
        extends BaseSharedProvider.Builder<Builder<Container>, SharedProvider<Container>, Container>
    {
        //**************************************************************************************************************
        public Builder(final ConfigSpec<Container> spec) { super(spec); }
        
        //==============================================================================================================
        @Override
        public SharedProvider<Container> build(final Identifier id)
        {
            return new SharedProvider<>(id, this.spec, this.optional, this.shouldSync);
        }
    }
    
    //******************************************************************************************************************
    public class UpdateBuilder
    {
        //**************************************************************************************************************
        private record UpdateEntry<T, Container>(
            PropertySpec.Getter<T, Container> getter,
            Optional<T>                       value
        )
        {
            //**********************************************************************************************************
            static <T, Container> UpdateEntry<T, Container> of(final PropertySpec.Getter<T, Container> getter,
                                                               final @Nullable T value)
            {
                return new UpdateEntry<>(getter, Optional.<T>ofNullable(value));
            }
            
            //**********************************************************************************************************
            void update(final Container container)
            {
                final Property<T> property = this.getter.get(container);
                this.value.ifPresentOrElse(property::setValueUnchecked, property::reset);
            }
        }
        
        //**************************************************************************************************************
        private final List<UpdateEntry<?, Container>> entries = new LinkedList<>();
        private final Container                       container;
        
        //**************************************************************************************************************
        private UpdateBuilder(final Container container) { this.container = container; }
        
        //==============================================================================================================
        /// Sets a specified container property to the given value.
        /// @param getter   The getter method for the container property
        /// @param newValue The new value to set the property to
        /// @return `this`
        /// @throws PropertyValidationException If the value does not satisfy the property's schema
        public <T> UpdateBuilder set(final PropertySpec.Getter<T, Container> getter, final T newValue)
            throws PropertyValidationException
        {
            getter.get(this.container).getSpec().tryValidate(newValue);
            this.entries.add(UpdateEntry.of(getter, newValue));
            
            return this;
        }

        /// Resets a specified container property to its default value.
        /// @param getter The getter method for the container property
        /// @return `this`
        public <T> UpdateBuilder reset(final PropertySpec.Getter<T, Container> getter)
        {
            this.entries.add(UpdateEntry.of(getter, null));
            return this;
        }
        
        //==============================================================================================================
        private void send()
        {
            final List<SyncValue> values = new ArrayList<>();
            
            for (final var update : this.entries)
            {
                update.update(this.container);
                
                final Property<?>        prop = update.getter.get(this.container);
                final PropertySpec<?, ?> spec = prop.getSpec();
                values.add(new SyncValue(
                    spec.pointer(),
                    update.value.flatMap(val -> prop.getCached()),
                    spec.synchronised()));
            }
            
            SharedProvider.this.sendUpdates(values);
        }
    }
    
    //******************************************************************************************************************
    public static <Container> Builder<Container> builder(final ConfigSpec<Container> spec)
    {
        return new Builder<>(spec);
    }
    
    //------------------------------------------------------------------------------------------------------------------
    @SuppressWarnings("unchecked")
    private static <T, U> void updateProperty(final Property<T> property, final Property<U> readProperty)
    {
        PropertyAttorney.setValueInternalUnchecked(property, (T) readProperty.getValue(), false, true);
    }
    
    //******************************************************************************************************************
    @Nullable
    private final Container clientContainer;
    private final Container serverContainer;
    
    private boolean batchMode           = false;
    private boolean lockClientContainer = true;

    //******************************************************************************************************************
    protected SharedProvider(final Identifier id, final ConfigSpec<Container> spec, final boolean optional,
                             final boolean shouldSync)
    {
        super(id, spec, optional, shouldSync);
        this.clientContainer = Novia.getIfClient(() -> spec.create(this::clientValueChanged)).orElse(null);
        this.serverContainer = spec.create(this::serverValueChanged);
    }

    //==================================================================================================================
    /// Gets the server container of this config provider.
    ///
    /// Do note that on a client that is connected to a dedicated server, this is unused and any changes to it on
    /// the render thread, regardless of whether the server is dedicated or not, will likely result in a race condition.
    ///
    /// If it is not immediately apparent what context this call currently is in, and there is a non-null
    /// [Level] or [Player] instance at your disposal, it is almost always better to use
    /// [SharedProvider#getContainer(LevelReader)]
    ///
    /// @return The managed (server) container instance
    @Override public Container getManagedContainer() { return this.serverContainer; }
    
    /// Returns the client container of this config provider.
    ///
    /// On a dedicated server this will return `null` as there is no need for a client configuration.
    /// Calling this on the integrated server thread, however, might result in a race condition if the properties
    /// are read or changed.
    ///
    /// Generally, client containers should never be written to but only read from, that's what server containers are
    /// there for. In fact, writing to a client container will inevitably throw a [LockedPropertyChangeException].
    ///
    /// @return The client container instance
    public Optional<Container> getClientContainer() { return Optional.ofNullable(this.clientContainer); }
    
    //==================================================================================================================
    /// Executes a batch update to multiple properties at the same time.
    ///
    /// If any of the properties throws a [PropertyValidationException], all changes are discarded.
    ///
    /// This is useful if there need to be several properties updated at the same time, but to bundle the updates sent
    /// to the client to reduce network traffic. It is also useful to change a set of properties at the same time
    /// and making sure all properties are only set if all receive valid values.
    ///
    /// This method should only ever be called on the server thread, otherwise a race condition might occur.
    ///
    /// Here is a simple example on how to use this:<br>
    /// We assume we have a `SheepConfig` with properties that define how a custom sheep entity
    /// spawns when summoned. This is defined by the properties `SheepConfig.defaultColour`,
    /// `SheepConfig.defaultSize` and `SheepConfig.defaultHostile`. We also provide a command, that defines some presets
    /// that, when applied, modifies these properties with a specified set of new values. For our example we have a
    /// preset "thunder-sheep", which has yellow colour, is twice the size of a normal sheep and is hostile towards the
    /// player, to implement this preset we do the following:
    /// ```java
    /// // Our configuration
    /// ConfigProvider<SheepConfig> SHEEP_CONFIG;
    ///
    /// // Let's build a batch update
    /// SHEEP_CONFIG.batchUpdate(updater -> updater
    ///     .set(SheepConfig::defaultColour,  "yellow")
    ///     .set(SheepConfig::defaultSize,    2)
    ///     .set(SheepConfig::defaultHostile, true));
    /// ```
    /// @param updateBuilder The updater lambda expression
    /// @throws PropertyValidationException If any of the properties failed validation before setting the value
    public void batchUpdate(final Function<UpdateBuilder, UpdateBuilder> updateBuilder)
        throws PropertyValidationException
    {
        this.batchMode = true;

        try
        {
            updateBuilder.apply(new UpdateBuilder(this.serverContainer)).send();
        }
        finally
        {
            this.batchMode = false;
        }
    }

    //==================================================================================================================
    private <T> void serverValueChanged(final Property<T> property, final Value value)
    {
        if (!this.batchMode)
        {
            final PropertySpec<T, ?> spec = property.getSpec();
            this.sendUpdates(Collections.singletonList(
                new SyncValue(spec.pointer(), Optional.of(value), spec.synchronised())));
        }
    }

    private <T> void clientValueChanged(final Property<T> property, final Value ignored)
    {
        if (this.lockClientContainer)
        {
            throw new LockedPropertyChangeException(property.getSpec().pointer());
        }
    }
    
    //==================================================================================================================
    @Override
    public void readFrom(final Container container)
    {
        final List<SyncValue> updates = new ArrayList<>();
        
        for (final var spec : this.getSpec().flatPropertySpecs().values())
        {
            final Property<?> this_prop = spec.get(this.serverContainer);
            final Property<?> new_prop  = spec.get(container);
            
            if (!this_prop.getValue().equals(new_prop.getValue()))
            {
                SharedProvider.updateProperty(spec.get(this.serverContainer), spec.get(container));
                updates.add(new SyncValue(spec.pointer(), this_prop.getCached(), spec.synchronised()));
            }
        }
        
        this.sendUpdates(updates);
    }
    
    @Override
    public void receiveUpdates(final List<SyncValue> updates, final boolean isRemote)
    {
        if (FabricLoader.getInstance().getEnvironmentType() != EnvType.CLIENT)
        {
            Novia.LOGGER.error("Tried updating client provider on physical server");
            return;
        }
        
        if (!Novia.getInstance().isRenderThread())
        {
            Novia.LOGGER.error("Tried updating client provider not on logical client");
            return;
        }
        
        try
        {
            this.lockClientContainer = false;
            
            for (final var update : updates)
            {
                final Property<?> property = this.getSpec().flatPropertySpecs()
                    .get(update.pointer())
                    .get(Objects.requireNonNull(this.clientContainer));
                update.value().ifPresentOrElse(
                    (val -> PropertyAttorney.setCachedUnchecked(property, val, false, true)),
                    property::reset);
            }
        }
        finally
        {
            this.lockClientContainer = true;
            this.setRemote(isRemote);
        }
    }
}
