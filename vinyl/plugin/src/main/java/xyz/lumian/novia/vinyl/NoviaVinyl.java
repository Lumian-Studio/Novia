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

import org.gradle.api.GradleException;
import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.gradle.api.file.Directory;
import org.gradle.api.plugins.JavaPluginExtension;
import org.gradle.api.provider.Provider;
import org.gradle.api.tasks.SourceSet;
import org.gradle.api.tasks.SourceSetContainer;
import org.gradle.api.tasks.TaskProvider;
import org.gradle.api.tasks.compile.JavaCompile;

import java.util.Optional;



//**********************************************************************************************************************
public class NoviaVinyl
    implements Plugin<Project>
{
    //******************************************************************************************************************
    private static void createTaskForSourceSet(final Project project, final SourceSet sourceSet,
                                               final VinylExtension ext)
    {
        final String task_name    = sourceSet.getTaskName("press", "classes");
        final String compile_name = sourceSet.getCompileJavaTaskName();
        final String classes_name = sourceSet.getClassesTaskName();
        
        final TaskProvider<PressTask>   press_task   = project.getTasks().register(task_name, PressTask.class);
        final TaskProvider<JavaCompile> compile_task = project.getTasks().named(compile_name, JavaCompile.class);
        
        final Provider<Directory> compile_output = project.getLayout().getBuildDirectory()
            .map(dir -> dir.dir("vinyl/staging/java/" + sourceSet.getName()));
        compile_task.configure(task -> task.getDestinationDirectory().set(compile_output));
        
        final Provider<Directory> build_dir    = project.getLayout().getBuildDirectory()
            .map(dir -> dir.dir("classes/java/" + sourceSet.getName()));
        final Provider<Directory> classes_root = compile_task.flatMap(JavaCompile::getDestinationDirectory);
        press_task.configure(task ->
        {
            task.dependsOn(compile_task);
            
            task.setGroup("vinyl");
            task.setDescription(
                "Configures the given classes that should be transformed with the specified injection targets");
            
            task.getTargets()         .set(ext.getInjectionTargets());
            task.getToConfigure()     .set(ext.getInjectionPoints());
            task.getBuildDir()        .set(classes_root);
            task.getOutputDirectory() .set(build_dir);
            task.getCompileClasspath().setFrom(compile_task.map(JavaCompile::getClasspath));
            task.getClasspath()       .setFrom(classes_root.map(Directory::getAsFileTree));
        });
        
        project.getTasks().named(classes_name, (task -> task.dependsOn(press_task)));
        NoviaVinyl.builtBy(project, sourceSet.getApiElementsConfigurationName(),     build_dir, press_task);
        NoviaVinyl.builtBy(project, sourceSet.getRuntimeElementsConfigurationName(), build_dir, press_task);
    }
    
    private static void builtBy(final Project project, final String name, final Provider<Directory> classes,
                                final TaskProvider<?> provider)
    {
        project.getConfigurations().named(name, (cfg -> Optional
            .ofNullable(cfg.getOutgoing().getVariants().findByName("classes"))
            .ifPresent(var -> var.artifact(classes, (a -> a.builtBy(provider))))));
    }
    
    //******************************************************************************************************************
    @Override
    public void apply(final Project project)
    {
        final VinylExtension ext = project.getExtensions().create("vinyl", VinylExtension.class);
        project.getPlugins().withId("java", (_ ->
        {
            final JavaPluginExtension java_ext = project.getExtensions().getByType(JavaPluginExtension.class);
            final SourceSetContainer  sets     = java_ext.getSourceSets();
            ext.getSourceSetTargets().configureEach(cfg ->
            {
                final SourceSet set = sets.findByName(cfg.getName());
                
                if (set == null)
                {
                    throw new GradleException("source set '" + cfg.getName() + "' not found");
                }
                
                NoviaVinyl.createTaskForSourceSet(project, set, ext);
            });
        }));
    }
}
