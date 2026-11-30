package xyz.lumian.novia.api.platform.neoforge.noviafml;

import com.mojang.datafixers.util.Pair;
import lombok.Getter;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.EventBusErrorMessage;
import net.neoforged.bus.api.BusBuilder;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.EventListener;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModLoadingContext;
import net.neoforged.fml.ModLoadingException;
import net.neoforged.fml.ModLoadingIssue;
import net.neoforged.fml.event.IModBusEvent;
import net.neoforged.fml.javafmlmod.AutomaticEventSubscriber;
import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.neoforgespi.language.IModInfo;
import net.neoforged.neoforgespi.language.ModFileScanData;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.Marker;
import org.apache.logging.log4j.MarkerManager;
import xyz.lumian.novia.api.platform.mod.IModEntrypoint;
import xyz.lumian.novia.api.platform.mod.InitContext;
import xyz.lumian.novia.api.platform.mod.IClientEntrypoint;
import xyz.lumian.novia.api.platform.mod.IMutualEntrypoint;
import xyz.lumian.novia.api.platform.mod.IServerEntrypoint;

import java.lang.reflect.InvocationTargetException;
import java.util.*;
import java.util.stream.Stream;



//**********************************************************************************************************************
@SuppressWarnings("UnstableApiUsage")
public class NoviaModContainer
    extends ModContainer
{
    //******************************************************************************************************************
    private static final Logger LOGGER  = LogManager.getLogger();
    private static final Marker LOADING = MarkerManager.getMarker("LOADING");
    
    //******************************************************************************************************************
    private static void onEventFailed(final IEventBus bus, final Event e, final EventListener[] listeners,
                                      final int i, final Throwable throwable)
    {
        NoviaModContainer.LOGGER.error(new EventBusErrorMessage(e, i, listeners, throwable));
    }
    
    //******************************************************************************************************************
    private final List<Class<? extends IModEntrypoint>> modClasses;
    private final ModFileScanData                       scanResults;
    private final Module                                layer;
    
    @Getter
    private final IEventBus eventBus;
    
    //******************************************************************************************************************
    public NoviaModContainer(final IModInfo info, final List<String> entrypoints, final ModFileScanData scanData,
                             final ModuleLayer gameLayer)
    {
        super(info);
        
        NoviaModContainer.LOGGER.debug(NoviaModContainer.LOADING,
                                       "Creating FMLModContainer instance for {} with entrypoints {}",
                                       info.getModId(), entrypoints);
        this.scanResults = scanData;
        this.layer       = gameLayer.findModule(info.getOwningFile().getFile().getId()).orElseThrow();
        this.eventBus    = BusBuilder.builder()
            .setExceptionHandler(NoviaModContainer::onEventFailed)
            .markerType(IModBusEvent.class)
            .allowPerPhasePost()
            .build();

        final ModLoadingContext ctx = ModLoadingContext.get();
        
        try
        {
            ctx.setActiveContainer(this);
            this.modClasses = entrypoints.stream()
                .flatMap(className ->
                {
                    try
                    {
                        final Class<?> cls = Class.forName(this.layer, className);
                        
                        if (cls == null)
                        {
                            throw new ClassNotFoundException("Entrypoint " + className + " could not be found");
                        }
                        
                        final Dist          dist  = FMLLoader.getCurrent().getDist();
                        final EnumSet<Dist> dists = EnumSet.noneOf(Dist.class);
                        
                        if (IClientEntrypoint.class.isAssignableFrom(cls))
                        {
                            dists.add(Dist.CLIENT);
                        }
                        
                        if (IServerEntrypoint.class.isAssignableFrom(cls))
                        {
                            dists.add(Dist.DEDICATED_SERVER);
                        }
                        
                        if (dists.isEmpty())
                        {
                            throw new ClassCastException(
                                "Class is not a valid entrypoint, it is does not implement any of "
                                    + Arrays.toString(new Object[]{
                                        IClientEntrypoint.class, IServerEntrypoint.class, IMutualEntrypoint.class
                                    }));
                        }
                        
                        if (!dists.contains(dist))
                        {
                            NoviaModContainer.LOGGER.trace(
                                NoviaModContainer.LOADING,
                                "Entrypoint {} not eligible for {}", cls, dist.name());
                            return Stream.empty();
                        }
                        
                        NoviaModContainer.LOGGER.trace(NoviaModContainer.LOADING, "Loaded entrypoint {} with {}",
                                                       cls.getName(), cls.getClassLoader());
                        
                        return Stream.of(Pair.of(cls.asSubclass(IModEntrypoint.class), dists));
                    }
                    catch (final Throwable ex)
                    {
                        NoviaModContainer.LOGGER.error(NoviaModContainer.LOADING, "Failed to load entrypoint {}",
                                                       className, ex);
                        throw new ModLoadingException(ModLoadingIssue
                            .error("fml.modloadingissue.failedtoloadmodclass")
                            .withCause(ex)
                            .withAffectedMod(info));
                    }
                })
                .sorted(Comparator.comparingInt(p -> -p.getSecond().size()))
                .<Class<? extends IModEntrypoint>>map(Pair::getFirst)
                .toList();
        }
        finally
        {
            ctx.setActiveContainer(null);
        }
    }
    
    //==================================================================================================================
    @Override
    protected void constructMod()
    {
        for (final var clazz : this.modClasses)
        {
            try
            {
                final var ctor = Arrays.stream(clazz.getConstructors())
                    .filter(p_ctor -> (p_ctor.getParameterCount() == 0))
                    .findFirst()
                    .orElseThrow(() -> new RuntimeException("Mod entrypoint " + clazz
                        + " must have at least 1 constructor with no explicit or implicit arguments"));
                
                final IModEntrypoint entrypoint = clazz.cast(ctor.newInstance());
                entrypoint.initialise(new InitContext());
                
                NoviaModContainer.LOGGER.trace(NoviaModContainer.LOADING, "Loaded mod instance {} of type {}",
                                               this.getModId(), clazz.getName());
            }
            catch (final Throwable th)
            {
                final Throwable ex = (th instanceof InvocationTargetException ? th.getCause() : th);
                NoviaModContainer.LOGGER.error(NoviaModContainer.LOADING,
                                               "Failed to create mod instance. Mod ID: {}, class {}",
                                               this.getModId(), clazz.getName(), ex);
                throw new ModLoadingException(ModLoadingIssue
                    .error("fml.modloadingissue.failedtoloadmod")
                    .withCause(ex)
                    .withAffectedMod(this.modInfo));
            }
        }
        
        try
        {
            NoviaModContainer.LOGGER.trace(NoviaModContainer.LOADING, "Injecting Automatic event subscribers for {}",
                                           this.getModId());
            AutomaticEventSubscriber.inject(this, this.scanResults, this.layer);
            NoviaModContainer.LOGGER.trace(NoviaModContainer.LOADING, "Completed Automatic event subscribers for {}",
                                           this.getModId());
        }
        catch (final Throwable ex)
        {
            NoviaModContainer.LOGGER.error(NoviaModContainer.LOADING,
                                           "Failed to register automatic subscribers. Mod ID: {}",
                                           this.getModId(), ex);
            throw new ModLoadingException(ModLoadingIssue
                .error("fml.modloadingissue.failedtoloadmod")
                .withCause(ex)
                .withAffectedMod(this.modInfo));
        }
    }
}
