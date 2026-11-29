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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LevelReader;
import xyz.lumian.novia.api.config.ConfigManagerNetwork;
import xyz.lumian.novia.api.config.LockedPropertyChangeException;
import xyz.lumian.novia.api.config.property.Property;
import xyz.lumian.novia.api.config.spec.ConfigSpec;
import xyz.lumian.novia.api.config.spec.PropertySpec;

import java.util.*;
import java.util.stream.Collectors;



//**********************************************************************************************************************
public abstract class BaseSharedProvider<Container>
    implements IConfigProvider<Container>
{
    //******************************************************************************************************************
    public static abstract class Builder<Self extends Builder<Self, Provider, Container>,
                                         Provider extends IConfigProvider<Container>,
                                         Container>
    {
        //**************************************************************************************************************
        protected final ConfigSpec<Container> spec;
        
        protected boolean optional   = false;
        protected boolean shouldSync = false;
        
        //**************************************************************************************************************
        protected Builder(final ConfigSpec<Container> spec) { this.spec = spec; }
        
        //==============================================================================================================
        /// Determines that this provider does not have to be on a client to be able to join and that clients will
        /// only miss out on features if they do not have it.
        /// @param optional `true` to not require the client to have this provider
        /// @return `this`
        @SuppressWarnings("unchecked")
        public Self setOptional(final boolean optional)
        {
            this.optional = optional;
            return (Self) this;
        }
        
        /// Determines that, even if [Container] contains synchronised properties, this provider should not be synced
        /// to the client.
        ///
        /// This idea behind this is to allow [Container] types be reused for multiple providers, and have one not
        /// synchronise if it isn't needed.
        ///
        /// @param suppressSync `true` to avoid this provider from getting synchronised to the client
        /// @return `this`
        @SuppressWarnings("unchecked")
        public Self setSynchronisationSuppressed(final boolean suppressSync)
        {
            this.shouldSync = !suppressSync;
            return (Self) this;
        }
        
        //==============================================================================================================
        public abstract Provider build(final Identifier id);
    }
    
    //******************************************************************************************************************
    private final Identifier            id;
    private final ConfigSpec<Container> spec;
    private final boolean               optional;
    private final boolean               synced;
    
    private boolean isRemote = false;
    
    //******************************************************************************************************************
    protected BaseSharedProvider(final Identifier id, final ConfigSpec<Container> spec, final boolean optional,
                                 final boolean synced)
    {
        this.id       = Objects.requireNonNull(id);
        this.spec     = Objects.requireNonNull(spec);
        this.optional = optional;
        this.synced   = (synced && spec.flatPropertySpecs().values().stream().anyMatch(PropertySpec::synchronised));
    }
    
    //==================================================================================================================
    /// Gets the client container managed by this config provider. The client container will never be ˋnullˋ on a
    /// physical client, but always on a physical server.
    ///
    /// This is the container the client (render thread) should be using to read configuration data, it will be
    /// automatically synced whenever the server has updates (and if the configuration is actually synced).
    ///
    /// Do not use this container to update the client configuration, this should be done over the managed container
    /// which will sync to the client container automatically.
    ///
    /// @return The instance of the client container
    public abstract Optional<Container> getClientContainer();
    
    @Override public Identifier            getId()   { return this.id; }
    @Override public ConfigSpec<Container> getSpec() { return this.spec; }
    
    /// Gets the biased container instance for the given [LevelReader].
    ///
    /// This will determine based on [LevelReader#isClientSide()] what container to get, if this flag is false it will
    /// return [SharedProvider#getManagedContainer()], otherwise [SharedProvider#getClientContainer()].
    ///
    /// This should only ever be used when reading from a container, as writing to a client container will throw
    /// [LockedPropertyChangeException].
    ///
    /// @param level The current world instance
    /// @return The container for that world object
    public Optional<Container> getContainer(final LevelReader level)
    {
        return (level.isClientSide() ? this.getClientContainer() : Optional.of(this.getManagedContainer()));
    }
    
    /// Returns a list of all properties that is managed by the client container (see [#getClientContainer()]).
    /// @return A list of client container properties
    public List<Property<?>> getClientProperties()
    {
        return this.getClientContainer()
            .map(this::getPropertiesForContainer)
            .orElse(List.of());
    }
    
    /// Gets the biased container instance for the given [Player] object's level instance
    /// (see [#getContainer(LevelReader)]).
    ///
    /// This should only ever be used when reading from a container, as writing to a client container will throw
    /// [LockedPropertyChangeException].
    ///
    /// @param player The player instance
    /// @return The container for that world object
    public Optional<Container> getContainer(final Player player) { return this.getContainer(player.level()); }
    
    //------------------------------------------------------------------------------------------------------------------
    private List<Property<?>> getPropertiesForContainer(final Container container)
    {
        return this.getSpec().flatPropertySpecs().values().stream()
            .map(spec -> spec.get(container))
            .collect(Collectors.toList());
    }
    
    //==================================================================================================================
    @Override public boolean isSynced() { return this.synced; }
    
    public boolean isOptional() { return this.optional; }
    
    public boolean isRemote() { return this.isRemote; }
    
    //==================================================================================================================
    /// Sets whether this provider is on the physical client and is connected to a remote instance.
    /// @param isRemote True if this provider has a remote provider
    protected void setRemote(final boolean isRemote) { this.isRemote = isRemote; }
    
    //==================================================================================================================
    /// Marks the given values for change on the network handler to be updated and sent to the client.
    /// @param values The properties to update
    protected void sendUpdates(final List<SyncValue> values) { ConfigManagerNetwork.sendUpdates(this.getId(), values); }
}
