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
import org.tomlj.*;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;



//**********************************************************************************************************************
public class TomlHelper
{
    //******************************************************************************************************************
    public static DataResult<TomlTable> parse(final Reader reader, final TomlParseOptions settings)
        throws IOException
    {
        final TomlParseResult result = Toml.parse(reader, settings);
        
        if (result.hasErrors())
        {
            return DataResult.error(() -> result.errors().getFirst().getMessage());
        }
        
        return DataResult.success(result);
    }

    public static DataResult<TomlTable> parse(final InputStream stream, final TomlParseOptions settings)
        throws IOException
    {
        final TomlParseResult result = Toml.parse(stream, settings);
        
        if (result.hasErrors())
        {
            return DataResult.error(() -> result.errors().getFirst().getMessage());
        }
        
        return DataResult.success(result);
    }

    public static DataResult<TomlTable> parse(final Path file, final TomlParseOptions settings)
        throws IOException
    {
        final TomlParseResult result = Toml.parse(file, settings);
        
        if (result.hasErrors())
        {
            return DataResult.error(() -> result.errors().getFirst().getMessage());
        }
        
        return DataResult.success(result);
    }

    public static DataResult<TomlTable> parse(final String text, final TomlParseOptions settings)
    {
        final TomlParseResult result = Toml.parse(text, settings);
        
        if (result.hasErrors())
        {
            return DataResult.error(() -> result.errors().getFirst().getMessage());
        }
        
        return DataResult.success(result);
    }
    
    //==================================================================================================================
    public static void serialise(final Writer writer, final TomlTable table, final TomlWriteOptions settings)
        throws IOException
    {
        table.toToml(writer, settings);
    }

    public static void serialise(final OutputStream stream, final TomlTable table, final TomlWriteOptions settings)
        throws IOException
    {
        try (final OutputStreamWriter writer = new OutputStreamWriter(stream, StandardCharsets.UTF_8))
        {
            TomlHelper.serialise(writer, table, settings);
        }
    }

    public static void serialise(final Path file, final TomlTable table, final TomlWriteOptions settings)
        throws IOException
    {
        Files.writeString(file, table.toToml(settings), StandardCharsets.UTF_8);
    }

    public static String serialiseToString(final TomlTable table, final TomlWriteOptions settings)
    {
        return table.toToml(settings);
    }
}
