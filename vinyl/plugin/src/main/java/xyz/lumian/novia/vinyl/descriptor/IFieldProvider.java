package xyz.lumian.novia.vinyl.descriptor;

import java.lang.constant.ClassDesc;



//**********************************************************************************************************************
public interface IFieldProvider
{
    //******************************************************************************************************************
    CodeOp load(ClassDesc owner);
    CodeOp store(ClassDesc owner);
}
