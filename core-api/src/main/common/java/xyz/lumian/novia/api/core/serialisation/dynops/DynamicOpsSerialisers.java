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
package xyz.lumian.novia.api.core.serialisation.dynops;

import com.google.gson.*;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JavaOps;
import com.mojang.serialization.JsonOps;
import net.minecraft.nbt.*;
import org.apache.commons.io.IOUtils;
import xyz.lumian.novia.api.core.Novia;
import xyz.lumian.novia.api.core.util.RefUtils;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.stream.Collectors;



//**********************************************************************************************************************
/// The registry for all registered dynamic ops serialisers.
public abstract class DynamicOpsSerialisers
{
    //******************************************************************************************************************
    public static abstract class TextSerialiser<T>
        implements IDynamicOpsSerialiser<T>
    {
        //**************************************************************************************************************
        @Override public boolean isReadableDataFormat() { return true; }
        
        //==============================================================================================================
        @Override
        public DataResult<T> deserialise(final InputStream stream)
            throws IOException
        {
            Objects.requireNonNull(stream);
            return this.deserialiseString(IOUtils.toString(stream, StandardCharsets.UTF_8));
        }
        
        @Override
        public void serialise(final T input, final OutputStream stream)
            throws IOException
        {
            Objects.requireNonNull(input);
            Objects.requireNonNull(stream);
            IOUtils.write(this.serialiseString(input), stream, StandardCharsets.UTF_8);
        }
    }
    
    public static abstract class BinarySerialiser<T>
        implements IDynamicOpsSerialiser<T>
    {
        //**************************************************************************************************************
        @Override public boolean isReadableDataFormat() { return false; }
        
        //==============================================================================================================
        @Override public String serialiseString(final T input) { throw new UnsupportedOperationException(); }
        
        @Override
        public DataResult<T> deserialiseString(final String input)
        {
            throw new UnsupportedOperationException();
        }
    }
    
    public static class DelegateSerialiser<T>
        implements IDynamicOpsSerialiser<T>
    {
        //**************************************************************************************************************
        private final IDynamicOpsSerialiser<T> delegate;
        
        //**************************************************************************************************************
        public DelegateSerialiser(final IDynamicOpsSerialiser<T> delegate) { this.delegate = delegate; }
        
        //**************************************************************************************************************
        @Override public String[] getFileExtensions() { return this.delegate.getFileExtensions(); }
        @Override public DynamicOps<T> getOps() { return this.delegate.getOps(); }
        @Override public boolean isReadableDataFormat() { return this.delegate.isReadableDataFormat(); }
        
        //==============================================================================================================
        @Override
        public DataResult<T> deserialise(final InputStream stream) throws IOException
        {
            return this.delegate.deserialise(stream);
        }
        
        @Override
        public void serialise(final T output, final OutputStream stream) throws IOException
        {
            this.delegate.serialise(output, stream);
        }
        
        @Override
        public DataResult<T> deserialiseString(final String input) { return this.delegate.deserialiseString(input); }
        
        @Override public String serialiseString(final T output) { return this.delegate.serialiseString(output); }
    }
    
    //==================================================================================================================
    public static class Json
        extends TextSerialiser<JsonElement>
    {
        //**************************************************************************************************************
        public static final Json INSTANCE = new Json();
        
        //--------------------------------------------------------------------------------------------------------------
        private static final Gson GSON = new GsonBuilder()
            .serializeNulls()
            .setPrettyPrinting()
            .setStrictness(Strictness.LENIENT)
            .create();
        
        //**************************************************************************************************************
        @Override public String[]                getFileExtensions() { return new String[] { "json" }; }
        @Override public DynamicOps<JsonElement> getOps()            { return JsonOps.INSTANCE; }
        
        //==============================================================================================================
        @Override
        public DataResult<JsonElement> deserialise(final InputStream stream)
            throws IOException
        {
            try (
                final var reader = new InputStreamReader(stream, StandardCharsets.UTF_8);
                final var json   = Json.GSON.newJsonReader(reader)
            )
            {
                return DataResult.success(Json.GSON.fromJson(json, JsonElement.class));
            }
            catch (final JsonSyntaxException ex)
            {
                final String message = ex.getMessage();
                return DataResult.error(() -> message);
            }
        }
        
        @Override
        public void serialise(final JsonElement input, final OutputStream stream)
            throws IOException
        {
            try (
                final var writer = new OutputStreamWriter(stream, StandardCharsets.UTF_8);
                final var json   = Json.GSON.newJsonWriter(writer)
            )
            {
                Json.GSON.toJson(input, json);
            }
        }
        
        @Override
        public DataResult<JsonElement> deserialiseString(final String input)
        {
            try
            {
                return DataResult.success(Json.GSON.fromJson(input, JsonElement.class));
            }
            catch (final JsonSyntaxException ex)
            {
                final String message = ex.getMessage();
                return DataResult.error(() -> message);
            }
        }
        
        @Override
        public String serialiseString(final JsonElement input)
        {
            return Json.GSON.toJson(input, String.class);
        }
    }
    
