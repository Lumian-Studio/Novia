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
package xyz.lumian.novia.api.config.spec;

import com.mojang.serialization.*;
import org.jetbrains.annotations.Nullable;
import xyz.lumian.novia.api.config.property.Property;
import xyz.lumian.novia.api.core.util.JsonPointer;

import java.util.Map;
import java.util.stream.Collectors;



//**********************************************************************************************************************
/// Describes an imaginary group of [Property] objects that are only visible in a configurations serialised form.
/// @param pointer     The fully qualified name of this group, to which child properties will be appended to
///                    (see [JSON Pointer](https://www.rfc-editor.org/info/rfc6901/)).
/// @param subSpecs    The sub specifications of this group
/// @param required    If this object is required in the configuration
/// @param <Container> The container type this property specification is a part of
public record GroupSpec<Container>(
    JsonPointer                         pointer,
    Map<String, IConfigSpec<Container>> subSpecs,
    boolean                             required
) implements IConfigSpec<Container>
{
    //******************************************************************************************************************
    @Override public String name() { return "group"; }
    
    /// Gets all child [GroupSpec] objects that are in this group.
    /// @return A [Map] containing all subgroups mapped to their partially qualified name
    public Map<String, GroupSpec<Container>> getChildGroups()
    {
        return this.subSpecs.entrySet().stream()
            .filter(e -> (e.getValue() instanceof GroupSpec<Container>))
            .collect(Collectors.toMap(Map.Entry::getKey, (e -> (GroupSpec<Container>) e.getValue())));
    }

    /// Gets all child [PropertySpec] objects that are in this group.
    /// @return A [Map] of all contained [PropertySpec] objects mapped to their partially qualified name
    public Map<String, PropertySpec<?, Container>> getChildProperties()
    {
        return this.subSpecs.entrySet().stream()
            .filter(e -> (e.getValue() instanceof PropertySpec<?, Container>))
            .collect(Collectors.toMap(Map.Entry::getKey, (e -> (PropertySpec<?, Container>) e.getValue())));
    }
    
    //==================================================================================================================
    @Override
    public <T> DataResult<T> read(final Container context, final DynamicOps<T> ops, final T input)
    {
        final DataResult<MapLike<T>> map_res = ops.getMap(input);
        
        if (map_res.isError())
        {
            return DataResult.error(() -> "configuration root is not a map");
        }
        
        final MapLike<T> map = map_res.getOrThrow();
        
        for (final var entry : this.subSpecs().entrySet())
        {
            @Nullable
            final T                      obj  = map.get(entry.getKey());
            final IConfigSpec<Container> spec = entry.getValue();
            
            if (obj == null)
            {
                if (entry.getValue().required())
                {
                    return DataResult
                        .error(() -> "required " + spec.name() + " '" + spec.pointer() + "' not specified");
                }
                
                continue;
            }
            
            final DataResult<T> result = spec.read(context, ops, obj);
            
            if (result.isError())
            {
                return result;
            }
        }
        
        return DataResult.success(input);
    }
    
    @Override
    public <T> DataResult<T> write(final Container context, final DynamicOps<T> ops)
    {
        final RecordBuilder<T> builder = ops.mapBuilder();
        
        for (final var spec : this.subSpecs.entrySet())
        {
            final DataResult<T> result = spec.getValue().write(context, ops);
            
            if (result.isError())
            {
                return result;
            }
            
            builder.add(spec.getKey(), result.getOrThrow());
        }
        
        return builder.build(ops.empty());
    }
}
