package world.chiyomixin.thread;

import org.jspecify.annotations.Nullable;

public abstract class WorldThreadLockHandler {
    
    public static @Nullable WorldThreadLockHandler INSTANCE;
    
    protected WorldThreadLockHandler() {
        INSTANCE = this;
    }
    
    public abstract void lock(WorldThreadSafeLock worldThreadSafeLock);
    
    public abstract void unlock(WorldThreadSafeLock worldThreadSafeLock);
    
}
