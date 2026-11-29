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
package xyz.lumian.novia.api.testmod;

import com.mojang.serialization.Codec;
import net.minecraft.resources.Identifier;
import xyz.lumian.novia.api.config.property.Property;
import xyz.lumian.novia.api.config.schema.builtin.ConstantSchema;
import xyz.lumian.novia.api.config.schema.builtin.EnumSchema;
import xyz.lumian.novia.api.config.schema.builtin.RangeSchema;
import xyz.lumian.novia.api.config.spec.ConfigSpec;
import xyz.lumian.novia.api.core.serialisation.Value;

import java.util.*;



//**********************************************************************************************************************
public record WidgetTestConfig(
    Property<Integer> format,
    
    Property<String>              string,
    Property<Number>              number,
    Property<Boolean>             bool,
    Property<Boolean>             bool2,
    Property<Boolean>             bool3,
    Property<Optional<Boolean>>   optional,
    Property<List<Value>>         list,
    Property<Map<String, String>> map,
    Property<Test>                enumm,
    
    Property<String> weather,
    Property<Double> ranged
)
{
    //******************************************************************************************************************
    public enum Test
    {
        YES,
        NO,
        MAYBE,
        I_DONT_KNOW,
        ;
    }
    
    //******************************************************************************************************************
    public static final int CURRENT_FORMAT = 1;
    
    // We use the id for the provider as well as the specification, this is fine as long as we don't have multiple
    // providers for the same specification
    public static final Identifier ID = Identifier.fromNamespaceAndPath(TestDefine.ID, "widget_test");
    
    //==================================================================================================================
    public static final ConfigSpec<WidgetTestConfig> SPEC = ConfigSpec.builder(WidgetTestConfig.class, (b -> b
        // a constant property schema, the value may never change, if it does it is an error
        // (useful for e.g. config format version numbers)
        .withInt("format")
            .setSchema(new ConstantSchema<>(CURRENT_FORMAT))
            .forGetter(WidgetTestConfig::format)
        
        // we want all these options to be synced between server <-> client
        .setSyncedByDefault(true)
        .withGroup("primitives", bg -> bg
            .withString  ("string",                                                   WidgetTestConfig::string)
            .withNumber  ("number",                                                   WidgetTestConfig::number)
            .withBool    ("bool",                                                     WidgetTestConfig::bool)
            .withBool    ("bool2",                                                    WidgetTestConfig::bool2)
            .withBool    ("bool3",                                                    WidgetTestConfig::bool3)
            .withOptional("optional", Codec.BOOL,                                     WidgetTestConfig::optional)
            .withProperty("list",     Value.CODEC.listOf(),                           WidgetTestConfig::list)
            .withProperty("map",      Codec.unboundedMap(Codec.STRING, Codec.STRING), WidgetTestConfig::map)
            .withEnum    ("enum",     Test.class,                                     WidgetTestConfig::enumm))
        
        // these properties should be available on the client and the server, but we don't want them to be synced
        .setSyncedByDefault(false)
        
        // let's make all following properties unrequired, that means, they do NOT have to be mentioned in the
        // configuration in which case they will keep whatever they already have
        .setRequiredByDefault(false)
        
        .withGroup("complex", (bg -> bg
            // however, we still want the group to be in the configuration
            .setRequired(true)
            
            // a property with an enum schema, given the elements listed in the schema, only these can occur as property
            // values
            .withString("weather")
                .setSchema(new EnumSchema<>(String::equalsIgnoreCase, "rainy", "sunny", "cloudy"))
                .forGetter(WidgetTestConfig::weather)
            
            // a ranged double schema, the value may not fall out of range 6 to 7, otherwise it is an error
            .withDouble("ranged")
                .setSchema(new RangeSchema<>(6.0, 7.0))
                .forGetter(WidgetTestConfig::ranged)))))
        
        .build(WidgetTestConfig.ID, WidgetTestConfig::new);
    
    //******************************************************************************************************************
    // make it private so we can't accidentally construct it and run into an unbound container
    private WidgetTestConfig()
    {
        this(
            new Property<>(WidgetTestConfig.CURRENT_FORMAT),
            
            new Property<>("Hello world!"),
            new Property<>(400),
            new Property<>(true),
            new Property<>(false),
            new Property<>(true),
            new Property<>(Optional.empty()),
            new Property<>(List.of()),
            new Property<>(Map.of()),
            new Property<>(Test.MAYBE),
            
            new Property<>("rainy"),
            new Property<>(6.7)
        );
    }
}
