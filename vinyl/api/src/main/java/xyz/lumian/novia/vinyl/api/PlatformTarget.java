package xyz.lumian.novia.vinyl.api;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;



//**********************************************************************************************************************
/// A platform target indicates a static method must that may be considered for platform injection
///
/// When the Vinyl annotation processor encounters a platform target, it will record its declaration inside a file
/// (together with other platform points and targets) and send this file off to the Vinyl class transformer; which will
/// use this data to transform the byte code of the compiled classes.
@Retention(RetentionPolicy.CLASS)
@Target({ ElementType.CONSTRUCTOR, ElementType.METHOD })
public @interface PlatformTarget
{
    //******************************************************************************************************************
    /// Specifies the target type upon injection (see [PointType#INIT] and [PointType#EXEC]).
    ///
    /// An annotated constructor does not need to declare [PointType#INIT] as this is the only type it can be annotated
    /// with.
    PointType[] value() default {};
}
