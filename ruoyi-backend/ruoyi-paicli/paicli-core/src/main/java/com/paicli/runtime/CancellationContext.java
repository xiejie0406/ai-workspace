package com.paicli.runtime;

import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.function.Supplier;

/** 每次运行的取消上下文；没有绑定的线程不得借用其他运行的令牌。 */
public final class CancellationContext {
    private static final InheritableThreadLocal<Context> LOCAL = new InheritableThreadLocal<>();

    private CancellationContext() {
    }

    public static CancellationToken startRun() {
        CancellationToken token = new CancellationToken();
        LOCAL.set(new Context(token, LOCAL.get(), Thread.currentThread()));
        return token;
    }

    public static CancellationToken current() {
        Context context = LOCAL.get();
        return context == null ? null : context.token();
    }

    public static boolean isCancelled() {
        CancellationToken token = current();
        return Thread.currentThread().isInterrupted() || token != null && token.isCancelled();
    }

    /** 只清理本线程的指定运行，嵌套运行结束后恢复外层；不改变子线程的绑定。 */
    public static void clear(CancellationToken token) {
        if (token != null) {
            restore(without(LOCAL.get(), token));
        }
    }

    /** 提交到复用线程池前捕获令牌，不能依赖线程第一次创建时继承的上下文。 */
    public static <T> Callable<T> wrap(Callable<T> task) {
        return wrap(current(), task);
    }

    public static <T> Callable<T> wrap(CancellationToken token, Callable<T> task) {
        Objects.requireNonNull(task, "task");
        return () -> {
            Context previous = ownedContext(LOCAL.get(), Thread.currentThread());
            restore(token == null ? null : new Context(token, null, Thread.currentThread()));
            try {
                return task.call();
            } finally {
                restore(previous);
            }
        };
    }

    public static Runnable wrap(Runnable task) {
        return wrap(current(), task);
    }

    public static Runnable wrap(CancellationToken token, Runnable task) {
        Objects.requireNonNull(task, "task");
        return () -> {
            Context previous = ownedContext(LOCAL.get(), Thread.currentThread());
            restore(token == null ? null : new Context(token, null, Thread.currentThread()));
            try {
                task.run();
            } finally {
                restore(previous);
            }
        };
    }

    /** CompletableFuture 的 Supplier 回调也必须在提交时捕获所属运行。 */
    public static <T> Supplier<T> wrapSupplier(Supplier<T> task) {
        Objects.requireNonNull(task, "task");
        CancellationToken token = current();
        return () -> {
            Context previous = ownedContext(LOCAL.get(), Thread.currentThread());
            restore(token == null ? null : new Context(token, null, Thread.currentThread()));
            try {
                return task.get();
            } finally {
                restore(previous);
            }
        };
    }

    private static Context without(Context context, CancellationToken token) {
        if (context == null) {
            return null;
        }
        Context parent = without(context.parent(), token);
        if (context.token() == token) {
            return parent;
        }
        return parent == context.parent() ? context : new Context(context.token(), parent, context.owner());
    }

    /** 冷线程池可能继承创建者的旧上下文；回调结束不得把它恢复为线程池默认状态。 */
    private static Context ownedContext(Context context, Thread owner) {
        if (context == null) {
            return null;
        }
        Context parent = ownedContext(context.parent(), owner);
        if (context.owner() != owner) {
            return parent;
        }
        return parent == context.parent() ? context : new Context(context.token(), parent, owner);
    }

    private static void restore(Context context) {
        if (context == null) {
            LOCAL.remove();
        } else {
            LOCAL.set(context);
        }
    }

    private record Context(CancellationToken token, Context parent, Thread owner) {
    }
}
