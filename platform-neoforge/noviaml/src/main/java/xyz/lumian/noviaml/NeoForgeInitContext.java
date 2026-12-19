package xyz.lumian.noviaml;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;



//**********************************************************************************************************************
public record NeoForgeInitContext(
    String       modId,
    ModContainer modContainer,
    IEventBus    modEventBus
) implements InitContext
{
    //******************************************************************************************************************
    
}
