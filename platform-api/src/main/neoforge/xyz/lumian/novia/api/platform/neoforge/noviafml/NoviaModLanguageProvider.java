package xyz.lumian.novia.api.platform.neoforge.noviafml;

import com.google.auto.service.AutoService;
import com.mojang.datafixers.util.Pair;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModLoadingException;
import net.neoforged.fml.ModLoadingIssue;
import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.neoforgespi.IIssueReporting;
import net.neoforged.neoforgespi.language.IModInfo;
import net.neoforged.neoforgespi.language.IModLanguageLoader;
import net.neoforged.neoforgespi.language.ModFileScanData;
import net.neoforged.neoforgespi.locating.IModFile;
import xyz.lumian.novia.api.platform.mod.Entrypoint;

import java.lang.annotation.ElementType;
import java.util.*;
import java.util.stream.Stream;



//**********************************************************************************************************************
@AutoService(IModLanguageLoader.class)
public class NoviaModLanguageProvider
    implements IModLanguageLoader
{
    //******************************************************************************************************************
    public static final String NAME    = "noviafml";
    public static final String VERSION = "1.0.0";
    
    //******************************************************************************************************************
    @SuppressWarnings("unchecked")
    private static List<String> getDependencies(final ModFileScanData.AnnotationData data)
    {
        final Object depends = data.annotationData().get("dependsOn");
        return (depends != null ? (List<String>) depends : List.of());
    }
    
    //******************************************************************************************************************
    @Override public String name()    { return NoviaModLanguageProvider.NAME;    }
    @Override public String version() { return NoviaModLanguageProvider.VERSION; }
    
    //==================================================================================================================
    @Override
    public ModContainer loadMod(final IModInfo info, final ModFileScanData scanData, final ModuleLayer layer)
        throws ModLoadingException
    {
        final List<String> entrypoints = scanData.getAnnotatedBy(Entrypoint.class, ElementType.TYPE)
            .flatMap(data ->
            {
                final List<String> deps = NoviaModLanguageProvider.getDependencies(data);
                
                if (deps.stream().allMatch(id -> FMLLoader.getCurrent().getLoadingModList().getModFileById(id) != null))
                {
                    return Stream.of(Pair.of(data.clazz().getClassName(), deps));
                }
                
                return Stream.empty();
            })
            .sorted(Comparator.comparingInt(p -> p.getSecond().size()))
            .map(Pair::getFirst)
            .toList();
        return new NoviaModContainer(info, entrypoints, scanData, layer);
    }
    
    @Override
    public void validate(final IModFile file, final Collection<ModContainer> loadedContainers,
                         final IIssueReporting reporter)
    {
        if (file.getModInfos().size() > 1)
        {
            reporter.addIssue(ModLoadingIssue
                .error("novia.modloadingissue.noviafml.ambiguous_mod_declaration", file.getModInfos().size())
                .withAffectedModFile(file));
        }
        else if (file.getModInfos().isEmpty())
        {
            file.getScanResult().getAnnotatedBy(Entrypoint.class, ElementType.TYPE).forEach(ad ->
                reporter.addIssue(ModLoadingIssue
                    .error("novia.modloadingissue.noviafml.unknown_mod", ad.clazz().getClassName(), file.getFilePath())
                    .withAffectedModFile(file)));
        }
    }
}
