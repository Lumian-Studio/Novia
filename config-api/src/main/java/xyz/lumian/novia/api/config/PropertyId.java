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

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.IdentifierException;
import net.minecraft.resources.Identifier;
import org.intellij.lang.annotations.Pattern;
import org.intellij.lang.annotations.Subst;
import xyz.lumian.novia.api.core.util.JsonPointer;
import xyz.lumian.novia.api.config.provider.IConfigProvider;



//**********************************************************************************************************************
/// Describes a location object that resolves config properties in a simple and concise format. Property IDs are simple
/// strings in the `<ID>#<Pointer>` format, where 'ID' is the [Identifier] of an [IConfigProvider] and
/// 'Pointer' a [JsonPointer] pointing to a property of that provider.
/// @param providerId The id of the [IConfigProvider]
/// @param pointer    The [JsonPointer] of the property
public record PropertyId(Identifier providerId, JsonPointer pointer)
{
    //******************************************************************************************************************
    /// The codec for the [PropertyId] class.
    public static final Codec<PropertyId> CODEC = Codec.withAlternative(
        Codec.STRING.comapFlatMap(
            (pid ->
            {
                try
                {
                    return DataResult.success(PropertyId.parse(pid));
                }
                catch (final IdentifierException ex)
                {
                    return DataResult.error(ex::getMessage);
                }
            }),
            PropertyId::toString),
        RecordCodecBuilder.create(instance -> instance
            .group(
                Identifier.CODEC
                    .fieldOf("provider")
                    .forGetter(PropertyId::providerId),
                JsonPointer.CODEC
                    .fieldOf("pointer")
                    .forGetter(PropertyId::pointer))
            .apply(instance, PropertyId::new)));
    
    //******************************************************************************************************************
    /// Creates a new [PropertyId] for the given ID and pointer.
    /// @param namespace The namespace of the ID
    /// @param path      The path of the ID
    /// @param pointer   The pointer to the property
    /// @return A new [PropertyId]
    public static PropertyId of(final String namespace, final String path, final JsonPointer pointer)
    {
        return new PropertyId(Identifier.fromNamespaceAndPath(namespace, path), pointer);
    }
    
    /// Creates a new [PropertyId] for the given ID and pointer.
    /// @param namespace     The namespace of the ID
    /// @param path          The path of the ID
    /// @param pointerString The pointer to the property (see [JsonPointer#compile(String)])
    /// @return A new [PropertyId]
    public static PropertyId of(
        final String namespace,
        final String path,
        
        @Pattern(JsonPointer.FULL_PATTERN)
        @Subst("/")
        final String pointerString
    )
    {
        final JsonPointer pointer = JsonPointer.compile(pointerString);
        
        if (pointer == null)
        {
            throw new IdentifierException("invalid JSON pointer '" + pointerString + "'");
        }
        
        return new PropertyId(Identifier.fromNamespaceAndPath(namespace, path), pointer);
    }
    
    /// Creates a new [PropertyId] for the given ID and pointer.
    /// @param id            The ID as string (see [Identifier#parse(String)])
    /// @param pointerString The pointer to the property (see [JsonPointer#compile(String)])
    /// @return A new [PropertyId]
    public static PropertyId parse(
        final String id,
        
        @Pattern(JsonPointer.FULL_PATTERN)
        @Subst("/")
        final String pointerString
    )
    {
        final JsonPointer pointer = JsonPointer.compile(pointerString);
        
        if (pointer == null)
        {
            throw new IdentifierException("invalid JSON pointer '" + pointerString + "'");
        }
        
        return new PropertyId(Identifier.parse(id), pointer);
    }
    
    /// Tries to parse the whole ID string and, if successful, constructs a new [PropertyId] object.
    /// @param identifier The property (see [PropertyId])
    /// @return A new [PropertyId]
    public static PropertyId parse(final String identifier)
    {
        if (!identifier.contains("#"))
        {
            return new PropertyId(Identifier.parse(identifier), JsonPointer.ROOT);
        }
        
        final int hash_index = identifier.indexOf('#');
        
        @Subst("/")
        final String ptr_expression = identifier.substring(hash_index + 1);
        final String id_expression  = identifier.substring(0, hash_index);
        
        return PropertyId.parse(id_expression, ptr_expression);
    }

    //******************************************************************************************************************
    @Override public String toString() { return (this.providerId() + "#" + this.pointer()); }
}
