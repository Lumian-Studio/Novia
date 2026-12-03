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
package xyz.lumian;

import org.gradle.api.Action;
import org.gradle.declarative.dsl.model.annotations.HiddenInDefinition;

import java.util.*;
import java.util.function.Function;



//**********************************************************************************************************************
public abstract class VinylExtension
{
    //******************************************************************************************************************
    public record Target(
        InjectionDescriptor descriptor,
        InjectionTarget     injector
    ) {}
    
    public interface PointDescriptorAction
    {
        //**************************************************************************************************************
        String getPointDescriptor();
        String getTargetDescriptor();
        Collection<String> getTargetClasses();
        void setPointDescriptor(String descriptor);
        void setTargetDescriptor(String descriptor);
        void setTargetClasses(Collection<String> classes);
        void targetClass(String target);
    }
    
    private static class DefaultPointDescriptorAction
        implements PointDescriptorAction
    {
        //**************************************************************************************************************
        private final Set<String> targetClasses = new HashSet<>();
        
        private String pointDescriptor  = "";
        private String targetDescriptor = "";
        
        //**************************************************************************************************************
        @Override public String             getPointDescriptor()  { return this.pointDescriptor; }
        @Override public String             getTargetDescriptor() { return this.targetDescriptor; }
        @Override public Collection<String> getTargetClasses()    { return this.targetClasses; }
        
        //==============================================================================================================
        @Override public void setPointDescriptor (final String descriptor) { this.pointDescriptor  = descriptor; }
        @Override public void setTargetDescriptor(final String descriptor) { this.targetDescriptor = descriptor; }
        
        @Override
        public void setTargetClasses(final Collection<String> classes)
        {
            this.targetClasses.clear();
            this.targetClasses.addAll(classes);
        }
        
        @Override public void targetClass(final String target) { this.targetClasses.add(target); }
    }
    
    //******************************************************************************************************************
    private final Map<InjectionDescriptor, InjectionPoint> injectionPoints  = new HashMap<>();
    private final Set<InjectionTarget>                     injectionTargets = new HashSet<>();
    
    //******************************************************************************************************************
    @HiddenInDefinition
    public Map<InjectionDescriptor, InjectionPoint> getInjectionPoints() { return this.injectionPoints; }
    
    @HiddenInDefinition
    public Set<InjectionTarget> getInjectionTargets() { return this.injectionTargets; }
    
    //==================================================================================================================
    public void methodPoint(final Action<PointDescriptorAction> action)
    {
        final DefaultPointDescriptorAction descriptor = new DefaultPointDescriptorAction();
        action.execute(descriptor);
        this.addInjectionPoint(descriptor, InjectionDescriptor::ofMethod);
    }
    
    public void fieldPoint(final Action<PointDescriptorAction> action)
    {
        final DefaultPointDescriptorAction descriptor = new DefaultPointDescriptorAction();
        action.execute(descriptor);
        this.addInjectionPoint(descriptor, InjectionDescriptor::ofField);
    }
    
    public void initTargets(final Collection<String> targetDescriptor)
    {
        targetDescriptor.forEach(desc -> this.addTargetPoint(desc, InjectionTarget::init));
    }
    
    public void initTarget(final String targetDescriptor)
    {
        this.addTargetPoint(targetDescriptor, InjectionTarget::init);
    }
    
    public void execTargets(final Collection<String> targetDescriptor)
    {
        targetDescriptor.forEach(desc -> this.addTargetPoint(desc, InjectionTarget::exec));
    }
    
    public void execTarget(final String targetDescriptor)
    {
        this.addTargetPoint(targetDescriptor, InjectionTarget::exec);
    }
    
    //------------------------------------------------------------------------------------------------------------------
    private void addInjectionPoint(final DefaultPointDescriptorAction result,
                                   final Function<String, InjectionDescriptor> generator)
    {
        final String descriptor = result.pointDescriptor;

        if (descriptor.isBlank())
        {
            throw new RuntimeException("injection point descriptor must point to a valid field or method");
        }
        
        if (result.targetClasses.isEmpty())
        {
            throw new RuntimeException("at least one injection target class must be specified");
        }
        
        if (this.injectionPoints.keySet().stream().anyMatch(desc -> desc.stringRepresentation().equals(descriptor)))
        {
            throw new RuntimeException("duplicate point descriptor: " + descriptor);
        }
        
        final InjectionDescriptor desc = generator.apply(descriptor);
        this.injectionPoints.put(desc, InjectionPoint.create(result.targetClasses, result.targetDescriptor));
    }
    
    private void addTargetPoint(final String descriptor, final Function<String, InjectionTarget> generator)
    {
        if (descriptor.isBlank())
        {
            throw new RuntimeException("injection point descriptor must point to a valid method");
        }
        
        if (this.injectionTargets.stream()
            .anyMatch(desc -> desc.descriptor().stringRepresentation().equals(descriptor))
        )
        {
            throw new RuntimeException("duplicate target descriptor: " + descriptor);
        }
        
        this.injectionTargets.add(generator.apply(descriptor));
    }
}
