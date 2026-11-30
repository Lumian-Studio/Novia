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

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import org.jetbrains.annotations.ApiStatus;

import java.io.*;



//**********************************************************************************************************************
/// Interface describing an abstracting adapter to a serialisation backend such as Jackson or GSON.
/// @param <T> The deserialised object type (such as [com.google.gson.JsonElement])
public interface IDynamicOpsSerialiser<T>
{
    //******************************************************************************************************************
    /// Determines all valid file extensions that this serialiser accepts.
    /// The file extensions should be ordered by conventional occurrence
    /// (e.g. "yaml" first as it is more conventional than "yml", see [#getPreferredExtension()]).
    /// overwritten.
    /// @return An array of all valid file extensions
    String[] getFileExtensions();
    
    /// Gets the associated [DynamicOps] instance for this data format.
    /// @return The associated [DynamicOps] instance
    DynamicOps<T> getOps();
    
    /// Gets the preferred file extension for files that is picked in an implicit context.
    /// By default, this is the first extension returned by [#getFileExtensions()], if this is not correct this method
    /// should be overridden.
    /// @return The preferred file extension
    default String getPreferredExtension() { return this.getFileExtensions()[0]; }
    
    //==================================================================================================================
    /// Can be overridden to get a new serialiser of this one, which might behave differently depending on the given
    /// [DynamicOps].
    ///
    /// The default implementation will always return the same [IDynamicOpsSerialiser] unless the given `ops`
    /// instance differs from the native serialiser's one.
    @ApiStatus.OverrideOnly
    default IDynamicOpsSerialiser<T> inject(final DynamicOps<T> ops)
    {
        if (ops == this.getOps())
        {
            return this;
        }
        
        return new DynamicOpsSerialisers.DelegateSerialiser<>(this)
        {
            @Override public DynamicOps<T> getOps() { return ops; }
        };
    }
    
    //==================================================================================================================
    /// {@return whether this data format is in a human-readable representation}
    boolean isReadableDataFormat();
    
    //==================================================================================================================
    /// Takes the given input stream and converts it into the serialiser's preferred representation.
    /// @param stream The [InputStream] to read from
    /// @return The data
    DataResult<T> deserialise(InputStream stream) throws IOException;
    
    /// Takes the given de-serialised object and writes it to the given output stream.
    /// @param output The data to write
    /// @param stream The [OutputStream] to write to
    void serialise(T output, OutputStream stream) throws IOException;
    
    /// Takes the given input string and converts it into the serialiser's preferred representation.
    /// @param input The string to parse
    /// @return The serialiser's abstract data representation object
    DataResult<T> deserialiseString(String input);
    
    /// Takes the given de-serialised object and returns it as a serialised string.
    /// @param output The data to write
    /// @return The string representing the serialised input
    String serialiseString(T output);
    
    //==================================================================================================================
    /// Decodes the given stream with the given codec and returns a result.
    /// @param stream The [InputStream] to read from
    /// @param codec  The [Codec] the data supposedly is serialised in
    /// @return The intermediate [DataResult] of the decoding operation in the serialiser's object representation paired
    ///         with the result object of the operation
    default <R> DataResult<Pair<R, T>> decode(final InputStream stream, final Codec<R> codec)
        throws IOException
    {
        return this.deserialise(stream)
            .flatMap(input -> codec.parse(this.getOps(), input).map(result -> Pair.of(result, input)));
    }
    
    default <R> DataResult<R> parse(final InputStream stream, final Codec<R> codec)
        throws IOException
    {
        return this.decode(stream, codec).map(Pair::getFirst);
    }
    
    /// Decodes the given string with the given codec and returns a result.
    /// @param input The string to parse
    /// @param codec  The [Codec] the data supposedly is serialised in
    /// @return The intermediate [DataResult] of the encoding operation in the serialiser's object representation paired
    ///         with the result object of the operation
    default <R> DataResult<Pair<R, T>> decodeString(final String input, final Codec<R> codec)
    {
        return this.deserialiseString(input)
            .flatMap(input_t -> codec.parse(this.getOps(), input_t)
                 .map(result -> Pair.of(result, input_t)));
    }
    
    default <R> DataResult<R> parseString(final String input, final Codec<R> codec)
    {
        return this.decodeString(input, codec).map(Pair::getFirst);
    }
    
    /// Encodes the given input object with the given codec and writes it to the stream.
    /// @param stream The [OutputStream] to write to
    /// @param input  The object to encode
    /// @param codec  The [Codec] to encode the object with
    /// @return The intermediate [DataResult] of the encoding operation in the serialiser's object representation
    default <R> DataResult<T> encode(final OutputStream stream, final R input, final Codec<R> codec)
        throws IOException
    {
        final DataResult<T> result = codec.encodeStart(this.getOps(), input);
        
        if (result.isSuccess())
        {
            this.serialise(result.getOrThrow(), stream);
        }
        
        return result;
    }
    
    /// Encodes the given input object with the given codec and returns the result as a string.
    /// @param input The object to encode
    /// @param codec The [Codec] to encode the object with
    /// @return The intermediate [DataResult] of the encoding operation in the serialiser's object representation paired
    ///         with the result string of the operation
    default <R> DataResult<Pair<String, T>> encodeString(final R input, final Codec<R> codec)
    {
        return codec.encodeStart(this.getOps(), input).map(input_t -> Pair.of(this.serialiseString(input_t), input_t));
    }
}
