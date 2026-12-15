package xyz.lumian.novia.vinyl.api;



//**********************************************************************************************************************
public class Vinyl
{
    //******************************************************************************************************************
    /// Native fields (not to be confused with Java native), must be initialised with this method to be able to be
    /// considered for platform injection.
    ///
    /// This must only be used for platform native fields.
    public static <T> T pnative() { throw new UnsupportedOperationException("not initialised"); }
}
