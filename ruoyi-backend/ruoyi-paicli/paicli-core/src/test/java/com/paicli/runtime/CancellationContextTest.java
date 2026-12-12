package com.paicli.runtime;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.*;

@Timeout(10)
class CancellationContextTest {

    @Test
    void childThreadKeepsRunTokenAfterParentClearsContext() throws Exception {
        CancellationToken token = CancellationContext.startRun();
        ExecutorService executor = Executors.newSingleThreadExecutor();
        CountDownLatch parentCleared = new CountDownLatch(1);
        try {
            Future<Boolean> result = executor.submit(() -> {
                parentCleared.await();
                return CancellationContext.current() == token;
            });
            CancellationContext.clear(token);
            parentCleared.countDown();
            assertTrue(result.get(5, TimeUnit.SECONDS));
        } finally {
            parentCleared.countDown();
            token.cancel();
            CancellationContext.clear(token);
            executor.shutdownNow();
        }
    }

    @Test
    void existingUnboundWorkerDoesNotBorrowAnotherRunsCancellation() throws Exception {
        ExecutorService executor = Executors.newSingleThreadExecutor();
        assertNull(executor.submit(CancellationContext::current).get(5, TimeUnit.SECONDS));
        CancellationToken token = CancellationContext.startRun();
        try {
            token.cancel();
            assertNull(executor.submit(CancellationContext::current).get(5, TimeUnit.SECONDS));
            assertFalse(executor.submit(CancellationContext::isCancelled).get(5, TimeUnit.SECONDS));
        } finally {
            CancellationContext.clear(token);
            executor.shutdownNow();
        }
    }

    @Test
    void finishingNestedRunRestoresOuterRun() {
        CancellationToken outer = CancellationContext.startRun();
        CancellationToken inner = CancellationContext.startRun();
        try {
            outer.cancel();
            assertSame(inner, CancellationContext.current());
            assertFalse(CancellationContext.isCancelled());
            CancellationContext.clear(inner);
            assertSame(outer, CancellationContext.current());
            assertTrue(CancellationContext.isCancelled());
        } finally {
            CancellationContext.clear(inner);
            CancellationContext.clear(outer);
        }
        assertNull(CancellationContext.current());
    }

    @Test
    void clearingOuterRunFirstDoesNotResurrectIt() {
        CancellationToken outer = CancellationContext.startRun();
        CancellationToken inner = CancellationContext.startRun();
        try {
            CancellationContext.clear(outer);
            assertSame(inner, CancellationContext.current());
            CancellationContext.clear(inner);
            assertNull(CancellationContext.current());
        } finally {
            CancellationContext.clear(inner);
            CancellationContext.clear(outer);
        }
    }

    @Test
    void reusedWorkerGetsTheSubmittedRunAndIsClearedAfterFailure() throws Exception {
        ExecutorService executor = Executors.newSingleThreadExecutor();
        assertNull(executor.submit(CancellationContext::current).get(5, TimeUnit.SECONDS));
        CancellationToken first = CancellationContext.startRun();
        Callable<CancellationToken> firstTask = CancellationContext.wrap(CancellationContext::current);
        CancellationContext.clear(first);
        CancellationToken second = CancellationContext.startRun();
        try {
            first.cancel();
            assertSame(first, executor.submit(firstTask).get(5, TimeUnit.SECONDS));
            Callable<Boolean> secondTask = CancellationContext.wrap(() -> {
                assertSame(second, CancellationContext.current());
                return CancellationContext.isCancelled();
            });
            assertFalse(executor.submit(secondTask).get(5, TimeUnit.SECONDS));
            Callable<Void> failure = CancellationContext.wrap(() -> {
                assertSame(second, CancellationContext.current());
                throw new IllegalStateException("test failure");
            });
            assertThrows(ExecutionException.class, () -> executor.submit(failure).get(5, TimeUnit.SECONDS));
            assertNull(executor.submit(CancellationContext::current).get(5, TimeUnit.SECONDS));
        } finally {
            CancellationContext.clear(first);
            CancellationContext.clear(second);
            executor.shutdownNow();
        }
    }

