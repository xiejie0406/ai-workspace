package com.paicli.runner;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.channels.OverlappingFileLockException;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.locks.ReentrantLock;

/** 同一用户锁目录中的任务、PTY及独立CLI共享真实目录互斥。 */
final class PhysicalDirectoryLease implements AutoCloseable {
    static final String REGISTRY_LOCK = "physical-directory-registry.lock";
    private static final String RECORD_PREFIX = "physical-";
    private static final String RECORD_SUFFIX = ".root";
    private static final String RECORD_VERSION = "v1\n";
    private static final int MAX_RECORD_BYTES = 64 * 1024;
    private static final int MAX_RECORDS = 1024;
    private static final int MAX_TOTAL_RECORD_BYTES = 4 * 1024 * 1024;
    // 保留同JVM旧调用的互斥，包括测试显式传不同lockHome的情况。
    private static final Set<Path> ACTIVE = new HashSet<>();
    private static final Set<Path> REGISTERED = new HashSet<>();
    private static final ReentrantLock REGISTRATION = new ReentrantLock();
    private final Path root;
    private final WorkspaceLockDirectory.Held held;
    private final WorkspaceLockDirectory.Held legacyHeld;
    private boolean closed;

    private PhysicalDirectoryLease(Path root, WorkspaceLockDirectory.Held held,
                                   WorkspaceLockDirectory.Held legacyHeld) {
        this.root = root;
        this.held = held;
        this.legacyHeld = legacyHeld;
    }

    static PhysicalDirectoryLease acquire(Path requested, Path lockHome) throws IOException {
        final ResourceFingerprint fingerprint;
        try {
            fingerprint = new ResourceFingerprint(requested);
        } catch (IOException | RuntimeException invalid) {
            throw new IOException("执行目录不可用于互斥校验", invalid);
        }
        Path root = fingerprint.root();
        synchronized (ACTIVE) {
            for (Path active : ACTIVE) {
                if (overlaps(root, active)) throw conflict();
            }
            ACTIVE.add(root);
        }
        WorkspaceLockDirectory.Held rootHeld = null;
        WorkspaceLockDirectory.Held legacyHeld = null;
        boolean registrationHeld = false;
        try {
            if (!REGISTRATION.tryLock()) throw new IOException("目录锁登记正在使用");
            registrationHeld = true;
            Path directory = WorkspaceLockDirectory.prepare(lockHome);
            // tryLock只做一次，注册争用明确失败，不无限等待别的进程。
            try (WorkspaceLockDirectory.Held registration = WorkspaceLockDirectory.acquire(directory, REGISTRY_LOCK)) {
                removeStaleAndCheckOverlap(directory, root);
                // 沿用旧精确根锁名，仍能与旧版本相同根锁相互拒绝。
                legacyHeld = WorkspaceLockDirectory.acquire(directory, fingerprint.rootFingerprint() + ".lock");
                rootHeld = WorkspaceLockDirectory.acquire(directory, "physical-live-" + fingerprint.rootFingerprint() + ".lock");
                publishRecord(directory, root, fingerprint.rootFingerprint());
                synchronized (ACTIVE) { REGISTERED.add(root); }
            }
            return new PhysicalDirectoryLease(root, rootHeld, legacyHeld);
        } catch (IOException | RuntimeException failure) {
            if (rootHeld != null) {
                try { rootHeld.close(); } catch (IOException closeFailure) { failure.addSuppressed(closeFailure); }
            }
            if (legacyHeld != null) {
                try { legacyHeld.close(); } catch (IOException closeFailure) { failure.addSuppressed(closeFailure); }
            }
            synchronized (ACTIVE) { REGISTERED.remove(root); ACTIVE.remove(root); }
            throw new IOException("目录执行锁不可用或已有冲突，请结束相关执行后重试", failure);
        } finally {
            if (registrationHeld) REGISTRATION.unlock();
        }
    }

    private static void removeStaleAndCheckOverlap(Path directory, Path requested) throws IOException {
        int count = 0;
        int bytes = 0;
        try (DirectoryStream<Path> entries = Files.newDirectoryStream(directory, RECORD_PREFIX + "*" + RECORD_SUFFIX)) {
            for (Path record : entries) {
                if (++count > MAX_RECORDS) throw new IOException("目录锁登记数量超过限制");
                String filename = record.getFileName().toString();
                if (!filename.matches("physical-[0-9a-f]{64}\\.root")) {
                    throw new IOException("目录锁登记名称无效");
                }
                WorkspaceLockDirectory.requireFile(record);
                long size = Files.size(record);
                if (size < RECORD_VERSION.length() + 1 || size > MAX_RECORD_BYTES
                        || bytes + size > MAX_TOTAL_RECORD_BYTES) {
                    throw new IOException("目录锁登记大小超过限制");
                }
                bytes += (int) size;
                String identity = filename.substring(RECORD_PREFIX.length(), filename.length() - RECORD_SUFFIX.length());
                Path registered = readRecord(record, identity);
                Path lockFile = directory.resolve("physical-live-" + identity + ".lock");
                // 缺失／异常锁节点不能推测为无主；仅tryLock成功才确认登记陈旧。
                WorkspaceLockDirectory.requireFile(lockFile);
                boolean heldHere;
                synchronized (ACTIVE) { heldHere = REGISTERED.contains(registered); }
                if (heldHere || isHeld(lockFile)) {
                    if (overlaps(requested, registered)) throw conflict();
                } else {
                    // 注册互斥仍持有；不会有配合此协议的进程在此时重新领取旧登记。
                    WorkspaceLockDirectory.requireFile(record);
                    Files.delete(record);
                }
            }
        }
    }

