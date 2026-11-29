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
package xyz.lumian.novia.api.config;

import com.mojang.serialization.DataResult;
import net.minecraft.resources.Identifier;
import org.apache.commons.io.IOUtils;
import org.jetbrains.annotations.Nullable;
import xyz.lumian.novia.api.config.provider.BaseSharedProvider;
import xyz.lumian.novia.api.config.registry.ConfigRegistry;
import xyz.lumian.novia.api.config.registry.loader.SinkContext;
import xyz.lumian.novia.api.core.Novia;
import xyz.lumian.novia.api.core.serialisation.dynops.CodecSerialisationException;

import java.io.IOException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;



//**********************************************************************************************************************
public final class ConfigManager
{
    //******************************************************************************************************************
    public static final ConfigRegistry REGISTRY = new ConfigRegistry();

    //------------------------------------------------------------------------------------------------------------------
    @Nullable
    private static ConfigManager INSTANCE = null;
    
    //******************************************************************************************************************
    public static ConfigManager getInstance()
    {
        if (ConfigManager.INSTANCE == null)
        {
            throw new IllegalStateException("Config manager has not yet been initialized");
        }
        
        return ConfigManager.INSTANCE;
    }
    
    //******************************************************************************************************************
    private final Path           configDir;
    private final IConfigHandler handler;
    
    @Nullable
    private Set<Path> success = new HashSet<>();
    
    @Nullable
    private Set<Path> failed = new HashSet<>();
    
    //******************************************************************************************************************
    public ConfigManager(final Path configDir, final IConfigHandler handler)
    {
        if (ConfigManager.INSTANCE != null)
        {
            throw new IllegalStateException("Config manager had already been initialized");
        }
        
        ConfigManager.INSTANCE = this;
        
        this.configDir = configDir;
        this.handler   = handler;
        
        ConfigManager.REGISTRY.freeze();
        ConfigManager.REGISTRY.streamSinks().forEach(this::initialiseProviders);
        
        Novia.LOGGER.info("Loaded {} configurations and failed {}", this.success.size(), this.failed.size());
        Novia.LOGGER.debug("Loaded: {}", this.success);
        Novia.LOGGER.debug("Failed: {}", this.failed);
        this.success = null;
        this.failed  = null;
        
        this.handler.onRegistryFrozen(ConfigManager.REGISTRY);
    }
    
    //==================================================================================================================
    /// Gets Minecraft's configuration directory.
    /// @return The config directory path
    public Path getConfigDir() { return this.configDir; }
    
    /// Gets the file path for the given config ID.
    /// @param id The ID of the configuration
    /// @return An optional containing the file path, or empty if no provider has been found for the given id
    public Optional<Path> getFileForId(final Identifier id)
    {
        return ConfigManager.REGISTRY.findSinkForProvider(id)
            .map(ctx -> ctx.createAbsolutePath(this.configDir));
    }
    
    //==================================================================================================================
    private <T> void initialiseProviders(final SinkContext<T> context)
    {
        final String rel_file = context.createRelativePath();
        final Path   file     = this.configDir.resolve(rel_file);
        
        if (!Files.exists(file))
        {
            final String template = ("config_templates/" + rel_file);
            boolean copied = false;
            
            try
            {
                final URL url = this.getClass().getClassLoader().getResource(template);
                Files.createDirectories(file.getParent());
                
                if (url != null)
                {
                    IOUtils.copy(url, file.toFile());
                    copied = true;
                }
                else
                {
                    Novia.LOGGER.debug("Could not find configuration template '{}', generating default", template);
                }
            }
            catch (final IOException ex)
            {
                Novia.LOGGER.error("Could not copy configuration template '{}'", template, ex);
            }
            
            if (!copied)
            {
                try (final var out = Files.newOutputStream(file))
                {
                    final T output = context.saveAll();
                    context.getSerialiser().serialise(output, out);
                    Objects.requireNonNull(this.success).add(file);
                }
                catch (final IOException | CodecSerialisationException ex)
                {
                    Novia.LOGGER.error("Could not save default configuration '{}'", rel_file, ex);
                    Objects.requireNonNull(this.failed).add(file);
                }
                
                return;
            }
        }
        
        try (final var in = Files.newInputStream(file))
        {
            final DataResult<T> input = context.getSerialiser().deserialise(in);
            
            if (input.isError())
            {
                Novia.LOGGER.error("Could not load configuration '{}', because {}",
                    rel_file, input.error().orElseThrow().message());
                return;
            }
            
            context.loadAll(input.getOrThrow());
            Objects.requireNonNull(this.success).add(file);
        }
        catch (final IOException | CodecSerialisationException ex)
        {
            Novia.LOGGER.error("Could not load configuration '{}'", rel_file, ex);
            Objects.requireNonNull(this.failed).add(file);
        }
    }
    
    //==================================================================================================================
    void sendUpdates(final Identifier id, final List<BaseSharedProvider.SyncValue> updates)
    {
        if (!Novia.getInstance().isServerThread())
        {
            Novia.LOGGER.debug("Tried updating shared provider '{}' on logical client", id);
            return;
        }
        
        this.handler.sendUpdates(id, updates);
    }
}
