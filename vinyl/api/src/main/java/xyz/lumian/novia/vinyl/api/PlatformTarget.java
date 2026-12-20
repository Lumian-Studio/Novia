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
    /// Specifies the target type upon injection (see [PointType#INIT] and [PointType#EXEC]). Leave empty to not
    /// restraint the target to a specific type of injection point.
    ///
    /// For annotated constructors this must only ever be [PointType#INIT] which can as well be omitted.
    PointType[] value() default {};
}
