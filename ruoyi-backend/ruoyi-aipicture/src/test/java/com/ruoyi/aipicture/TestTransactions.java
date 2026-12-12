package com.ruoyi.aipicture;

import java.util.concurrent.Callable;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.AbstractPlatformTransactionManager;
import org.springframework.transaction.support.DefaultTransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;

/** 无数据库资源的事务装配；由 Spring 驱动真实同步回调，不能绕过存储事务约束。 */
final class TestTransactions {
    private TestTransactions() {}

    static TransactionTemplate template() {
        return new TransactionTemplate(new AbstractPlatformTransactionManager() {
            @Override protected Object doGetTransaction() { return new Object(); }
            @Override protected void doBegin(Object transaction, TransactionDefinition definition) {}
            @Override protected void doCommit(DefaultTransactionStatus status) {}
            @Override protected void doRollback(DefaultTransactionStatus status) {}
        });
    }

    static <T> T run(Callable<T> action) throws Exception { return execute(action, false); }
    static <T> T rollback(Callable<T> action) throws Exception { return execute(action, true); }

    private static <T> T execute(Callable<T> action, boolean rollback) throws Exception {
        try {
            return template().execute(status -> {
                if (rollback) status.setRollbackOnly();
                try { return action.call(); }
                catch (RuntimeException error) { throw error; }
                catch (Exception error) { throw new CheckedFailure(error); }
            });
        } catch (CheckedFailure error) { throw (Exception) error.getCause(); }
    }

    private static final class CheckedFailure extends RuntimeException {
        CheckedFailure(Exception cause) { super(cause); }
    }
}
