package com.ruoyi.mixun.integration;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;
import org.springframework.stereotype.Component;
/** 当前部署为单JVM；本地锁用于重复登录串行化，持久数据正确性仍由数据库约束负责。 */
@Component("mixun.localLockTemplate") @MixunEnabled
public final class LocalLockTemplate {
    private final ConcurrentHashMap<String,ReentrantLock> locks=new ConcurrentHashMap<>();
    public record LockInfo(ReentrantLock value) {}
    public LockInfo lock(String key,long leaseMillis,long waitMillis){
        ReentrantLock lock=locks.computeIfAbsent(key,k->new ReentrantLock());
        try{return lock.tryLock(waitMillis,TimeUnit.MILLISECONDS)?new LockInfo(lock):null;}
        catch(InterruptedException e){Thread.currentThread().interrupt();throw new IllegalStateException("登录锁等待中断",e);}
    }
    public void releaseLock(LockInfo info){if(info!=null && info.value().isHeldByCurrentThread())info.value().unlock();}
}
