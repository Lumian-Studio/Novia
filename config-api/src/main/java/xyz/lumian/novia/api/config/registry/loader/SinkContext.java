package xyz.lumian.novia.api.config.registry.loader;

import com.mojang.serialization.DynamicOps;
import net.minecraft.resources.Identifier;
import xyz.lumian.novia.api.core.serialisation.dynops.CodecSerialisationException;
import xyz.lumian.novia.api.core.serialisation.dynops.DynamicOpsSerialisers;
import xyz.lumian.novia.api.core.serialisation.dynops.IDynamicOpsSerialiser;

import java.nio.file.Path;



//**********************************************************************************************************************
public record SinkContext<T>(
    IConfigSink   sink,
    DynamicOps<T> ops
)
{
    //******************************************************************************************************************
    public static final String DEFAULT_CONFIG_EXTENSION = ".cfg";
    
    //******************************************************************************************************************
    /// Creates a relative path string of the contextual sink and a guessed extension string based on the [DynamicOps]
    /// instance provided.
    ///
    /// If an extension could not be fetched successfully, a default value (".cfg") will be used instead.
    public String createRelativePath()
    {
        return (this.sink.getFilePath() + '.' + this.getSerialiser().getPreferredExtension());
    }
    
    /// Creates an absolute [Path] of the contextual sink and a guessed extension string based on the [DynamicOps]
    /// instance provided.
    ///
    /// If an extension could not be fetched successfully, a default value (".cfg") will be used instead.
    public Path createAbsolutePath(final Path configDir) { return configDir.resolve(this.createRelativePath()); }
    
    /// Gets the [IDynamicOpsSerialiser] instance for this context's [DynamicOps] instance.
    public IDynamicOpsSerialiser<T> getSerialiser() { return DynamicOpsSerialisers.get(this.ops).orElseThrow(); }
    
    //******************************************************************************************************************
    public void loadProvider(final Identifier id, final T input) throws CodecSerialisationException
    {
        this.sink.loadProvider(id, input, this.ops);
    }
    
    public T saveProvider(final Identifier id) throws CodecSerialisationException
    {
        return this.sink.saveProvider(id, this.ops);
    }
    
    public void loadAll(final T input) throws CodecSerialisationException
    {
        this.sink.loadAll(input, this.ops);
    }
    
    public T saveAll() throws CodecSerialisationException
    {
        return this.sink.saveAll(this.ops);
    }
}
