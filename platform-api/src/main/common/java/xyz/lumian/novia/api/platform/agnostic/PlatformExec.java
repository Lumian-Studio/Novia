package xyz.lumian.novia.api.platform.agnostic;

import org.intellij.lang.annotations.Language;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;



//**********************************************************************************************************************
@Retention(RetentionPolicy.CLASS)
@Target(ElementType.METHOD)
public @interface PlatformExec
{
    //******************************************************************************************************************
    @Language("jvm-class-name")
    String container();
    
    @Language("jvm-method-name")
    String method();
}
