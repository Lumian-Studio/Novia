package xyz.lumian.novia.vinyl.util;

import java.util.Optional;



//**********************************************************************************************************************
@SuppressWarnings("OptionalUsedAsFieldOrParameterType")
public final class OpResult<T>
{
    //******************************************************************************************************************
    public final Optional<T>      success;
    public final Optional<String> error;
    
    //******************************************************************************************************************
    public OpResult(final T success)
    {
        this.success = Optional.of(success);
        this.error   = Optional.empty();
    }
    
    public OpResult(final String errorMessage)
    {
        this.success = Optional.empty();
        this.error   = Optional.of(errorMessage);
    }
    
    //==================================================================================================================
    public T      getValueOrThrow() { return this.success.orElseThrow(); }
    public String getErrorOrThrow() { return this.error  .orElseThrow(); }
    
    //==================================================================================================================
    public boolean isSuccess() { return this.success.isPresent(); }
    public boolean isError()   { return this.error  .isPresent(); }
}
