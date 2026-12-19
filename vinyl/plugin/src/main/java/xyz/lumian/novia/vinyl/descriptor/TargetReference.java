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
package xyz.lumian.novia.vinyl.descriptor;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.experimental.Accessors;
import org.jspecify.annotations.Nullable;

import java.io.*;
import java.lang.constant.ClassDesc;
import java.lang.constant.ConstantDescs;
import java.util.Collection;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;



//**********************************************************************************************************************
@Getter
@Accessors(fluent = true)
@AllArgsConstructor
public final class TargetReference
    implements Serializable
{
    //******************************************************************************************************************
    @Nullable
    private final     String         methodName;
    private transient Set<ClassDesc> classDescriptors;
    
    //******************************************************************************************************************
    public static TargetReference create(final Collection<String> classPaths, final String targetMethodName)
    {
        return new TargetReference(
            (targetMethodName.isEmpty() ? null : targetMethodName),
            classPaths.stream()
                .map(ClassDesc::ofDescriptor)
                .collect(Collectors.toSet()));
    }
    
    public static TargetReference parse(final String descriptorString)
    {
        final CodeDescriptor descriptor = CodeDescriptor.parseMethod(descriptorString);
        return new TargetReference(descriptor.getSymbol().name(), Set.of(descriptor.getOwner()));
    }
    
    //******************************************************************************************************************
    public Optional<String> methodName() { return Optional.ofNullable(this.methodName); }
    
    //==================================================================================================================
    @Override
    public String toString()
    {
        final String method_name = (this.methodName().orElse(ConstantDescs.INIT_NAME) + "(...");
        return this.classDescriptors.stream()
            .map(desc -> (desc.descriptorString() + '#' + method_name))
            .toList()
            .toString();
    }
    
    //==================================================================================================================
    @Serial
    private void writeObject(final ObjectOutputStream out)
        throws IOException
    {
        out.defaultWriteObject();
        out.writeInt(this.classDescriptors.size());
        
        for (final var desc : this.classDescriptors)
        {
            out.writeUTF(desc.descriptorString());
        }
    }
    
    @Serial
    private void readObject(final ObjectInputStream in)
        throws IOException, ClassNotFoundException
    {
        in.defaultReadObject();
        
        final int size = in.readInt();
        final Set<ClassDesc> descs = new HashSet<>();
        
        for (int i = 0; i < size; ++i)
        {
            descs.add(ClassDesc.ofDescriptor(in.readUTF()));
        }
        
        this.classDescriptors = descs;
    }
}
