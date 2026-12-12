package com.ruoyi.paiflow.worker.service;

import java.util.Objects;
import java.util.concurrent.Callable;

/** 节点执行序号不是Run租约attempt；异步调用捕获原序号，不能读取下一轮可变计数。 */
public final class JavaNodeAttemptScope implements AutoCloseable {
    private static final class Value {final String nodeId;final int ordinal;boolean active=true;Value(String n,int o){nodeId=n;ordinal=o;}String nodeId(){return nodeId;}int ordinal(){return ordinal;}}
    private static final ThreadLocal<Value> CURRENT=new ThreadLocal<>();
    private final Value previous;
    private JavaNodeAttemptScope(String nodeId,int ordinal) {
        if(nodeId==null || ordinal<0) throw new IllegalArgumentException("节点执行序号无效");
        previous=CURRENT.get(); CURRENT.set(new Value(nodeId,ordinal));
    }
    public static JavaNodeAttemptScope open(String nodeId,int ordinal) { return new JavaNodeAttemptScope(nodeId,ordinal); }
    public static int ordinal(String nodeId) {
        var value=CURRENT.get();
        if(value==null)return 0;
        if(!Objects.equals(value.nodeId(),nodeId))throw new WorkerException("OPERATION_PROTOCOL_INVALID","节点执行序号属于另一节点");
        return value.ordinal();
    }
    public static boolean bound() {return CURRENT.get()!=null;}
    public static int currentOrdinal(){var value=CURRENT.get();return value==null?0:value.ordinal();}
    public static void invalidate(){var value=CURRENT.get();if(value!=null)synchronized(value){value.active=false;}}
    public static void check(){var value=CURRENT.get();if(value!=null)synchronized(value){if(!value.active)throw new WorkerException("RUN_CANCELLED","原节点执行轮次已关闭");}}
    public static void write(Runnable write){var value=CURRENT.get();if(value==null){write.run();return;}synchronized(value){check();write.run();}}
    public static <T>T admit(java.util.function.Supplier<T> registration){var value=CURRENT.get();if(value==null)return registration.get();synchronized(value){check();return registration.get();}}
    public static <T> Callable<T> capture(Callable<T> callable) {
        var value=CURRENT.get();
        return ()->{var old=CURRENT.get();try{if(value==null)CURRENT.remove();else CURRENT.set(value);check();return callable.call();}finally{if(old==null)CURRENT.remove();else CURRENT.set(old);}};
    }
    @Override public void close() { if(previous==null)CURRENT.remove();else CURRENT.set(previous); }
}
