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
package xyz.lumian.novia.api.toml;

import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import org.tomlj.TomlParseOptions;
import org.tomlj.TomlTable;
import org.tomlj.TomlWriteOptions;
import xyz.lumian.novia.api.core.serialisation.Value;
import xyz.lumian.novia.api.core.serialisation.dynops.DynamicOpsSerialisers;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;



//**********************************************************************************************************************
public class TomlOpsSerialiser
    extends DynamicOpsSerialisers.TextSerialiser<Value>
{
    //******************************************************************************************************************
    public static final TomlOpsSerialiser INSTANCE;
    
    public static final TomlParseOptions PARSE = TomlParseOptions.sourceless();
    public static final TomlWriteOptions WRITE = TomlWriteOptions.defaults()
        .withIndent(2)
        .withMaxLineWidth(120)
        .withEntriesAlignedWithHeaders(true)
        .withSpaceInsideArrays(true);
    
    //==================================================================================================================
    static
    {
        INSTANCE = new TomlOpsSerialiser();
        DynamicOpsSerialisers.register(TomlOps.class, INSTANCE);
    }
    
    //******************************************************************************************************************
    public static void initialize() {}
    
    //******************************************************************************************************************
    @Override public String[]          getFileExtensions() { return new String[] { "toml" }; }
    @Override public DynamicOps<Value> getOps()            { return TomlOps.INSTANCE; }
    
    //==================================================================================================================
    @Override
    public DataResult<Value> deserialise(final InputStream stream)
        throws IOException
    {
        return TomlHelper.parse(stream, TomlOpsSerialiser.PARSE);
    }
    
    @Override
    public void serialise(final Value input, final OutputStream stream)
        throws IOException
    {
        TomlHelper.serialise(stream, input, TomlOpsSerialiser.WRITE);
    }
    
    @Override
    public DataResult<Value> deserialiseString(final String input)
    {
        return TomlHelper.parse(input, TomlOpsSerialiser.PARSE);
    }
    
    @Override
    public String serialiseString(final Value input)
    {
        return TomlHelper.serialiseToString(input, TomlOpsSerialiser.WRITE);
    }
}