    //==================================================================================================================
    public static class Nbt
        extends BinarySerialiser<Tag>
    {
        //**************************************************************************************************************
        public static final Nbt INSTANCE = new Nbt();
        
        //**************************************************************************************************************
        @Override public String[]        getFileExtensions() { return new String[] { "dat" }; }
        @Override public DynamicOps<Tag> getOps()            { return NbtOps.INSTANCE; }
        
        //==============================================================================================================
        @Override
        public DataResult<Tag> deserialise(final InputStream input)
            throws IOException
        {
            try
            {
                return DataResult.success(NbtIo.readCompressed(input, NbtAccounter.unlimitedHeap()));
            }
            catch (final NbtAccounterException ex)
            {
                final String message = ex.getMessage();
                return DataResult.error(() -> message);
            }
        }

        @Override
        public void serialise(final Tag input, final OutputStream output)
            throws IOException
        {
            NbtIo.writeCompressed((CompoundTag) input, output);
        }
    }
    
    public static class Java
        extends BinarySerialiser<Object>
    {
        //**************************************************************************************************************
        public static final Java INSTANCE = new Java();
        
        //**************************************************************************************************************
        @Override public String[]           getFileExtensions() { return new String[] { "ser" }; }
        @Override public DynamicOps<Object> getOps()            { return JavaOps.INSTANCE; }
        
        //==============================================================================================================
        @Override
        public DataResult<Object> deserialise(final InputStream input)
            throws IOException
        {
            try
            {
                return DataResult.success((new ObjectInputStream(input)).readObject());
            }
            catch (final ClassNotFoundException
                | InvalidClassException
                | StreamCorruptedException
                | OptionalDataException
                ex
            )
            {
                final String message = ex.getMessage();
                return DataResult.error(() -> message);
            }
        }

        @Override
        public void serialise(final Object input, final OutputStream output)
            throws IOException
        {
            (new ObjectOutputStream(output)).writeObject(input);
        }
    }
    
    //******************************************************************************************************************
    private static final List<IDynamicOpsSerialiser<?>> PROVIDERS = Collections.synchronizedList(new ArrayList<>());
    
    //==================================================================================================================
    static
    {
        DynamicOpsSerialisers.registerInternal(new Json());
        DynamicOpsSerialisers.registerInternal(new Nbt());
        DynamicOpsSerialisers.registerInternal(new Java());
    }
    
    //******************************************************************************************************************
    /// Gets a [DynamicOps] serialiser that can read from and write to files based on the given dyn-ops instance.
    ///
    /// Other than [#getNative(DynamicOps)], this gets an ops-injected variant of the native [IDynamicOpsSerialiser]
    /// (see [IDynamicOpsSerialiser#inject(DynamicOps)]).
    ///
    /// @param ops The [DynamicOps] instance to get the serialiser for
    /// @return The serialiser or null if none was found
    /// @param <T> Type of object the dyn-ops instance manages
    public static <T> Optional<IDynamicOpsSerialiser<T>> get(final DynamicOps<T> ops)
    {
        return DynamicOpsSerialisers.getNative(ops)
            .map(ser -> ser.inject(ops));
    }
    
