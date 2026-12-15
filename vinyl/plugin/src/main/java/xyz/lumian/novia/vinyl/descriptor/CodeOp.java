package xyz.lumian.novia.vinyl.descriptor;

import java.lang.classfile.CodeBuilder;



//**********************************************************************************************************************
@FunctionalInterface
public interface CodeOp
{
    //******************************************************************************************************************
    CodeOp START = (b -> b);
    
    //******************************************************************************************************************
    CodeBuilder build(CodeBuilder builder);
    
    //==================================================================================================================
    default CodeOp then(final CodeOp next) { return (builder -> next.build(this.build(builder))); }
}
