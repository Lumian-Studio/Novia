package xyz.lumian.novia.vinyl.api;

import org.intellij.lang.annotations.Language;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;



//**********************************************************************************************************************
/// A platform point indicates a symbol (either a static method or a static field) must be considered for platform
/// injection.
///
/// When the Vinyl annotation processor encounters a platform point, it will record its declaration inside a file
/// (together with other platform points and targets) and send this file off to the Vinyl class transformer; which will
/// use this data to transform the byte code of the compiled classes.
@Retention(RetentionPolicy.CLASS)
@Target({ ElementType.FIELD, ElementType.METHOD })
public @interface PlatformPoint
{
    //******************************************************************************************************************
    /// Specifies the target classes that the initialisation routine is specified in.
    /// This is an array of class names, which allows to define different classes for different loader implementations.
    ///
    /// Do note that, if multiple of these match classes for just one loader, this will be a compilation error as the
    /// class transformer doesn't know which one to pick.
    ///
    /// Inner classes must be denoted with a '$' instead of a dot.
    @Language("jvm-class-name") String[] value();
    
    /// Specifies the method inside the classes specified by [#value()] that will be used to initialise the field
    /// with.
    ///
    /// If this is left empty, for fields only a constructor annotated with [PointType#INIT] can be used for
    /// initialisation; and for methods the name of the native method will be used instead.
    String method() default "";
}