    /// Gets a [DynamicOps] serialiser that can read from and write to files based on the given dyn-ops instance.
    ///
    /// Other than [#get(DynamicOps)], this gets the native [IDynamicOpsSerialiser] without ops injection
    /// (see [IDynamicOpsSerialiser#inject(DynamicOps)]).
    ///
    /// @param ops The [DynamicOps] instance to get the serialiser for
    /// @return The serialiser or null if none was found
    /// @param <T> Type of object the dyn-ops instance manages
    /// @deprecated Unless the native serialiser is explicitly needed, [#get(DynamicOps)] should be preferred.
    @SuppressWarnings("unchecked")
    @Deprecated
    public static <T> Optional<IDynamicOpsSerialiser<T>> getNative(final DynamicOps<T> ops)
    {
        final Optional<IDynamicOpsSerialiser<?>> serialiser_opt;
        
        synchronized (DynamicOpsSerialisers.PROVIDERS)
        {
            serialiser_opt = DynamicOpsSerialisers.PROVIDERS.stream()
                .filter(ser -> ser.getOps().getClass() == ops.getClass())
                .findFirst();
        }
        
        return serialiser_opt
            .map(ser -> (IDynamicOpsSerialiser<T>) ser);
    }
    
    /// Finds all registered serialisers that match the file extension.
    /// @param extension The file extension (with or without leading '.')
    /// @return A set of [IDynamicOpsSerialiser], or empty if none were found
    public static Set<IDynamicOpsSerialiser<?>> findByExtension(final String extension)
    {
        final String extension_adjusted = (extension.startsWith(".") ? extension.substring(1) : extension);
        
        synchronized (DynamicOpsSerialisers.PROVIDERS)
        {
            return DynamicOpsSerialisers.PROVIDERS.stream()
                .filter(ser -> Arrays.stream(ser.getFileExtensions()).anyMatch(RefUtils.equal(extension_adjusted)))
                .collect(Collectors.toSet());
        }
    }
    
    /// Finds the first matching registered serialiser that matches the file extension.
    /// @param extension The file extension (with or without leading '.')
    /// @return An optional of an [IDynamicOpsSerialiser], or empty if none was found
    public static Optional<IDynamicOpsSerialiser<?>> findFirstByExtension(final String extension)
    {
        final String extension_adjusted = (extension.startsWith(".") ? extension.substring(1) : extension);
        
        synchronized (DynamicOpsSerialisers.PROVIDERS)
        {
            return DynamicOpsSerialisers.PROVIDERS.stream()
                .filter(ser -> Arrays.stream(ser.getFileExtensions()).anyMatch(RefUtils.equal(extension_adjusted)))
                .findFirst();
        }
    }
    
    /// Gets the first [IDynamicOpsSerialiser#getPreferredExtension()] that matches the given `ops` instance.
    /// @param ops The [DynamicOps] instance to get the extension for
    /// @return The preferred extension string, or empty if none was found
    public static Optional<String> getPreferredExtensionFor(final DynamicOps<?> ops)
    {
        return DynamicOpsSerialisers.getNative(ops)
            .map(IDynamicOpsSerialiser::getPreferredExtension);
    }
    
    //==================================================================================================================
    /// Registers a custom serialiser for the given [DynamicOps] class.
    /// @param serialiser The serialiser to register
    /// @throws DynOpsRegistryException If a serialiser with that [DynamicOps] class had already been registered
    /// @param <T> Type of object the dynops instance manages
    public static <T> void register(final IDynamicOpsSerialiser<T> serialiser)
    {
        final var     ops_class = serialiser.getOps().getClass();
        final boolean any_match;
        
        synchronized (DynamicOpsSerialisers.PROVIDERS)
        {
            any_match = DynamicOpsSerialisers.PROVIDERS.stream().anyMatch(s -> (s.getOps().getClass() == ops_class));
        }
        
        if (any_match)
        {
            throw new DynOpsRegistryException("a serialiser for dyn-ops " + ops_class.getSimpleName()
                                                  + " was already registered");
        }
        
        DynamicOpsSerialisers.registerInternal(serialiser);
    }
    
    //------------------------------------------------------------------------------------------------------------------
    private static <T> void registerInternal(final IDynamicOpsSerialiser<T> serialiser)
    {
        if (serialiser.getFileExtensions().length == 0)
        {
            Novia.runIfDev(() -> Novia.LOGGER.warn(
                "serialiser for dyn-ops {} was registered without extensions, "
                    + "this may cause issues further down the line",
                serialiser.getOps().getClass().getSimpleName()));
        }
        
        DynamicOpsSerialisers.PROVIDERS.add(serialiser);
    }
}
