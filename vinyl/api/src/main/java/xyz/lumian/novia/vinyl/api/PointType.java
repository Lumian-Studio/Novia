package xyz.lumian.novia.vinyl.api;



//**********************************************************************************************************************
/// Specifies the type of injection point that this container method can target.
public enum PointType
{
    /// Specifies that the injection point can only be a static field, which will be injected with the annotated
    /// method's initialisation logic. The method must be static and publicly accessible and have no explicit
    /// parameters.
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
