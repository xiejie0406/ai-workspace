package com.ruoyi.knowflow;

import java.util.concurrent.*;
import org.springframework.security.concurrent.DelegatingSecurityContextRunnable;

/** 有界后台执行，捕获提交请求的若依身份，拒绝回退公共线程池。 */
public final class KnowFlowExecution {
    private static final ExecutorService POOL = new ThreadPoolExecutor(4, 4, 0, TimeUnit.SECONDS,
            new ArrayBlockingQueue<>(64), task -> {
                Thread worker = new Thread(task, "knowflow-agent"); worker.setDaemon(true); return worker;
            }, new ThreadPoolExecutor.AbortPolicy());
    private KnowFlowExecution() { }
    public static CompletableFuture<Void> runAsync(Runnable task) {
        return CompletableFuture.runAsync(new DelegatingSecurityContextRunnable(task), POOL);
    }
}
