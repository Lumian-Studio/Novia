package xyz.lumian.noviaml.mod;




//**********************************************************************************************************************
/// Specifies a class to be an entry point to a novia backed Minecraft mod. This annotation allows a class to be an
/// entrypoint for multiple loaders.
public @interface Entrypoint
{
    //******************************************************************************************************************
    /// Specifies mod IDs that are needed to be present in order for this [Entrypoint] to be considered.
    /// Do note that this is only supported by some loaders, on Fabric for example, this will be completely ignored.
    String[] dependsOn() default {};
}
