package xyz.lumian.novia.api.platform.bootstrap;

import xyz.lumian.novia.api.platform.Environment;



//**********************************************************************************************************************
/// Specifies a class that is to be automatically picked up by the mod handler and executed.
/// Any class with this annotation will be collected
public @interface Bootstrap
{
    //******************************************************************************************************************
    /// Specifies the method name that should be used to bootstrap contents of a class. This is optional, if there
    /// is no bootstrap method, nothing will happen.
    ///
    /// If a bootstrap method is declared, it must follow the name of this value, be static and declare either one
    /// parameter of type [xyz.lumian.novia.api.platform.mod.InitContext] or no parameters.
    ///
    /// By default, the method must be named "bootstrap"
    String value() default "bootstrap";
    
    /// If specified, will only be bootstrapped in the given environment.
    Environment[] env() default {};
}