    @Test
    void runnableBindingRestoresOuterContextEvenAfterException() {
        CancellationToken outer = CancellationContext.startRun();
        CancellationToken other = new CancellationToken();
        try {
            Runnable task = CancellationContext.wrap(other, (Runnable) () -> {
                assertSame(other, CancellationContext.current());
                throw new IllegalArgumentException("test failure");
            });
            assertThrows(IllegalArgumentException.class, task::run);
            assertSame(outer, CancellationContext.current());
            Runnable unbound = CancellationContext.wrap(null, () -> assertNull(CancellationContext.current()));
            unbound.run();
            assertSame(outer, CancellationContext.current());
        } finally {
            CancellationContext.clear(outer);
        }
    }

    @Test
    void supplierCapturesTheCurrentRunForCompletableFuture() throws Exception {
        ExecutorService executor = Executors.newSingleThreadExecutor();
        assertNull(executor.submit(CancellationContext::current).get(5, TimeUnit.SECONDS));
        CancellationToken token = CancellationContext.startRun();
        Supplier<CancellationToken> supplier = CancellationContext.wrapSupplier(CancellationContext::current);
        CancellationContext.clear(token);
        try {
            assertSame(token, CompletableFuture.supplyAsync(supplier, executor).get(5, TimeUnit.SECONDS));
            assertNull(executor.submit(CancellationContext::current).get(5, TimeUnit.SECONDS));
        } finally {
            CancellationContext.clear(token);
            executor.shutdownNow();
        }
    }

    @Test
    void coldExecutorDoesNotKeepInheritedTokenAfterSuccessfulCallbacks() throws Exception {
        for (int kind = 0; kind < 3; kind++) {
            assertColdExecutorCleared(kind, false);
        }
    }

    @Test
    void coldExecutorDoesNotKeepInheritedTokenAfterFailedCallbacks() throws Exception {
        for (int kind = 0; kind < 3; kind++) {
            assertColdExecutorCleared(kind, true);
        }
    }

    private void assertColdExecutorCleared(int kind, boolean failure) throws Exception {
        // 不预热：第一次提交在 token 已绑定时创建线程，精确复现冷池继承前态。
        ExecutorService executor = Executors.newSingleThreadExecutor();
        CancellationToken token = CancellationContext.startRun();
        try {
            Future<?> submitted;
            if (kind == 0) {
                Callable<CancellationToken> callback = CancellationContext.wrap(() -> {
                    assertSame(token, CancellationContext.current());
                    if (failure) throw new IllegalStateException("callback failed");
                    return CancellationContext.current();
                });
                submitted = executor.submit(callback);
            } else if (kind == 1) {
                Runnable callback = CancellationContext.wrap((Runnable) () -> {
                    assertSame(token, CancellationContext.current());
                    if (failure) throw new IllegalStateException("callback failed");
                });
                submitted = executor.submit(callback);
            } else {
                submitted = CompletableFuture.supplyAsync(CancellationContext.wrapSupplier(() -> {
                    assertSame(token, CancellationContext.current());
                    if (failure) throw new IllegalStateException("callback failed");
                    return CancellationContext.current();
                }), executor);
            }
            if (failure) {
                assertThrows(ExecutionException.class, () -> submitted.get(5, TimeUnit.SECONDS));
            } else {
                submitted.get(5, TimeUnit.SECONDS);
            }
            assertNull(executor.submit(CancellationContext::current).get(5, TimeUnit.SECONDS));
            token.cancel();
            assertFalse(executor.submit(CancellationContext::isCancelled).get(5, TimeUnit.SECONDS));
            assertSame(token, CancellationContext.current(), "工作线程清理不影响提交者");
        } finally {
            CancellationContext.clear(token);
            executor.shutdownNow();
        }
    }

    @Test
    void interruptionWithoutBoundRunStillCancelsTheOperation() throws Exception {
        ExecutorService executor = Executors.newSingleThreadExecutor();
        try {
            assertTrue(executor.submit(() -> {
                Thread.currentThread().interrupt();
                try {
                    return CancellationContext.isCancelled();
                } finally {
                    Thread.interrupted();
                }
            }).get(5, TimeUnit.SECONDS));
        } finally {
            executor.shutdownNow();
        }
    }
}
