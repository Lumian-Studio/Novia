package xyz.lumian.novia.api.yaml.tags;

import com.google.common.collect.MapMaker;
import com.mojang.serialization.DynamicOps;
import org.snakeyaml.engine.v2.nodes.Tag;
import xyz.lumian.novia.api.yaml.YamlOps;

import java.util.Map;
import java.util.Objects;



//**********************************************************************************************************************
/// Describes a parsable custom tag for the YAML parser.
/// Types that tags can take are limited to [DynamicOps] create function types.
public class YamlTag<T>
{
    //******************************************************************************************************************
    private static final Map<String, YamlTag<?>> CACHE = (new MapMaker()).weakValues().makeMap();
    
    //******************************************************************************************************************
    public static <T> YamlTag<T> create(final String tagName, final Class<T> typeClass)
    {
        final YamlTag<?> tag = YamlTag.CACHE.computeIfAbsent(tagName, (key -> new YamlTag<>("!" + key, typeClass)));
        
        if (tag.typeClass != typeClass)
        {
            throw new IllegalStateException(
                "YAML tag '%s' was cached for result type %s, but was fetched for %s"
                    .formatted(tagName, tag.typeClass.getSimpleName(), typeClass.getSimpleName()));
        }
        
        //noinspection unchecked
        return (YamlTag<T>) tag;
    }
    
    //******************************************************************************************************************
    public final Tag                tag;
    public final Class<? extends T> typeClass;
    
    //******************************************************************************************************************
    private YamlTag(final String tag, final Class<? extends T> typeClass)
    {
        this.tag       = new Tag(tag);
        this.typeClass = typeClass;
    }
    
    //=======================================????=======================================================================
    @Override
    public String toString() { return this.tag.toString(); }
    
    @Override
    public boolean equals(final Object obj)
    {
        if (obj == this) { return true; }
        if (!(obj instanceof YamlTag<?> ytag)) { return false; }
        return this.tag.equals(ytag.tag);
    }
    
    @Override
    public int hashCode() { return Objects.hash(this.tag); }
}
