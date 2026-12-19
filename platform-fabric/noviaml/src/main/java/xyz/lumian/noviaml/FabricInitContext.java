package xyz.lumian.noviaml;



//**********************************************************************************************************************
public record FabricInitContext()
    implements InitContext
{
    //******************************************************************************************************************
    public static FabricInitContext INSTANCE = new FabricInitContext();
}
