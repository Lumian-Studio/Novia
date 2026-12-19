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
package xyz.lumian.novia.vinyl.task;

import lombok.AccessLevel;
import lombok.Cleanup;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.FileUtils;
import org.apache.commons.lang3.tuple.Pair;
import org.gradle.api.DefaultTask;
import org.gradle.api.GradleException;
import org.gradle.api.file.ConfigurableFileCollection;
import org.gradle.api.file.Directory;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.file.FileCollection;
import org.gradle.api.provider.ListProperty;
import org.gradle.api.provider.MapProperty;
import org.gradle.api.tasks.*;
import org.jspecify.annotations.Nullable;
import xyz.lumian.novia.vinyl.descriptor.*;
import xyz.lumian.novia.vinyl.model.RelationResolver;
import xyz.lumian.novia.vinyl.model.ModelCache;
import xyz.lumian.novia.vinyl.model.TargetModel;
import xyz.lumian.novia.vinyl.model.EffectiveVisibility;
import xyz.lumian.novia.vinyl.transform.FieldTransformer;
import xyz.lumian.novia.vinyl.transform.MethodTransformer;
import xyz.lumian.novia.vinyl.transform.PlatformTransform;
import xyz.lumian.novia.vinyl.transform.VinylInjectionException;
import xyz.lumian.novia.vinyl.util.DescriptorUtil;

import java.io.IOException;
import java.io.Reader;
import java.lang.classfile.*;
import java.lang.classfile.attribute.InnerClassInfo;
import java.lang.classfile.constantpool.ClassEntry;
import java.lang.constant.ClassDesc;
import java.lang.constant.ConstantDescs;
import java.lang.constant.MethodTypeDesc;
import java.lang.reflect.AccessFlag;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.*;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;



