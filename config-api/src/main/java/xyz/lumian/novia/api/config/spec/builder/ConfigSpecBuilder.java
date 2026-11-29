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
package xyz.lumian.novia.api.config.spec.builder;

import net.minecraft.resources.Identifier;
import xyz.lumian.novia.api.config.spec.ConfigSpec;
import xyz.lumian.novia.api.config.spec.GroupSpec;
import xyz.lumian.novia.api.config.spec.PropertySpecMap;
import xyz.lumian.novia.api.core.util.JsonPointer;

import java.util.function.Consumer;
import java.util.function.Supplier;



//**********************************************************************************************************************
public class ConfigSpecBuilder<Container>
{
    //******************************************************************************************************************
    public static <Container> ConfigSpecBuilder<Container> create(final Class<Container> containerClass,
                                                                  final Consumer<GroupBuilder<Container>> rootBuilder)
    {
        final ConfigSpecBuilder<Container> builder = new ConfigSpecBuilder<>(containerClass);
        rootBuilder.accept(builder.rootBuilder);
        return builder;
    }
    
    //******************************************************************************************************************
    private final PropertySpecMap<Container> flatSpecs = new PropertySpecMap<>();
    private final GroupBuilder<Container>    rootBuilder;
    private final Class<Container>           containerClass;
    
    //******************************************************************************************************************
    ConfigSpecBuilder(final Class<Container> containerClass)
    {
        this.rootBuilder    = new GroupBuilder<>(this.flatSpecs, false, true);
        this.containerClass = containerClass;
    }
    
    //==================================================================================================================
    /// Builds a new configuration specification with the given language backend.
    /// @param id        The [Identifier] of the specification
    /// @param generator The generator function needed to construct new container instances
    /// @return The built configuration specification
    public ConfigSpec<Container> build(final Identifier id, final Supplier<Container> generator)
    {
        final GroupSpec<Container> root_group = this.rootBuilder.build(JsonPointer.ROOT);
        return new ConfigSpec<>(this.flatSpecs, root_group, id, generator, this.containerClass);
    }
}
