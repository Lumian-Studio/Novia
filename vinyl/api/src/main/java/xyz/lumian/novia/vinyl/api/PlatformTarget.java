package xyz.lumian.novia.vinyl.api;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;



//**********************************************************************************************************************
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
