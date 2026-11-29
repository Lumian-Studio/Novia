package xyz.lumian.novia.api.platform.event;



//**********************************************************************************************************************
public interface IEventAdapter<T>
{
    //******************************************************************************************************************
    Object adapter();
    void register(T adapter);
    String asString();
}
