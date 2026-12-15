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
package xyz.lumian.novia.vinyl;

import org.gradle.api.Action;
import org.gradle.api.Named;
import org.gradle.api.NamedDomainObjectContainer;
import org.gradle.api.provider.Property;
import org.gradle.api.provider.Provider;
import org.gradle.declarative.dsl.model.annotations.HiddenInDefinition;
import xyz.lumian.novia.vinyl.descriptor.CodeDescriptor;
import xyz.lumian.novia.vinyl.descriptor.InjectionTarget;
import xyz.lumian.novia.vinyl.descriptor.TargetReference;

import java.util.*;
import java.util.function.Function;



//**********************************************************************************************************************
public abstract class VinylExtension
{
    //******************************************************************************************************************
    public static abstract class SourceSetConfig implements Named {}
    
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
    private final Map<CodeDescriptor, TargetReference>     injectionPoints  = new HashMap<>();
    private final Map<String, Collection<InjectionTarget>> injectionTargets = new HashMap<>();
    
    //******************************************************************************************************************
    @HiddenInDefinition
    public Map<CodeDescriptor, TargetReference> getInjectionPoints() { return this.injectionPoints; }
    
    @HiddenInDefinition
    public Provider<Collection<InjectionTarget>> getInjectionTargets()
    {
        return this.getLoader().map(loader -> Optional
            .ofNullable(this.injectionTargets.get(loader))
            .orElse(List.of()));
    }
    
    //==================================================================================================================
    /// Specifies the environment that a set of given injection targets should be filtered for.
    public abstract Property<String> getLoader();
    
    /// Specifies the source sets that Vinyl should be run for.
    public abstract NamedDomainObjectContainer<SourceSetConfig> getSourceSetTargets();
    
    //==================================================================================================================
    public void methodPoint(final Action<PointDescriptorAction> action)
    {
        final DefaultPointDescriptorAction descriptor = new DefaultPointDescriptorAction();
        action.execute(descriptor);
        this.addInjectionPoint(descriptor, CodeDescriptor::parseMethod);
    }
    
    public void fieldPoint(final Action<PointDescriptorAction> action)
    {
        final DefaultPointDescriptorAction descriptor = new DefaultPointDescriptorAction();
        action.execute(descriptor);
        this.addInjectionPoint(descriptor, CodeDescriptor::parseField);
    }
    
    public void initTargets(final String loader, final Collection<String> targetDescriptors)
    {
        this.addTargetPoints(loader, targetDescriptors, InjectionTarget::init);
    }
    
    public void initTargets(final String loader, final String targetDescriptor)
    {
        this.initTargets(loader, List.of(targetDescriptor));
    }
    
    public void execTargets(final String loader, final Collection<String> targetDescriptors)
    {
        this.addTargetPoints(loader, targetDescriptors, InjectionTarget::init);
    }
    
    public void execTargets(final String loader, final String targetDescriptor)
    {
        this.execTargets(loader, List.of(targetDescriptor));
    }
    
    //------------------------------------------------------------------------------------------------------------------
    private void addInjectionPoint(final DefaultPointDescriptorAction result,
                                   final Function<String, CodeDescriptor> generator)
    {
        final String descriptor = result.pointDescriptor;

        if (descriptor.isBlank())
        {
            throw new RuntimeException("injection point descriptor must point to a valid field or method");
        }
        
        if (result.targetClasses.isEmpty())
        {
            throw new RuntimeException("at least one injection model class must be specified");
        }
        
        if (this.injectionPoints.keySet().stream().anyMatch(desc -> desc.toString().equals(descriptor)))
        {
            throw new RuntimeException("duplicate point descriptor: " + descriptor);
        }
        
        final CodeDescriptor desc = generator.apply(descriptor);
        this.injectionPoints.put(desc, TargetReference.create(result.targetClasses, result.targetDescriptor));
    }
    
    private void addTargetPoints(final String loader, final Collection<String> targetDescriptors,
                                 final Function<String, InjectionTarget> generator)
    {
        final Collection<InjectionTarget> targets = this.injectionTargets
            .computeIfAbsent(loader, (k -> new ArrayList<>()));
        
        for (final var descriptor : targetDescriptors)
        {
            if (descriptor.isBlank())
            {
                throw new RuntimeException(
                    "injection model descriptor must be a valid fully qualified method descriptor");
            }
            
            if (targets.stream().anyMatch(desc -> desc.descriptor().toString().equals(descriptor)))
            {
                throw new RuntimeException("duplicate model descriptor: " + descriptor);
            }
            
            targets.add(generator.apply(descriptor));
        }
    }
}
