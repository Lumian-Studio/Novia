package xyz.lumian.novia.api.platform.agnostic;

import javax.annotation.processing.*;
import javax.lang.model.SourceVersion;
import javax.lang.model.element.Element;
import javax.lang.model.element.TypeElement;
import java.util.Set;



//**********************************************************************************************************************
@SupportedAnnotationTypes({
    "xyz.lumian.novia.api.platform.agnostic.PlatformExec",
    "xyz.lumian.novia.api.platform.agnostic.PlatformInit",
    "xyz.lumian.novia.api.platform.agnostic.PlatformEndpoint"
})
@SupportedSourceVersion(SourceVersion.RELEASE_17)
public class PlatformProcessor
    extends AbstractProcessor
{
    //******************************************************************************************************************
    @Override
    public synchronized void init(final ProcessingEnvironment processingEnv)
    {
        super.init(processingEnv);
    }
    
    @Override
    public boolean process(final Set<? extends TypeElement> annotations, final RoundEnvironment roundEnv)
    {
        for (final var ann : annotations)
        {
            for (final Element element : roundEnv.getElementsAnnotatedWith(ann))
            {
                this.processingEnv.getMessager().printError("Processing: " + element.getSimpleName());
            }
        }
        
        return true;
    }
}
