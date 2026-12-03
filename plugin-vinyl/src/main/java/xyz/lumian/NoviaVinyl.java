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

import org.gradle.api.Plugin;
import org.gradle.api.Project;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.file.FileCollection;
import org.gradle.api.internal.TaskOutputsInternal;
import org.gradle.api.tasks.TaskProvider;
import org.gradle.api.tasks.compile.JavaCompile;
import org.gradle.api.tasks.util.PatternFilterable;



//**********************************************************************************************************************
public class NoviaVinyl
    implements Plugin<Project>
{
    //******************************************************************************************************************
    @Override
    public void apply(final Project project)
    {
        final VinylExtension ext = project.getExtensions().create("vinyl", VinylExtension.class);
        
        final TaskProvider<VinylInjectionTask> injection_provider = project.getTasks()
            .register("injectPlatformClasses", VinylInjectionTask.class);
        final TaskProvider<JavaCompile>        compile_provider = project.getTasks()
            .named("compileJava", JavaCompile.class);
        
        injection_provider.configure(task ->
        {
            task.dependsOn(compile_provider);
            
            task.setGroup("vinyl");
            task.setDescription(
                "Configures the given classes that should be transformed with the specified injection targets");
            
            task.getContainers() .set(ext.getInjectionTargets());
            task.getToConfigure().set(ext.getInjectionPoints());
            task.getClasspath()  .set(compile_provider.map(JavaCompile::getDestinationDirectory).map(prop -> prop
                .getAsFileTree()
                .matching(pattern -> pattern
                    .include("**/*.class")
                    .exclude("**/package-info.class", "**/module-info.class"))));
            task.getBuildDir()   .set(compile_provider.map(JavaCompile::getDestinationDirectory)
                .flatMap(DirectoryProperty::getAsFile));
        });
        project.getTasks().named("classes", task -> task.dependsOn(injection_provider));
    }
}
