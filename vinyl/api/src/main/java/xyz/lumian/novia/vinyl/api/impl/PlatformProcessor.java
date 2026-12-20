package xyz.lumian.novia.vinyl.api.impl;

import com.google.auto.service.AutoService;
import com.sun.source.tree.ExpressionTree;
import com.sun.source.tree.MethodInvocationTree;
import com.sun.source.tree.VariableTree;
import com.sun.source.util.TreePath;
import com.sun.source.util.Trees;
import org.jspecify.annotations.Nullable;
import xyz.lumian.novia.vinyl.api.PlatformPoint;
import xyz.lumian.novia.vinyl.api.PlatformTarget;
import xyz.lumian.novia.vinyl.api.PointType;

import javax.annotation.processing.*;
import javax.lang.model.SourceVersion;
import javax.lang.model.element.*;
import javax.lang.model.type.*;
import javax.lang.model.util.*;
import javax.tools.FileObject;
import javax.tools.StandardLocation;
import java.io.IOException;
import java.io.Writer;
import java.lang.constant.ClassDesc;
import java.lang.constant.ConstantDescs;
import java.lang.constant.MethodTypeDesc;
import java.util.*;
import java.util.stream.Stream;



//**********************************************************************************************************************
@SupportedAnnotationTypes({
    "xyz.lumian.novia.vinyl.api.PlatformTarget",
    "xyz.lumian.novia.vinyl.api.PlatformPoint"
})
@SupportedSourceVersion(SourceVersion.RELEASE_25)
@AutoService(Processor.class)
public class PlatformProcessor
    extends AbstractProcessor
{
    //******************************************************************************************************************
    private interface Injector
    {
        //**************************************************************************************************************
        Element element();
        
        //==============================================================================================================
        String toFileDescriptor(final ProcessingEnvironment env);
    }
    
    private record Target(
        ExecutableElement element,
        DeclaredType      owner,
        TypeMirror        adapterType,
        String            name,
        Set<PointType>    types,
        Visibility        visibility
    ) implements Injector
    {
        //**************************************************************************************************************
        @Override
        public String toString()
        {
            final String parameters = String.join(",", this.element().getParameters().stream()
                .map(par -> par.asType().toString())
                .toList());
            return (this.owner.toString() + ' ' + this.name + " (" + parameters + ')');
        }
        
        //==============================================================================================================
        @Override
        public String toFileDescriptor(final ProcessingEnvironment env)
        {
            return (
                PlatformProcessor.getTypeDescriptor(env, (TypeElement) this.element.getEnclosingElement()) + ' '
                + this.name + ' '
                + PlatformProcessor.getMethodDescriptor(env, this.element, this.element.getParameters())
            );
        }
    }
    
    private record Point(
        Element          element,
        DeclaredType     owner,
        TypeMirror       adapterType,
        String           name,
        PointType        type,
        String           target
    ) implements Injector
    {
        //**************************************************************************************************************
        @Override
        public String toFileDescriptor(final ProcessingEnvironment env)
        {
            final String start = (
                PlatformProcessor.getTypeDescriptor(env, (TypeElement) this.element.getEnclosingElement()) + ' '
                + this.name + ' '
            );
            return switch (this.type)
            {
                case INIT -> (start + PlatformProcessor.mirrorToDesc(this.adapterType, env).descriptorString());
                case EXEC -> {
                    final ExecutableElement ee = (ExecutableElement) this.element;
                    yield (start + PlatformProcessor.getMethodDescriptor(env, ee, ee.getParameters()));
                }
            };
        }
    }
    
    private class Substitutor
        extends TypeKindVisitor14<TypeMirror, Set<TypeVariable>>
    {
        //**************************************************************************************************************
        private final Types types = PlatformProcessor.this.processingEnv.getTypeUtils();
        
        //**************************************************************************************************************
        @Override
        public TypeMirror visitTypeVariable(final TypeVariable t, final Set<TypeVariable> visited)
        {
            if (!visited.add(t))
            {
                return this.types.erasure(t);
            }
            
            final TypeMirror resolved = t.getUpperBound().accept(this, visited);
            visited.remove(t);
            
            return resolved;
        }
        
        @Override
        public TypeMirror visitArray(final ArrayType t, final Set<TypeVariable> visited)
        {
            final TypeMirror component = t.getComponentType();
            final TypeMirror new_comp  = component.accept(this, visited);
            return (!new_comp.equals(component) ? types.getArrayType(new_comp) : t);
        }
        
        @Override protected TypeMirror defaultAction(final TypeMirror t, final Set<TypeVariable> visited) { return t; }
        
        @Override
        public TypeMirror visitWildcard(final WildcardType t, final Set<TypeVariable> visited)
        {
            final TypeMirror ext = (t.getExtendsBound() != null ? t.getExtendsBound().accept(this, visited) : null);
            final TypeMirror sup = (t.getSuperBound()   != null ? t.getSuperBound()  .accept(this, visited) : null);
            
            if (!Objects.equals(ext, t.getExtendsBound()) || !Objects.equals(sup, t.getSuperBound()))
            {
                return types.getWildcardType(ext, sup);
            }
            
            return t;
        }
        
        @Override
        public TypeMirror visitDeclared(final DeclaredType t, final Set<TypeVariable> visited)
        {
            final List<? extends TypeMirror> args      = t.getTypeArguments();
            final TypeMirror                 enclosing = t.getEnclosingType();
            
            if (args.isEmpty() && enclosing.getKind() != TypeKind.DECLARED)
            {
                return t;
            }
            
            final TypeMirror[] comp_args = new TypeMirror[args.size()];
            boolean was_substituted = false;
            
            for (int i = 0; i < args.size(); ++i)
            {
                final TypeMirror original    = args.get(i);
                final TypeMirror substituted = original.accept(this, visited);
                comp_args[i] = substituted;
                
                if (!substituted.equals(original))
                {
                    was_substituted = true;
                }
            }
            
            final TypeElement element = (TypeElement) t.asElement();
            
            if (t.getEnclosingType().getKind() == TypeKind.DECLARED)
            {
                final DeclaredType declared = (DeclaredType) enclosing.accept(this, visited);
                
                if (!declared.equals(enclosing))
                {
                    was_substituted = true;
                }
                
                return (was_substituted ? this.types.getDeclaredType(declared, element, comp_args) : t);
            }
            
            return (was_substituted ? this.types.getDeclaredType(element, comp_args) : t);
        }
    }
    
    //******************************************************************************************************************
    private static boolean isUnboundConstructor(final Element constructor)
    {
        final Element enclosing = constructor.getEnclosingElement();
        
        if (!enclosing.getKind().isClass())
        {
            return false;
        }
        
        final TypeElement te = (TypeElement) enclosing;
        final NestingKind nk = te.getNestingKind();
        return (!nk.isNested() || (nk == NestingKind.MEMBER && te.getModifiers().contains(Modifier.STATIC)));
    }
    
    private static boolean isVisibleClassBoundMethod(final Element method)
    {
        final Element enclosing = method.getEnclosingElement();
        return enclosing.getKind().isDeclaredType();
    }
    
    private static boolean isSuppressed(final @Nullable SuppressWarnings annotation, final String name)
    {
        return (annotation != null && Arrays.stream(annotation.value()).anyMatch(n -> n.equalsIgnoreCase(name)));
    }
    
    private static ClassDesc mirrorToDesc(final TypeMirror mirror, final ProcessingEnvironment env)
    {
        final Types    types    = env.getTypeUtils();
        final Elements elements = env.getElementUtils();
        
        return switch (mirror.getKind())
        {
            case BOOLEAN  -> ConstantDescs.CD_boolean;
            case BYTE     -> ConstantDescs.CD_byte;
            case SHORT    -> ConstantDescs.CD_short;
            case INT      -> ConstantDescs.CD_int;
            case LONG     -> ConstantDescs.CD_long;
            case CHAR     -> ConstantDescs.CD_char;
            case FLOAT    -> ConstantDescs.CD_float;
            case DOUBLE   -> ConstantDescs.CD_double;
            case VOID     -> ConstantDescs.CD_void;
            case ARRAY    -> PlatformProcessor
                .mirrorToDesc(((ArrayType) types.erasure(mirror)).getComponentType(), env)
                .arrayType();
            case DECLARED -> ClassDesc
                .of(elements.getBinaryName((TypeElement)((DeclaredType) mirror).asElement()).toString());
            default -> throw new UnsupportedOperationException();
        };
    }
    
    private static String getTypeDescriptor(final ProcessingEnvironment env, final TypeElement element)
    {
        final Elements elements = env.getElementUtils();
        return ('L' + elements.getBinaryName(element).toString().replace('.', '/') + ';');
    }
    
    private static String getMethodDescriptor(final ProcessingEnvironment env, final ExecutableElement executable,
                                              final List<? extends VariableElement> parameters)
    {
        return MethodTypeDesc
            .of(
                PlatformProcessor.mirrorToDesc(executable.getReturnType(), env),
                parameters.stream()
                    .map(tm -> PlatformProcessor.mirrorToDesc(tm.asType(), env))
                    .toArray(ClassDesc[]::new))
            .descriptorString();
    }
    
    //******************************************************************************************************************
    private boolean hasErrors = false;
    
    @SuppressWarnings("DataFlowIssue")
    private ExecutableElement pnative = null;
    
    @SuppressWarnings("DataFlowIssue")
    private Trees trees = null;
    
    //******************************************************************************************************************
    private List<ClassDesc> convertClasspaths(final String[] paths, final Element element)
    {
        return Arrays.stream(paths)
            .flatMap(str ->
            {
                try
                {
                    return Stream.of(ClassDesc.of(str));
                }
                catch (final IllegalArgumentException ex)
                {
                    this.printError('\'' + str + "' is not a valid classpath", element);
                    return Stream.empty();
                }
            })
            .toList();
    }
    
    private boolean isPnativeInitialised(final VariableElement element)
    {
        final VariableTree variable = (VariableTree) this.trees.getTree(element);
        
        if (variable == null)
        {
            return false;
        }
        
        final ExpressionTree expression = variable.getInitializer();
        
        if (!(expression instanceof MethodInvocationTree))
        {
            return false;
        }
        
        final TreePath field_path   = this.trees.getPath(element);
        final TreePath pnative_path = this.trees.getPath(field_path.getCompilationUnit(), expression);
        final Element  invoked      = this.trees.getElement(pnative_path);
        return invoked.equals(this.pnative);
    }
    
    private boolean isSameClass(final String classPath, final TypeMirror toCheck)
    {
        final TypeElement element = this.processingEnv.getElementUtils().getTypeElement(classPath);
        
        if (element == null)
        {
            return false;
        }
        
        final Types types = this.processingEnv.getTypeUtils();
        return (types.isSameType(types.erasure(element.asType()), types.erasure(toCheck)));
    }
    
    //==================================================================================================================
    @Override
    public synchronized void init(final ProcessingEnvironment processingEnv)
    {
        super.init(processingEnv);
        this.trees = Trees.instance(processingEnv);
        
        final TypeElement vinyl = processingEnv.getElementUtils().getTypeElement("xyz.lumian.novia.vinyl.api.Vinyl");
        
        if (vinyl == null)
        {
            throw new IllegalStateException("Novia Vinyl not on the classpath or wrong version");
        }
        
        for (final var method : ElementFilter.methodsIn(vinyl.getEnclosedElements()))
        {
            if (method.getSimpleName().contentEquals("pnative") && method.getParameters().isEmpty())
            {
                this.pnative = method;
                return;
            }
        }
        
        throw new IllegalStateException("Novia Vinyl not on the classpath or wrong version");
    }
    
    @Override
    public boolean process(final Set<? extends TypeElement> annotations, final RoundEnvironment roundEnv)
    {
        final Messager     out      = this.processingEnv.getMessager();
        final Types        types    = this.processingEnv.getTypeUtils();
        final Elements     elements = this.processingEnv.getElementUtils();
        final List<Target> targets  = this.getTargets(roundEnv.getElementsAnnotatedWith(PlatformTarget.class));
        final List<Point>  points   = new ArrayList<>();
        
        for (final var point : roundEnv.getElementsAnnotatedWith(PlatformPoint.class))
        {
            final PlatformPoint ann = point.getAnnotation(PlatformPoint.class);
            
            if (ann == null)
            {
                continue;
            }
            
            if (!point.getModifiers().contains(Modifier.STATIC))
            {
                this.printError("injection points must be static", point);
                continue;
            }
            
            final List<String> classes  = List.of(ann.value());
            final List<Target> filtered = targets.stream()
                .filter(target -> classes.stream().anyMatch(str -> this.isSameClass(str, target.owner)))
                .toList();
            
            final String     name;
            final TypeMirror point_adapter;
            final Target     target;
            final PointType  type;
            
            if (point.getKind() == ElementKind.FIELD)
            {
                name = (ann.method().isEmpty() ? ConstantDescs.INIT_NAME : ann.method());
                
                final List<Target> target_list = filtered.stream()
                    .filter(target1 -> target1.name.equals(name))
                    .filter(target1 -> target1.types().contains(PointType.INIT))
                    .filter(target1 -> target1.element().getParameters().isEmpty())
                    .toList();
                
                if (target_list.isEmpty())
                {
                    final String targets_string = Arrays.stream(ann.value())
                        .map(str -> (str + ' ' + name))
                        .toList()
                        .toString();
                    this.printError("injection INIT point has not found any targets for: " + targets_string, point);
                    continue;
                }
                
                if (target_list.size() > 1)
                {
                    final String array = target_list.stream().map(Target::toString).toList().toString();
                    this.printError(("injection INIT point found multiple matching targets: " + array), point);
                    continue;
                }
                
                final VariableElement var = (VariableElement) point;
                
                if (!this.isPnativeInitialised(var))
                {
                    this.printError("injection INIT point must be initialised with Vinyl#pnative()", point);
                    continue;
                }
                
                point_adapter = var.asType();
                target        = target_list.getFirst();
                type          = PointType.INIT;
            }
            else if (point.getKind() == ElementKind.METHOD)
            {
                final ExecutableElement exec = (ExecutableElement) point;
                name = (ann.method().isEmpty() ? exec.getSimpleName().toString() : ann.method());
                
                final List<String> candidate_failures = new ArrayList<>();
                final List<Target> target_list        = new ArrayList<>();
                
                for (final var target1 : filtered)
                {
                    if (!target1.name.equals(name))
                    {
                        candidate_failures.add("because \"" + target1 + "\": doesn't match name '" + name + "'");
                        continue;
                    }
                    
                    if (!target1.types().contains(PointType.EXEC))
                    {
                        candidate_failures.add("because \"" + target1 + "\": not an EXEC point");
                        continue;
                    }
                    
                    String failed_parameter = "";
                    {
                        final List<? extends VariableElement> p_pars = exec.getParameters();
                        final List<? extends VariableElement> t_pars = target1.element().getParameters();
                        
                        if (p_pars.size() != t_pars.size())
                        {
                            candidate_failures.add("because \"" + target1 + "\": type parameter list differs");
                            continue;
                        }
                        
                        final var visitor = new Substitutor();
                        
                        for (int i = 0; i < t_pars.size(); ++i)
                        {
                            final TypeMirror assignFrom = p_pars.get(i).asType().accept(visitor, new HashSet<>());
                            final TypeMirror assignTo   = t_pars.get(i).asType().accept(visitor, new HashSet<>());
                            
                            if (!types.isAssignable(assignFrom, assignTo))
                            {
                                failed_parameter =
                                "parameter '%s' at index %s of type '%s' not assignable to parameter '%s' of type '%s'"
                                    .formatted(p_pars.get(i).getSimpleName(), i, assignFrom,
                                               t_pars.get(i).getSimpleName(), assignTo);
                                break;
                            }
                        }
                    }
                    
                    if (failed_parameter.isEmpty())
                    {
                        target_list.add(target1);
                    }
                    else
                    {
                        candidate_failures.add("because \"" + target1 + "\": " + failed_parameter);
                    }
                }
                
                if (target_list.isEmpty())
                {
                    final StringBuilder candidates = new StringBuilder();
                    candidate_failures.forEach(str -> candidates.append(System.lineSeparator())
                                                                .append("- ").append(str));
                    
                    this.printError(
                        ("injection EXEC point has not found any suitable candidates:" + candidates),
                        point);
                    continue;
                }
                
                if (target_list.size() > 1)
                {
                    final String array = target_list.stream()
                        .map(Target::toString)
                        .toList()
                        .toString();
                    this.printError(("injection EXEC point found multiple matching candidates: " + array), point);
                    continue;
                }
                
                if (!point.getModifiers().contains(Modifier.NATIVE))
                {
                    this.printError("injection EXEC points must be declared native", point);
                    continue;
                }
                
                point_adapter = exec.getReturnType();
                target        = target_list.getFirst();
                type          = PointType.EXEC;
            }
            else
            {
                this.printError("injection points must either be static fields or static methods", point);
                continue;
            }
            
            if (target.visibility() != Visibility.PUBLIC)
            {
                final PackageElement point_package  = elements.getPackageOf(point.getEnclosingElement());
                final Element        target_element = types.asElement(target.owner);
                
                if (target_element == null || !point_package.equals(elements.getPackageOf(target_element)))
                {
                    this.printError(
                        ("injection target '" + target + "' is not reachable from injection point (has "
                            + target.visibility().name() + " visibility)"),
                        point);
                    continue;
                }
            }
            
            if (point_adapter.getKind() != TypeKind.VOID)
            {
                if (target.adapterType().getKind() == TypeKind.VOID)
                {
                    this.printError(
                        ("return type '%s' of injection target \"%s\" ".formatted(target.adapterType(), target)
                            + "is not assignable to return type of injection point '" + point_adapter + "'"),
                        point);
                    continue;
                }
                
                final var visitor = new Substitutor();
                final TypeMirror t_ret = target.adapterType().accept(visitor, new HashSet<>());
                final TypeMirror p_ret = point_adapter.accept(visitor, new HashSet<>());
                
                if (!types.isAssignable(t_ret, p_ret))
                {
                    this.printError(
                        "return value of injection target '%s' is not assignable to return type of injection point '%s"
                            .formatted(t_ret, p_ret),
                        point);
                    continue;
                }
            }
            
            points.add(new Point(
                point,
                (DeclaredType) types.erasure(point.getEnclosingElement().asType()),
                point_adapter,
                point.getSimpleName().toString(),
                type,
                target.toFileDescriptor(this.processingEnv)));
        }
        
        if (this.hasErrors)
        {
            return true;
        }
        
        try
        {
            if (!targets.isEmpty())
            {
                final FileObject targets_file = this.processingEnv.getFiler().createResource(
                    StandardLocation.CLASS_OUTPUT, "",
                    "META-INF/vinyl/targets.vinj",
                    targets.stream().map(Target::element).toArray(Element[]::new));
                
                try (final Writer writer = targets_file.openWriter())
                {
                    final StringBuilder target_str = new StringBuilder();
                    targets.forEach(target ->
                    {
                        final String descriptor = target.toFileDescriptor(this.processingEnv);
                        target.types().forEach(type -> target_str
                            .append(type.name()).append(' ')
                            .append(descriptor).append(System.lineSeparator()));
                    });
                    
                    writer.write(target_str.toString());
                }
            }
            
            if (!points.isEmpty())
            {
                final FileObject points_file = this.processingEnv.getFiler().createResource(
                    StandardLocation.CLASS_OUTPUT, "",
                    "META-INF/vinyl/points.vinj",
                    points.stream().map(Point::element).toArray(Element[]::new));
                
                try (final Writer writer = points_file.openWriter())
                {
                    final StringBuilder target_str = new StringBuilder();
                    points.forEach(point ->
                    {
                        final String descriptor = point.toFileDescriptor(this.processingEnv);
                        target_str
                            .append(point.type() == PointType.INIT ? 'F' : 'M')
                            .append(descriptor)
                            .append(':')
                            .append(point.target()).append(System.lineSeparator());
                    });
                    
                    writer.write(target_str.toString());
                }
            }
        }
        catch (final IOException e)
        {
            out.printError(e.getMessage());
        }
        
        return true;
    }
    
    //------------------------------------------------------------------------------------------------------------------
    private void printError(final CharSequence message, final Element element)
    {
        this.processingEnv.getMessager().printError(message, element);
        this.hasErrors = true;
    }
    
    private List<Target> getTargets(final Set<? extends Element> elements)
    {
        final List<Target> targets = new ArrayList<>();
        final Types        types   = this.processingEnv.getTypeUtils();
        
        for (final var target : elements)
        {
            final PlatformTarget target_ann = target.getAnnotation(PlatformTarget.class);
            
            if (target_ann == null)
            {
                continue;
            }
            
            final Visibility visibility = Visibility.getEffectiveVisibility(target);
            
            if (visibility == Visibility.PRIVATE)
            {
                this.printError("injection targets must not be private outside their enclosing hierarchy", target);
                continue;
            }
            
            final SuppressWarnings supp_ann = target.getAnnotation(SuppressWarnings.class);
            
            if (visibility != Visibility.PUBLIC && !PlatformProcessor.isSuppressed(supp_ann, "vinyl_non_public_target"))
            {
                this.processingEnv.getMessager().printWarning(
                    "injection target visibility is non-public, it may be unreachable", target);
            }
            
            final EnumSet<PointType> point_types = EnumSet.noneOf(PointType.class);
            point_types.addAll(List.of(target_ann.value()));
            
            final TypeMirror        adapter_type;
            final ExecutableElement exec;
            
            if (target.getKind() == ElementKind.CONSTRUCTOR)
            {
                if (point_types.contains(PointType.EXEC))
                {
                    this.printError("constructor injection targets must not be EXEC targets", target);
                    continue;
                }
                
                point_types.add(PointType.INIT);
                
                if (!PlatformProcessor.isUnboundConstructor(target))
                {
                    this.printError("constructor injection targets must be members of static classes", target);
                    continue;
                }
                
                exec         = (ExecutableElement) target;
                adapter_type = target.getEnclosingElement().asType();
            }
            else if (target.getKind() == ElementKind.METHOD)
            {
                if (point_types.isEmpty())
                {
                    point_types.addAll(EnumSet.allOf(PointType.class));
                }
                
                final Set<Modifier> mods = target.getModifiers();
                
                if (!mods.contains(Modifier.STATIC))
                {
                    this.printError("injection target methods must be static", target);
                    continue;
                }
                
                if (mods.contains(Modifier.NATIVE))
                {
                    this.printError("injection target methods cannot be declared native", target);
                    continue;
                }
                
                if (!PlatformProcessor.isVisibleClassBoundMethod(target))
                {
                    this.printError("injection target methods must be declared inside a type", target);
                    continue;
                }
                
                adapter_type = ((ExecutableElement) target).getReturnType();
                exec         = (ExecutableElement) target;
                
                if (point_types.contains(PointType.INIT) && exec.getReturnType().getKind() == TypeKind.VOID)
                {
                    this.printError("non-constructor injection INIT targets must not return void", target);
                    continue;
                }
            }
            else
            {
                this.printError("injection targets must either be constructors or static methods", target);
                continue;
            }
            
            if (point_types.contains(PointType.INIT) && !exec.getParameters().isEmpty())
            {
                this.printError("injection INIT targets must not have any parameters", target);
                continue;
            }
            
            targets.add(new Target(
                exec,
                (DeclaredType) types.erasure(exec.getEnclosingElement().asType()),
                adapter_type,
                exec.getSimpleName().toString(),
                point_types,
                visibility));
        }
        
        return targets;
    }
}
