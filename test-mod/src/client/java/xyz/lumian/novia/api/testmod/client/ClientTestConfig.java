package xyz.lumian.novia.api.testmod.client;


import net.minecraft.resources.Identifier;
import xyz.lumian.novia.api.config.spec.ConfigSpec;
import xyz.lumian.novia.api.testmod.TestDefine;



//**********************************************************************************************************************
public record ClientTestConfig()
{
    //******************************************************************************************************************
    // We use the id for the provider as well as the specification, this is fine as long as we don't have multiple
    // providers for the same specification
    public static final Identifier ID = Identifier.fromNamespaceAndPath(TestDefine.ID, "client");
    
    public static final ConfigSpec<ClientTestConfig> SPEC = ConfigSpec.builder(ClientTestConfig.class, (b -> {}))
        .build(ClientTestConfig.ID, ClientTestConfig::new);
}
