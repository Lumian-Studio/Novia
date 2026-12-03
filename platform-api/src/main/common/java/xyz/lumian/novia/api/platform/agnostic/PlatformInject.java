package xyz.lumian.novia.api.platform.agnostic;

import org.intellij.lang.annotations.Language;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;



//**********************************************************************************************************************
@Retention(RetentionPolicy.CLASS)
@Target({ ElementType.FIELD, ElementType.METHOD })
public @interface PlatformInject
{
    //******************************************************************************************************************
    /// Specifies the target classes that the initialisation routine is specified in.
    /// This is an array of class names, which allows to define different classes for different loader implementations.
    ///
    /// Do note that, if multiple of these match classes for just one loader, this will be a compilation error.
    @Language("jvm-class-name")
    String[] targets();
    
    /// Specifies the method inside the classes specified by [#targets()] that will be used to initialise the field
    /// with.
    ///
    /// If this is left empty, only a constructor annotated with [PlatformTarget.Target#INIT] can be used for
    /// initialisation.
    String method() default "";
}
