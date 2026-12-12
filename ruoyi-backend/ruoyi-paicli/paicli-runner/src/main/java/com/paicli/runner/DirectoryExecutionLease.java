package com.paicli.runner;

import java.io.IOException;
import java.nio.file.Path;

/** 独立CLI与中心执行共用同一OS用户默认锁目录；不按运行模式或会话分区。 */
public final class DirectoryExecutionLease implements AutoCloseable {
    private final PhysicalDirectoryLease delegate;

    private DirectoryExecutionLease(PhysicalDirectoryLease delegate) {
        this.delegate = delegate;
    }

    /** 领取当前用户home下的目录执行锁；调用方不能通过选择另一个状态目录绕过。 */
    public static DirectoryExecutionLease acquire(Path requested) throws IOException {
        return new DirectoryExecutionLease(PhysicalDirectoryLease.acquire(
                requested, Path.of(System.getProperty("user.home"))));
    }

    @Override public void close() throws IOException {
        delegate.close();
    }
}
