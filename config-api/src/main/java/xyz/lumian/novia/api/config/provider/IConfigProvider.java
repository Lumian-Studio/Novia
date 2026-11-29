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

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.ApiStatus;
import xyz.lumian.novia.api.config.property.Property;
import xyz.lumian.novia.api.config.spec.ConfigSpec;
import xyz.lumian.novia.api.core.serialisation.Value;
import xyz.lumian.novia.api.core.util.JsonPointer;

import java.util.*;
import java.util.stream.Collectors;



//**********************************************************************************************************************
/// The base for all config providers.
public interface IConfigProvider<Container>
{
    //******************************************************************************************************************
    record SyncValue(
        JsonPointer     pointer,
        Optional<Value> value,
        boolean         synchronised
    )
    {
        //**************************************************************************************************************
        public static final StreamCodec<FriendlyByteBuf, SyncValue> STREAM_CODEC = StreamCodec.composite(
            JsonPointer.STREAM_CODEC,                   SyncValue::pointer,
            ByteBufCodecs.optional(Value.STREAM_CODEC), SyncValue::value,
            StreamCodec.unit(true),                     SyncValue::synchronised,
            SyncValue::new);
    }
    
    //******************************************************************************************************************
    /// Gets the internal config specification.
    /// @return The [ConfigSpec<Container>]
    ConfigSpec<Container> getSpec();

    /// Gets the managed container of this provider.
    ///
    /// The managed container is the instance of the configuration that is actively being maintained by the provider,
    /// it is the one that is to be updated and saved and which contains the most recent updates of properties.
    /// @return The container object
    Container getManagedContainer();
    
    /// Returns a list of all properties that is managed by the managed container. (see [#getManagedProperties()])
    /// @return A list of container properties
    default List<Property<?>> getManagedProperties()
    {
        final Container container = this.getManagedContainer();
        return this.getSpec().flatPropertySpecs().values().stream()
            .map(spec -> spec.get(container))
            .collect(Collectors.toList());
    }
    
    /// {@return the [Identifier] of this provider}
    Identifier getId();
    
    //==================================================================================================================
    /// Determines whether the provider has the capability to be synced between server and client.
    /// @return `true` if the provider is (possibly) synced
    boolean isSynced();
    
    /// Determines whether this config provider is an optional provider.
    ///
    /// A non-optional provider determines that a network provider needs to be available on the client and the server.
    /// If this is not the case, the client shall be unable to join.
    ///
    /// This only has an effect if [#isSynced()] returns `true`.
    /// @return `true` if this provider is optional
    boolean isOptional();
    
    /// Determines whether the current provider is in a state, that it is connected to a remote server. This will only
    /// return `true` if this is called on a physical client that is connected to a remote server. If the current world
    /// uses an integrated server (is in single player mode), this will return `false`.
    ///
    /// This only has an effect if [#isSynced()] returns `true`.
    /// @return `true` if this provider is synchronised remotely
    boolean isRemote();
    
    //==================================================================================================================
    /// Receives update from the server and integrates them on the client container, this method is called on the
    /// render thread and may modify client properties.
    /// @param updates  The list of updates to integrate
    /// @param isRemote Marks the provider either remote or non-remote (see [#isRemote()])
    @ApiStatus.OverrideOnly
    void receiveUpdates(List<SyncValue> updates, boolean isRemote);
    
    /// Reads from the deserialised container and integrates the contents into this provider's container.
    /// @param container The container to read the properties from
    @ApiStatus.OverrideOnly
    void readFrom(Container container);
}
