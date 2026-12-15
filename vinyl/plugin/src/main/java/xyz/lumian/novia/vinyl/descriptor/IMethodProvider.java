package xyz.lumian.novia.vinyl.descriptor;

import java.lang.constant.ClassDesc;
import java.util.Collection;



//**********************************************************************************************************************
public interface IMethodProvider
{
    //******************************************************************************************************************
    CodeOp invoke(ClassDesc owner, boolean isInterface, Collection<CodeOp> par);
}
