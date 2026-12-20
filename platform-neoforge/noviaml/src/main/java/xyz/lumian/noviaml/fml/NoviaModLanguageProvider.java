package xyz.lumian.noviaml.fml;

import com.google.auto.service.AutoService;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModLoadingException;
import net.neoforged.fml.ModLoadingIssue;
import net.neoforged.neoforgespi.IIssueReporting;
import net.neoforged.neoforgespi.language.IModInfo;
import net.neoforged.neoforgespi.language.IModLanguageLoader;
import net.neoforged.neoforgespi.language.ModFileScanData;
import net.neoforged.neoforgespi.locating.IModFile;
import xyz.lumian.noviaml.mod.Entrypoint;

import java.lang.annotation.ElementType;
import java.util.*;



//**********************************************************************************************************************
@AutoService(IModLanguageLoader.class)
public class NoviaModLanguageProvider
    implements IModLanguageLoader
{
    //******************************************************************************************************************
    public static final String NAME    = "noviaml";
    public static final String VERSION = "1.0.0";
    
    //******************************************************************************************************************
    @Override public String name()    { return NoviaModLanguageProvider.NAME;    }
    @Override public String version() { return NoviaModLanguageProvider.VERSION; }
    
    //==================================================================================================================
    @Override
    public ModContainer loadMod(final IModInfo info, final ModFileScanData scanData, final ModuleLayer layer)
        throws ModLoadingException
    {
        final List<String> entrypoints = scanData.getAnnotatedBy(Entrypoint.class, ElementType.TYPE)
            .map(data -> data.clazz().getClassName())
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
