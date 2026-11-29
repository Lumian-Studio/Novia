package xyz.lumian.novia.api.config.registry.loader;

import com.mojang.serialization.DynamicOps;
import net.minecraft.resources.Identifier;
import xyz.lumian.novia.api.config.provider.IConfigProvider;
import xyz.lumian.novia.api.core.serialisation.dynops.CodecSerialisationException;

import java.util.stream.Stream;



//**********************************************************************************************************************
/// Provides an interface between configurations and the computer, allowing loading and reading a single from and to
/// disc.
/// A sink can manage one to theoretically infinite providers and provides the serialisation context of how these
/// are written and read.
public interface IConfigSink
{
    //******************************************************************************************************************
    /// {@return the file path of the providers managed by this sink}
    String getFilePath();
    
    /// {@return a stream consisting of all providers managed by this sink}
    Stream<IConfigProvider<?>> streamProviders();
    
    //==================================================================================================================
    /// Reads a config file from disk and applies the data to a single provider managed by this sink.
    /// @param id    The [Identifier] of the provider
    /// @param input The input data to read from (data contains all providers)
    /// @param ops   The [DynamicOps] instance serialising the data
    /// @throws CodecSerialisationException If there was a codec issue loading the data
    <T> void loadProvider(Identifier id, T input, DynamicOps<T> ops)
        throws CodecSerialisationException;
    
    /// Gets the provider  managed by this sink and encodes the data.
    /// @param ops The [DynamicOps] instance serialising the data
    /// @return The encoded data of all providers (not the single provider)
    /// @throws CodecSerialisationException If there was a codec issue saving the data
    <T> T saveProvider(Identifier id, DynamicOps<T> ops)
        throws CodecSerialisationException;
    
    /// Reads a config file from disk and applies the data to all providers managed by this sink.
    /// @param input The input data to read from
    /// @param ops   The [DynamicOps] instance serialising the data
    /// @throws CodecSerialisationException If there was a codec issue loading the data
    <T> void loadAll(T input, DynamicOps<T> ops)
        throws CodecSerialisationException;
    
    /// Gathers all providers managed by this sink and encodes the data.
    /// @param ops The [DynamicOps] instance serialising the data
    /// @return The encoded data of all provider
    /// @throws CodecSerialisationException If there was a codec issue saving the data
    <T> T saveAll(DynamicOps<T> ops)
        throws CodecSerialisationException;
}
