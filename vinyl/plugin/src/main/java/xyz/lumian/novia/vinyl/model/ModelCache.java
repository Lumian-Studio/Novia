package xyz.lumian.novia.vinyl.model;

import org.gradle.api.GradleException;
import org.gradle.api.file.FileCollection;
import org.jspecify.annotations.Nullable;
import xyz.lumian.novia.vinyl.util.DescriptorUtil;

import java.io.IOException;
import java.io.InputStream;
import java.lang.classfile.ClassFile;
import java.lang.classfile.ClassHierarchyResolver;
import java.lang.classfile.ClassModel;
import java.lang.constant.ClassDesc;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;



//**********************************************************************************************************************
public final class ModelCache
    implements AutoCloseable
{
    //******************************************************************************************************************
    private final Map<ClassDesc, ClassModel> cache = new ConcurrentHashMap<>();
    private final URLClassLoader             classpathLoader;
    private final ClassFile                  classReader;
    private final ClassHierarchyResolver     hierarchyResolver;
    
    //******************************************************************************************************************
    public ModelCache(final Path baseDir, final FileCollection classpath)
    {
        final URL[] urls;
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
            
            urls = url_list.toArray(URL[]::new);
        }
        
        this.classpathLoader   = new URLClassLoader(urls, URLClassLoader.getPlatformClassLoader());
        this.hierarchyResolver = ClassHierarchyResolver.ofResourceParsing(this.classpathLoader).cached();
        this.classReader       = ClassFile.of(ClassFile.ClassHierarchyResolverOption.of(this.hierarchyResolver));
    }
    
    //==================================================================================================================
    public ClassFile newClassFileWithHierarchy(final ClassFile.Option ...options)
    {
        return ClassFile.of(Stream
            .concat(
                Stream.of(ClassFile.ClassHierarchyResolverOption.of(this.hierarchyResolver)),
                Arrays.stream(options))
            .toArray(ClassFile.Option[]::new));
    }
    
    //==================================================================================================================
    public @Nullable ClassModel getOrCreateModel(final ClassDesc descriptor)
    {
        return this.cache.computeIfAbsent(descriptor, (desc ->
        {
            final String path_name = DescriptorUtil.getPathName(desc);
            
            try (final InputStream in = this.classpathLoader.getResourceAsStream(path_name))
            {
                if (in == null)
                {
                    return null;
                }
                
                return this.classReader.parse(in.readAllBytes());
            }
            catch (final IOException ex)
            {
                return null;
            }
        }));
    }
    
    public ClassModel tryGetOrCreateModel(final ClassDesc descriptor)
    {
        final ClassModel model = this.getOrCreateModel(descriptor);
        
        if (model == null)
        {
            throw new GradleException("could not parse class model: " + descriptor.descriptorString());
        }
        
        return model;
    }
    
    //==================================================================================================================
    @Override public void close() throws IOException { this.classpathLoader.close(); }
}
