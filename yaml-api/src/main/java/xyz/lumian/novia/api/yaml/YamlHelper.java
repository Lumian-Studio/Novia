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
package xyz.lumian.novia.api.yaml;

import com.mojang.serialization.DataResult;
import org.snakeyaml.engine.v2.api.*;
import org.snakeyaml.engine.v2.api.lowlevel.Compose;
import org.snakeyaml.engine.v2.nodes.Node;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;



//**********************************************************************************************************************
public class YamlHelper
{
    //******************************************************************************************************************
    public static DataResult<Node> parse(final Reader reader, final LoadSettings settings)
    {
        return (new Compose(settings)).composeReader(reader)
            .map(DataResult::success)
            .orElseGet(() -> DataResult.error(() -> "could not parse document"));
    }

    public static DataResult<Node> parse(final InputStream stream, final LoadSettings settings)
    {
        return (new Compose(settings)).composeInputStream(stream)
            .map(DataResult::success)
            .orElseGet(() -> DataResult.error(() -> "could not parse document"));
    }

    public static DataResult<Node> parse(final Path file, final LoadSettings settings)
        throws IOException
    {
        try (final var in = Files.newInputStream(file))
        {
            return YamlHelper.parse(in, settings);
        }
    }

    public static DataResult<Node> parse(final String text, final LoadSettings settings)
    {
        return (new Compose(settings)).composeString(text)
            .map(DataResult::success)
            .orElseGet(() -> DataResult.error(() -> "could not parse document"));
    }
    
    //==================================================================================================================
    public static void serialise(final Writer writer, final Node node, final DumpSettings settings)
        throws IOException
    {
        writer.write(YamlHelper.serialiseToString(node, settings));
    }

    public static void serialise(final OutputStream stream, final Node node, final DumpSettings settings)
    {
        final Dump dump = new Dump(settings);
        dump.dumpNode(node, new YamlOutputStreamWriter(stream, StandardCharsets.UTF_8));
    }

    public static void serialise(final Path file, final Node node, final DumpSettings settings)
        throws IOException
    {
        try (final var out = Files.newOutputStream(file))
        {
            YamlHelper.serialise(out, node, settings);
        }
    }

    public static String serialiseToString(final Node node, final DumpSettings settings)
    {
        final Dump          dump   = new Dump(settings);
        final StringBuilder result = new StringBuilder();
        dump.dumpNode(node, YamlHelper.stringBuilder(result));
        return result.toString();
    }
    
    //------------------------------------------------------------------------------------------------------------------
    private static StreamDataWriter stringBuilder(final StringBuilder writer)
    {
        return new StreamDataWriter()
        {
            //**********************************************************************************************************
            @Override public void write(final String str) { writer.append(str); }
            @Override public void write(final String str, int off, int len) { writer.append(str, off, (off + len)); }

            //==========================================================================================================
            @Override public void flush() {}
        };
    }
}