    private static Path readRecord(Path record, String expectedIdentity) throws IOException {
        ByteBuffer data = ByteBuffer.allocate(MAX_RECORD_BYTES + 1);
        try (FileChannel channel = FileChannel.open(record, StandardOpenOption.READ, LinkOption.NOFOLLOW_LINKS)) {
            while (data.hasRemaining() && channel.read(data) != -1) { }
        }
        if (!data.hasRemaining()) throw new IOException("目录锁登记大小超过限制");
        data.flip();
        final String text;
        try {
            text = StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT).decode(data).toString();
        } catch (CharacterCodingException invalid) {
            throw new IOException("目录锁登记编码无效", invalid);
        }
        if (!text.startsWith(RECORD_VERSION)) throw new IOException("目录锁登记版本无效");
        String value = text.substring(RECORD_VERSION.length());
        if (value.isBlank() || value.indexOf('\n') >= 0 || value.indexOf('\r') >= 0 || value.indexOf(0) >= 0) {
            throw new IOException("目录锁登记内容无效");
        }
        Path registered = Path.of(value);
        if (!registered.isAbsolute() || !registered.normalize().equals(registered)
                || !expectedIdentity.equals(identity(registered))) {
            throw new IOException("目录锁登记身份不符");
        }
        return registered;
    }

    private static boolean isHeld(Path lockFile) throws IOException {
        try (FileChannel channel = FileChannel.open(lockFile, StandardOpenOption.WRITE, LinkOption.NOFOLLOW_LINKS)) {
            WorkspaceLockDirectory.requireFile(lockFile);
            try {
                FileLock probe = channel.tryLock();
                if (probe == null) return true;
                try (probe) { return false; }
            } catch (OverlappingFileLockException heldInThisJvm) {
                return true;
            }
        }
    }

    private static void publishRecord(Path directory, Path root, String identity) throws IOException {
        String value = root.toString();
        byte[] data = (RECORD_VERSION + value).getBytes(StandardCharsets.UTF_8);
        if (data.length > MAX_RECORD_BYTES || value.indexOf('\n') >= 0 || value.indexOf('\r') >= 0) {
            throw new IOException("执行目录不满足锁登记限制");
        }
        Path record = directory.resolve(RECORD_PREFIX + identity + RECORD_SUFFIX);
        Path temporary = directory.resolve("physical-pending-" + UUID.randomUUID() + ".tmp");
        WorkspaceLockDirectory.prepareFile(temporary);
        try {
            try (FileChannel channel = FileChannel.open(temporary, StandardOpenOption.WRITE, LinkOption.NOFOLLOW_LINKS)) {
                ByteBuffer buffer = ByteBuffer.wrap(data);
                while (buffer.hasRemaining()) channel.write(buffer);
                channel.force(true);
            }
            WorkspaceLockDirectory.requireFile(temporary);
            WorkspaceLockDirectory.requireParents(directory);
            if (Files.exists(record, LinkOption.NOFOLLOW_LINKS)) {
                throw new IOException("目录锁登记意外存在");
            }
            try {
                Files.move(temporary, record, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException unavailable) {
                throw new IOException("文件系统不支持原子目录锁登记", unavailable);
            }
            WorkspaceLockDirectory.requireFile(record);
        } finally {
            if (Files.exists(temporary, LinkOption.NOFOLLOW_LINKS)) {
                WorkspaceLockDirectory.requireFile(temporary);
                Files.delete(temporary);
            }
        }
    }

    private static String identity(Path root) {
        String value = root.toString();
        if (System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win")) {
            value = value.toLowerCase(Locale.ROOT);
        }
        return CanonicalJson.sha256(value.getBytes(StandardCharsets.UTF_8));
    }

    private static boolean overlaps(Path first, Path second) {
        return first.startsWith(second) || second.startsWith(first);
    }

    private static IOException conflict() {
        return new IOException("该目录已有执行或终端，请先结束当前操作");
    }

    @Override public synchronized void close() throws IOException {
        if (closed) return;
        closed = true;
        IOException failure = null;
        try { held.close(); } catch (IOException closeFailure) { failure = closeFailure; }
        try { legacyHeld.close(); } catch (IOException closeFailure) {
            if (failure == null) failure = closeFailure; else failure.addSuppressed(closeFailure);
        } finally {
            synchronized (ACTIVE) { REGISTERED.remove(root); ACTIVE.remove(root); }
        }
        if (failure != null) throw new IOException("目录执行锁释放失败", failure);
        // 不在关闭时争抢注册锁；登记由下次持注册锁并确认生命周期锁空闲者清理。
        // 永不删除生命周期锁文件，避免旧进程继续持有已unlink的锁inode。
    }
}