//**********************************************************************************************************************
@Slf4j(topic = "Vinyl", access = AccessLevel.PACKAGE)
@CacheableTask
public abstract class PressTask
    extends DefaultTask
{
    //******************************************************************************************************************
    private record PointPair(CodeDescriptor descriptor, TargetReference targetRef) {}
    
    //******************************************************************************************************************
    private static final MethodTypeDesc DEFAULT_FUNC = MethodTypeDesc.of(ConstantDescs.CD_void);
    
    //******************************************************************************************************************
    private static <T> List<Pair<ClassDesc, Set<T>>> createPaths(final Collection<T> contents,
                                                                 final Function<T, CodeDescriptor> getter)
    {
        return contents.stream()
            .collect(Collectors.groupingBy((t -> getter.apply(t).getOwner()), Collectors.toSet())).entrySet().stream()
            .map(Pair::of)
            .toList();
    }
    
    private static Optional<InnerClassInfo> getInnerClassInfo(final ClassModel model, final ClassEntry target)
    {
        return model.findAttribute(Attributes.innerClasses())
            .flatMap(att -> att.classes().stream()
                .filter(info -> info.innerClass().equals(target))
                .findFirst());
    }
    
    private static Predicate<MethodModel> validateAndCreateTargetPredicate(final InjectionTarget target,
                                                                           final ClassModel cmodel,
                                                                           final @Nullable InnerClassInfo icinfo)
    {
        final ISymbolDescriptor symbol = target.descriptor().getSymbol();
        
        return switch (target.type())
        {
            case EXEC ->
            {
                if (symbol.name().equals(ConstantDescs.INIT_NAME))
                {
                    throw new GradleException("injection model '" + target.descriptor()
                        + "' is a constructor, but targets an injection EXEC point");
                }
                
                yield (mmodel -> symbol.test(mmodel.methodTypeSymbol()));
            }
            
            case INIT ->
            {
                if (symbol.name().equals(ConstantDescs.INIT_NAME))
                {
                    if (icinfo != null && !icinfo.has(AccessFlag.STATIC))
                    {
                        throw new GradleException("invalid model class '" + cmodel.thisClass().asInternalName()
                            + "', constructor targeting injection model must either be an outer "
                            + "class or static inner class");
                    }
                    
                    if (cmodel.flags().has(AccessFlag.ABSTRACT) || cmodel.flags().has(AccessFlag.INTERFACE))
                    {
                        throw new GradleException("invalid model class '" + cmodel.thisClass().asInternalName()
                            + "', constructor targeting injection model must not be an abstract class or interface");
                    }
                }
                
                if (!PressTask.isPlatformCompliantInitialiser(symbol::test))
                {
                    throw new GradleException("injection INIT model '" + target.descriptor()
                        + "' has invalid parameters: " + ((MethodDescriptor) symbol).methodDesc().parameterList());
                }
                
                yield (mmodel -> PressTask.isPlatformCompliantInitialiser(mmodel.methodTypeSymbol()::equals));
            }
        };
    }
    
    private static EffectiveVisibility computeEffectiveVisibility(final ClassModel model, final InnerClassInfo info,
                                                                  final ModelCache cache)
    {
        if (info.innerName().isEmpty() || info.outerClass().isEmpty())
        {
            return EffectiveVisibility.PRIVATE;
        }
        
        EffectiveVisibility visibility = EffectiveVisibility.PUBLIC;
        InnerClassInfo      info_2     = info;
        ClassEntry          top        = null;
        
        while (info_2 != null)
        {
            final EffectiveVisibility new_visibility = EffectiveVisibility.determine(info_2.flags());
            visibility = (new_visibility.ordinal() < visibility.ordinal() ? new_visibility : visibility);
            
            if (visibility == EffectiveVisibility.PRIVATE)
            {
                return EffectiveVisibility.PRIVATE;
            }
            
            top = info_2.outerClass().orElse(null);
            
            if (top == null)
            {
                return EffectiveVisibility.PRIVATE;
            }
            
            info_2 = PressTask.getInnerClassInfo(model, top).orElse(null);
        }
        
        final ClassDesc  desc      = top.asSymbol();
        final ClassModel top_model = cache.tryGetOrCreateModel(desc); // hahaha "top model", get it? wait.............. am I outside my self-imposed character limit just for this comment? NAH THAT's... (don't tell Mojang, maybe they will still hire me)
        
        final EffectiveVisibility top_visibility = EffectiveVisibility.determine(top_model.flags().flags());
        return (top_visibility.ordinal() < visibility.ordinal() ? top_visibility : visibility);
    }
    
    private static boolean isPlatformCompliantInitialiser(final Predicate<MethodTypeDesc> methodDescriptor)
    {
        return methodDescriptor.test(PressTask.DEFAULT_FUNC);
    }
    
    private static Set<TargetModel> parseTargets(final Path baseDir, final FileCollection files,
                                                 final Collection<InjectionTarget> targets,
                                                 final ModelCache modelCache)
    {
        if (targets.isEmpty())
        {
            return Set.of();
        }
        
        final Set<TargetModel>                            results     = new HashSet<>();
        final List<Pair<ClassDesc, Set<InjectionTarget>>> target_list = PressTask
            .createPaths(targets, InjectionTarget::descriptor);
        
        for (final var target_def : target_list)
        {
            final Path file = baseDir.resolve(DescriptorUtil.getPathName(target_def.getLeft()));
            
            if (!files.contains(file.toFile()))
            {
                throw new RuntimeException("class '" + file + "' not found or not part of project");
            }
            
            final ClassModel               cmodel     = modelCache.tryGetOrCreateModel(target_def.getLeft());
            final Optional<InnerClassInfo> icinfo_opt = PressTask.getInnerClassInfo(cmodel, cmodel.thisClass());
            
            icinfo_opt.ifPresent(ici ->
            {
                if (!ici.has(AccessFlag.STATIC))
                {
                    throw new GradleException("inner class " + cmodel.thisClass().asInternalName()
                                              + " has injection targets but is declared non-static");
                }
            });
            
            final EffectiveVisibility container_visibility = (icinfo_opt.isPresent()
                ? PressTask.computeEffectiveVisibility(cmodel, icinfo_opt.orElseThrow(), modelCache)
                : EffectiveVisibility.determine(cmodel.flags().flags()));
            
            if (container_visibility == EffectiveVisibility.PRIVATE)
            {
                throw new GradleException("invalid target container '" + cmodel.thisClass().asInternalName()
                    + "', effective visibility of class is private which is not allowed");
            }
            
            if (container_visibility.isRestricted())
            {
                log.warn("target container '{}' has effective {} visibility, "
                            + "this may or may not cause problems downstream",
                        cmodel.thisClass().asInternalName(), container_visibility.asString());
            }
            
            for (final var target : target_def.getRight())
            {
                if (target.descriptor().isField())
                {
                    throw new GradleException("invalid target '" + target.descriptor()
                        + "', a platform injection model cannot be a field");
                }
                
                final ISymbolDescriptor      symbol  = target.descriptor().getSymbol();
                final Predicate<MethodModel> sigtest = PressTask
                    .validateAndCreateTargetPredicate(target, cmodel, icinfo_opt.orElse(null));
                
                final List<MethodModel> m_models = cmodel.methods().stream()
                    .filter(mmodel -> mmodel.methodName().equalsString(symbol.name()) && sigtest.test(mmodel))
                    .toList();
                
                if (m_models.isEmpty())
                {
                    throw new GradleException("no target could be found for '%s' in class model: %s"
                        .formatted(target.descriptor(), cmodel.thisClass().asInternalName()));
                }
                
                if (m_models.size() > 1)
                {
                    throw new GradleException("ambiguous target found for '%s' in class model '%s': %s"
                        .formatted(target.descriptor(), cmodel.thisClass().asInternalName(), m_models));
                }
                
                final MethodModel mmodel = m_models.getFirst();
                
                final EffectiveVisibility effective_visibility;
                {
                    final EffectiveVisibility visibility = EffectiveVisibility.determine(mmodel.flags().flags());
                    effective_visibility = (visibility.ordinal() < container_visibility.ordinal()
                        ? visibility
                        : container_visibility);
                }
                
                if (effective_visibility == EffectiveVisibility.PRIVATE)
                {
                    throw new GradleException(
                        "found target '" + target.descriptor() + "' to be effectively private, "
                            + "targets must be either public, protected or package private");
                }
                
                if (!container_visibility.isRestricted() && effective_visibility.isRestricted())
                {
                    log.warn("target method '{}' has effective {} visibility, "
                                 + "this may or may not cause problems downstream",
                        target.descriptor(), effective_visibility.asString());
                }
                
                // must be either a constructor or a static method
                if (
                    !mmodel.methodName().equalsString(ConstantDescs.INIT_NAME)
                    && !mmodel.flags().has(AccessFlag.STATIC)
                )
                {
                    throw new GradleException(
                        "injection target must either be a constructor or a static method, '"
                            + target.descriptor() + "' is neither");
                }
                
                results.add(new TargetModel(target.descriptor(),target.type(), effective_visibility, mmodel));
            }
        }
        
        return results;
    }
    
    private static Set<Path> transformPoints(final Path baseDir, final FileCollection files,
                                             final Collection<PointPair> pointPairs,
                                             final Collection<TargetModel> targetModels, final ModelCache cache,
                                             final Directory out)
        throws IOException
    {
        if (pointPairs.isEmpty())
        {
            return Set.of();
        }
        else if (targetModels.isEmpty())
        {
            throw new GradleException("found injection points but no targets were defined");
        }
        
        final List<Pair<ClassDesc, Set<PointPair>>> points = PressTask
            .createPaths(pointPairs, PointPair::descriptor);
        
        final ClassFile transform_file = cache.newClassFileWithHierarchy(
            ClassFile.ConstantPoolSharingOption.NEW_POOL
        );
        
        final RelationResolver relations           = cache::getOrCreateModel;
        final Set<Path>        transformed_classes = new HashSet<>();
        
        for (final var point_def : points)
        {
            final String rel_path = DescriptorUtil.getPathName(point_def.getLeft());
            final Path   file     = baseDir.resolve(rel_path);
            
            if (!files.contains(file.toFile()))
            {
                throw new RuntimeException("source file '" + file + "' not found or not part of project");
            }
            
            final ClassModel          cmodel              = cache.tryGetOrCreateModel(point_def.getLeft());
            final Map<String, CodeOp> field_transformers  = new HashMap<>();
            final Map<String, CodeOp> method_transformers = new HashMap<>();
            
            for (final var point : point_def.getRight())
            {
                final ISymbolDescriptor symbol = point.descriptor().getSymbol();
                final List<TargetModel> targets;
                
                if (point.descriptor().isField())
                {
                    final String target_name = point.targetRef().methodName().orElse(ConstantDescs.INIT_NAME);
                    targets = PressTask.preFilterTargets(point.targetRef(), targetModels)
                        .filter(TargetModel::targetsField)
                        .filter(target -> target.descriptor().getSymbol().name().equals(target_name))
                        .toList();
                }
                else
                {
                    final String target_name = point.targetRef().methodName()
                        .orElse(point.descriptor().getSymbol().name());
                    targets = PressTask.preFilterTargets(point.targetRef(), targetModels)
                        .filter(TargetModel::targetsMethod)
                        .filter(target -> target.descriptor().getSymbol().name().equals(target_name))
                        .toList();
                }
                
                if (targets.isEmpty())
                {
                    throw new GradleException("no targets have been found for injection point: '"
                                              + point + "'");
                }
                
                if (targets.size() > 1)
                {
                    throw new GradleException("multiple targets found for injection point '%s': %s"
                        .formatted(point.descriptor(), targets.stream().map(TargetModel::descriptor).toList()));
                }
                
                final var target = targets.getFirst();
                
                if (!target.isReachableBy(point.descriptor()))
                {
                    throw new GradleException(
                        "injection target '%s' is not reachable by point '%s'"
                            .formatted(target.descriptor(), point.descriptor()));
                }
                
                if (
                    !symbol.adapterType().equals(ConstantDescs.CD_void)
                    && !relations.isAssignable(symbol.adapterType(), target.descriptor().getSymbol().adapterType())
                )
                {
                    throw new GradleException(
                        "injection point '%s' and target '%s' types are incompatible (point: %s; model: %s)".formatted(
                            point.descriptor(), target.descriptor(),
                            point.descriptor().getSymbol().adapterType().descriptorString(),
                            target.descriptor().getSymbol().adapterType().descriptorString()));
                }
                
                if (point.descriptor().isField())
                {
                    final FieldModel field = cmodel.fields().stream()
                        .filter(fmodel -> fmodel.fieldName().equalsString(symbol.name()))
                        .findFirst()
                        .orElseThrow(() ->
                            new GradleException("no field point could be found for '%s' in class model: %s"
                                .formatted(point.descriptor(), cmodel.thisClass().asInternalName())));
                    
                    if (!field.flags().has(AccessFlag.STATIC))
                    {
                        throw new GradleException("injection INIT point '" + point.descriptor + "' must be static");
                    }
                    
                    if (!field.flags().has(AccessFlag.FINAL))
                    {
                        log.warn(
                            "injection INIT point '{}' is not final, this is allowed but may cause surprises",
                            point.descriptor());
                    }
                    
                    field_transformers.put(
                        field.fieldName().stringValue(),
                        new FieldTransformer(point.descriptor(), target));
                }
                else
                {
                    final MethodModel method = cmodel.methods().stream()
                        .filter(mmodel -> mmodel.methodName().equalsString(symbol.name()))
                        .filter(mmodel -> symbol.test(mmodel.methodTypeSymbol()))
                        .findFirst()
                        .orElseThrow(() ->
                            new GradleException("no method point could be found for '%s' in class model: %s"
                                .formatted(point.descriptor(), cmodel.thisClass().asInternalName())));
                    
                    if (!method.flags().has(AccessFlag.STATIC))
                    {
                        throw new GradleException("injection EXEC point '" + point.descriptor + "' must be static");
                    }
                    
                    if (!method.flags().has(AccessFlag.NATIVE))
                    {
                        throw new GradleException("injection EXEC point '" + point.descriptor + "' must be native");
                    }
                    
                    {
                        final ClassDesc[] p_params = method        .methodTypeSymbol().parameterArray();
                        final ClassDesc[] t_params = target.model().methodTypeSymbol().parameterArray();
                        
                        if (p_params.length != t_params.length)
                        {
                            throw new GradleException(
                                "injection EXEC point '%s' and target '%s' do not share a compatible parameter layout"
                                    .formatted(point.descriptor(), target.descriptor()));
                        }
                        
                        for (int i = 0; i < p_params.length; ++i)
                        {
                            final ClassDesc p_par = p_params[i];
                            final ClassDesc t_par = t_params[i];
                            
                            if (!relations.isAssignable(t_par, p_par))
                            {
                                throw new GradleException(
                                    ("injection EXEC point '%s' and target '%s' do not share a compatible parameter "
                                        + "layout, parameter at index %s of type '%s' is not assignable to '%s'")
                                        .formatted(point.descriptor(), target.descriptor(), i, p_par, t_par));
                            }
                        }
                    }
                    
                    method_transformers.put(
                        (method.methodName().stringValue() + method.methodTypeSymbol().descriptorString()),
                        new MethodTransformer(point.descriptor(), target, relations));
                }
            }
            
            final ClassModel     omodel      = transform_file.parse(file);
            final ClassTransform transform   = new PlatformTransform(omodel, field_transformers, method_transformers);
            final byte[]         result      = transform_file.transformClass(omodel, transform);
            final Path           target_path = out.file(rel_path).getAsFile().toPath();
            
            Files.createDirectories(target_path.getParent());
            Files.write(target_path, result);
            
            transformed_classes.add(file);
        }
        
        return transformed_classes;
    }
    
    private static Stream<TargetModel> preFilterTargets(final TargetReference targetRef,
                                                        final Collection<TargetModel> targetModels)
    {
        return targetModels.stream()
            // classes must match
            .filter(target -> targetRef.classDescriptors().contains(target.descriptor().getOwner()));
    }
    
    private static ModelCache createCache(final Path baseDir, final FileCollection classpath)
    {
        final List<URL> url_list = new ArrayList<>();
        
        try
        {
            url_list.add(baseDir.toUri().toURL());
            
            for (final var file : classpath)
            {
                url_list.add(file.toURI().toURL());
            }
        }
        catch (final IOException ex)
        {
            throw new GradleException("could create classpath resolver", ex);
        }
        
        return new ModelCache(url_list.toArray(URL[]::new));
    }
    
    private static Set<InjectionTarget> readMetaTargets(final Path file)
    {
        try (final Reader reader = Files.newBufferedReader(file))
        {
            final List<String> lines = reader.readAllLines();
            
            return IntStream.range(0, lines.size())
                .mapToObj(i -> Pair.of(i, lines.get(i)))
                .flatMap(p ->
                {
                    final String line = p.getRight();
                    
                    if (line.isBlank())
                    {
                        return Stream.empty();
                    }
                    
                    final int delimiter = line.indexOf(' ');
                    
                    if (delimiter < 0)
                    {
                        throw new GradleException("targets.vinj contains invalid target descriptor on line %s: %s"
                            .formatted(p.getLeft(), line));
                    }
                    
                    final String type = line.substring(0, delimiter).trim();
                    final String desc = line.substring(delimiter)   .trim();
                    
                    if (type.equals("INIT")) return Stream.of(InjectionTarget.init(desc));
                    if (type.equals("EXEC")) return Stream.of(InjectionTarget.exec(desc));
                    
                    throw new GradleException("targets.vinj target descriptor has invalid type '%s' on line %s"
                        .formatted(type, p.getLeft()));
                })
                .collect(Collectors.toSet());
        }
        catch (final IOException ex)
        {
            throw new GradleException("could not read Vinyl targets file", ex);
        }
    }
    
    private static Map<CodeDescriptor, TargetReference> readMetaPoints(final Path file)
    {
        try (final Reader reader = Files.newBufferedReader(file))
        {
            final List<String> lines = reader.readAllLines();
            return IntStream.range(0, lines.size())
                .mapToObj(i -> Pair.of(i, lines.get(i)))
                .flatMap(p ->
                {
                    final String line = p.getRight();
                    
                    if (line.isBlank())
                    {
                        return Stream.empty();
                    }
                    
                    final boolean is_field;
                    
                    if      (line.startsWith("F")) is_field = true;
                    else if (line.startsWith("M")) is_field = false;
                    else throw new GradleException(
                        "points.vinj contains invalid point entry on line %s, unknown type '%s'"
                            .formatted(p.getLeft(), line.charAt(0)));
                    
                    final String[] parts = line.substring(1).split(":");
                    
                    if (parts.length != 2)
                    {
                        throw new GradleException("points.vinj contains invalid point entry on line %s: %s"
                            .formatted(p.getLeft(), line));
                    }
                    
                    final CodeDescriptor descriptor = (is_field
                        ? CodeDescriptor.parseField(parts[0])
                        : CodeDescriptor.parseMethod(parts[0]));
                    return Stream.of(Pair.of(descriptor, TargetReference.parse(parts[1])));
                })
                .collect(Collectors.toMap(Pair::getKey, Pair::getValue));
        }
        catch (final IOException ex)
        {
            throw new GradleException("could not read Vinyl points file", ex);
        }
    }
    
    //******************************************************************************************************************
    @Input
    @org.gradle.api.tasks.Optional
    public abstract MapProperty<CodeDescriptor, TargetReference> getToConfigure();
    
    @Input
    @org.gradle.api.tasks.Optional
    public abstract ListProperty<InjectionTarget> getTargets();
    
    @InputFiles
    @CompileClasspath
    public abstract ConfigurableFileCollection getCompileClasspath();
    
    @InputFiles
    @PathSensitive(PathSensitivity.RELATIVE)
    @SkipWhenEmpty
    public abstract ConfigurableFileCollection getClasspath();
    
    @InputDirectory
    @PathSensitive(PathSensitivity.RELATIVE)
    public abstract DirectoryProperty getBuildDir();
    
    @OutputDirectory
    public abstract DirectoryProperty getOutputDirectory();
    
    //==================================================================================================================
    @TaskAction
    public void press() throws IOException
    {
        final FileCollection files = this.getClasspath();
        final Path           base  = this.getBuildDir().get().getAsFile().toPath();
        final Directory      out   = this.getOutputDirectory().get();
        FileUtils.deleteDirectory(out.getAsFile());
        
        @Cleanup
        final ModelCache cache = PressTask.createCache(base, this.getCompileClasspath());
        
        final Set<TargetModel> target_models;
        {
            final Path                 meta_file = base.resolve("META-INF/vinyl/targets.vinj");
            final Set<InjectionTarget> targets   = new HashSet<>(files.contains(meta_file.toFile())
                ? PressTask.readMetaTargets(meta_file)
                : Set.of());
            targets.addAll(this.getTargets().getOrElse(List.of()));
            target_models = PressTask.parseTargets(base, files, targets, cache);
        }
        
        final Set<Path> transformed;
        {
            final Path                                 meta_file = base.resolve("META-INF/vinyl/points.vinj");
            final Map<CodeDescriptor, TargetReference> points    = new HashMap<>(files.contains(meta_file.toFile())
                ? PressTask.readMetaPoints(meta_file)
                : Map.of());
            points.putAll(this.getToConfigure().getOrElse(Map.of()));
            
            final Collection<PointPair> pairs = points.entrySet().stream()
                .map(e -> new PointPair(e.getKey(), e.getValue()))
                .toList();
            transformed = PressTask.transformPoints(base, files, pairs, target_models, cache, out);
        }
        
        final Set<Path> to_copy = new HashSet<>();
        
        for (final var file : files)
        {
            final Path path = file.toPath();
            
            if (transformed.contains(path))
            {
                continue;
            }
            
            if (path.endsWith(".class"))
            {
                final String     rel_path = base.relativize(path).toString();
                final ClassDesc  desc     = DescriptorUtil.createDescriptorFromPath(rel_path);
                final ClassModel model    = cache.tryGetOrCreateModel(desc);
                
                if (PlatformTransform.referencesPnative(model))
                {
                    throw new VinylInjectionException("rogue pnative call in class with no field injection points",
                        VinylInjectionException.info(desc));
                }
            }
            
            to_copy.add(path);
        }
        
        to_copy.forEach(path ->
        {
            final Path rel_path = base.relativize(path);
            final Path dest     = out.getAsFile().toPath();
            
            try
            {
                final Path target_path = dest.resolve(rel_path);
                Files.createDirectories(target_path.getParent());
                Files.copy(path, target_path, StandardCopyOption.REPLACE_EXISTING);
            }
            catch (final IOException ex)
            {
                throw new GradleException("classes could not be copied", ex);
            }
        });
    }
}
