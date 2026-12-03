package xyz.lumian.novia.api.platform.agnostic;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;



//**********************************************************************************************************************
@Target({ ElementType.CONSTRUCTOR, ElementType.METHOD })
@Retention(RetentionPolicy.CLASS)
public @interface PlatformTarget
{
    //******************************************************************************************************************
    /// Specifies the type of injection point that this container method can target.
    enum Target
    {
        /// Specifies that the injection point can only be a static field, which will be injected with the annotated
        /// method's initialisation logic. The method must be static and publicly accessible and either have no explicit
        /// and implicit parameters or one single parameter of type [xyz.lumian.novia.api.platform.IPlatform].
        ///
        /// This is the only target type that works on constructors, which will be used to initialise a field with.
        /// The enclosing class providing this constructor must be a static class and can not be a member class.
        INIT,
        
        /// Specifies that the injection point can only be a method's body, which will be injected with the annotated
        /// method's signature. The method must be static and publicly accessible and provide all the given
        /// parameters and return type that the to-be-injected method declares.
        EXEC,
        ;
    }
    
    //******************************************************************************************************************
    /// Specifies the target type upon injection (see [Target#INIT] and [Target#EXEC]).
    Target value();
}
