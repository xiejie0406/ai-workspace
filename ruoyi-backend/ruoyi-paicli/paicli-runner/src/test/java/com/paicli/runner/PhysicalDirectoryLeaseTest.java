package com.paicli.runner;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

@Timeout(45)
class PhysicalDirectoryLeaseTest {
    @TempDir(factory = RunnerPrivateTempDirFactory.class) Path temporary;

    private Path directory(String name) throws IOException {
        return RunnerPrivateDirectory.createDirectories(temporary.resolve(name));
    }

    @Test void sameJvmRejectsParentChildButAllowsSiblingAndReleasesOnClose() throws Exception {
        Path root = directory("project"), child = directory("project/child");
        Path sibling = directory("other"), home = directory("locks-home");
        try (var first = PhysicalDirectoryLease.acquire(root, home)) {
            assertThrows(IOException.class, () -> PhysicalDirectoryLease.acquire(root, home));
            assertThrows(IOException.class, () -> PhysicalDirectoryLease.acquire(child, home));
            try (var separate = PhysicalDirectoryLease.acquire(sibling, home)) {
                assertNotNull(separate);
            }
        }
        try (var next = PhysicalDirectoryLease.acquire(child, home)) {
            assertNotNull(next);
        }
    }

    @Test void differentJvmRejectsBothParentChildDirections() throws Exception {
        Path root = directory("project"), child = directory("project/child"), home = directory("locks-home");
        for (Path held : new Path[]{root, child}) {
            try (Child childProcess = startChild("physical", held, home)) {
                Path requested = held.equals(root) ? child : root;
                IOException failure = assertThrows(IOException.class,
                        () -> PhysicalDirectoryLease.acquire(requested, home));
                assertFalse(failure.getMessage().contains(root.toString()));
                assertTrue(childProcess.process.isAlive());
            }
            try (var next = PhysicalDirectoryLease.acquire(root, home)) {
                assertNotNull(next);
            }
        }
    }

    @Test void scanningActiveSiblingDoesNotReleaseItsProcessLock() throws Exception {
        Path first = directory("first"), nested = directory("first/child");
        Path second = directory("second"), home = directory("locks-home");
        try (var firstHeld = PhysicalDirectoryLease.acquire(first, home)) {
            try (var sibling = PhysicalDirectoryLease.acquire(second, home)) {
                assertNotNull(sibling);
            }
            try (Child contender = startChildExpectingReject(nested, home)) {
                assertEquals(2, contender.process.exitValue());
            }
        }
    }

    @Test void crashedOwnerLeavesOnlyStaleMetadataAndCanBeReacquired() throws Exception {
        Path root = directory("project"), child = directory("project/child"), home = directory("locks-home");
        try (Child owner = startChild("physical", root, home)) {
            owner.process.destroyForcibly();
            assertTrue(owner.process.waitFor(5, TimeUnit.SECONDS));
        }
        Path locks = WorkspaceLockDirectory.prepare(home);
        String identity = new ResourceFingerprint(root).rootFingerprint();
        assertTrue(Files.exists(locks.resolve("physical-" + identity + ".root")));
        try (var acquired = PhysicalDirectoryLease.acquire(child, home)) {
            assertFalse(Files.exists(locks.resolve("physical-" + identity + ".root")));
            assertTrue(Files.exists(locks.resolve(identity + ".lock")), "旧生命周期锁文件不可删除");
        }
    }

    @Test void registrationContentionFailsBoundedlyAndReleasesReservation() throws Exception {
        Path root = directory("project"), home = directory("locks-home");
        try (Child registration = startChild("registry", root, home)) {
            assertTimeout(Duration.ofSeconds(2),
                    () -> assertThrows(IOException.class, () -> PhysicalDirectoryLease.acquire(root, home)));
            assertTrue(registration.process.isAlive());
        }
        try (var acquired = PhysicalDirectoryLease.acquire(root, home)) {
            assertNotNull(acquired);
        }
    }

    @Test void exactRootStillConflictsWithLegacyProcessLock() throws Exception {
        Path root = directory("project"), home = directory("locks-home");
        try (Child legacy = startChild("legacy", root, home)) {
            assertThrows(IOException.class, () -> PhysicalDirectoryLease.acquire(root, home));
            assertTrue(legacy.process.isAlive());
        }
        try (var acquired = PhysicalDirectoryLease.acquire(root, home)) {
            assertNotNull(acquired);
        }
    }

    @Test void malformedMetadataFailsClosedWithoutDeletingItOrLeakingPath() throws Exception {
        Path root = directory("project"), home = directory("locks-home");
        Path locks = WorkspaceLockDirectory.prepare(home);
        String identity = new ResourceFingerprint(root).rootFingerprint();
        Path invalid = locks.resolve("physical-" + identity + ".root");
        WorkspaceLockDirectory.prepareFile(invalid);
        Files.writeString(invalid, "v1\nrelative-path", StandardCharsets.UTF_8);
        byte[] original = Files.readAllBytes(invalid);
        IOException failure = assertThrows(IOException.class, () -> PhysicalDirectoryLease.acquire(root, home));
        assertFalse(failure.getMessage().contains(root.toString()));
        assertArrayEquals(original, Files.readAllBytes(invalid));
        Files.delete(invalid); // 只移除本测试创建的已知夹具。
        try (var acquired = PhysicalDirectoryLease.acquire(root, home)) {
            assertNotNull(acquired);
        }
    }

    @Test void oversizedMetadataIsRejectedBeforeReadingItsBody() throws Exception {
        Path root = directory("project"), home = directory("locks-home");
        Path locks = WorkspaceLockDirectory.prepare(home);
        String identity = new ResourceFingerprint(root).rootFingerprint();
        Path invalid = locks.resolve("physical-" + identity + ".root");
        WorkspaceLockDirectory.prepareFile(invalid);
        Files.write(invalid, new byte[65 * 1024]);
        assertThrows(IOException.class, () -> PhysicalDirectoryLease.acquire(root, home));
        assertEquals(65 * 1024, Files.size(invalid));
    }

    private Child startChild(String mode, Path root, Path home) throws Exception {
        Child child = launch(mode, root, home);
        try {
            child.await("HELD", true);
            return child;
        } catch (Throwable failure) {
            child.close();
            throw failure;
        }
    }

    private Child startChildExpectingReject(Path root, Path home) throws Exception {
        Child child = launch("physical", root, home);
        try {
            child.await("REJECTED", false);
            assertTrue(child.process.waitFor(5, TimeUnit.SECONDS));
            return child;
        } catch (Throwable failure) {
            child.close();
            throw failure;
        }
    }

    private Child launch(String mode, Path root, Path home) throws IOException {
        Path javaExecutable = Path.of(System.getProperty("java.home"), "bin",
                System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win") ? "java.exe" : "java");
        String classpath = System.getProperty("surefire.test.class.path", System.getProperty("java.class.path"));
        Path output = temporary.resolve("child-" + java.util.UUID.randomUUID() + ".log");
        Process process = new ProcessBuilder(javaExecutable.toString(), "-cp", classpath, LeaseChild.class.getName(),
                mode, root.toString(), home.toString()).redirectErrorStream(true).redirectOutput(output.toFile()).start();
        return new Child(process, output);
    }

    private static final class Child implements AutoCloseable {
        private final Process process;
        private final Path output;
        Child(Process process, Path output) { this.process = process; this.output = output; }
        void await(String expected, boolean alive) throws Exception {
            long until = System.nanoTime() + TimeUnit.SECONDS.toNanos(8);
            do {
                String value = Files.exists(output) ? Files.readString(output) : "";
                if (value.contains(expected)) {
                    if (alive) assertTrue(process.isAlive(), "helper exited unexpectedly");
                    return;
                }
                if (!process.isAlive()) {
                    value = Files.exists(output) ? Files.readString(output) : "";
                    if (value.contains(expected) && !alive) return;
                    fail("helper exited before " + expected + ": " + value);
                }
                Thread.sleep(20);
            } while (System.nanoTime() < until);
            fail("helper did not become ready in time");
        }
        @Override public void close() throws Exception {
            if (process.isAlive()) {
                try { process.getOutputStream().write('\n'); process.getOutputStream().flush(); }
                catch (IOException ignored) { }
                if (!process.waitFor(3, TimeUnit.SECONDS)) {
                    process.destroyForcibly();
                    assertTrue(process.waitFor(5, TimeUnit.SECONDS));
                }
            }
        }
    }

    /** 只持有测试目录的锁；不启动模型、数据库或业务命令。 */
    public static final class LeaseChild {
        public static void main(String[] args) throws Exception {
            Path root = Path.of(args[1]), home = Path.of(args[2]);
            try (AutoCloseable lease = switch (args[0]) {
                case "registry" -> WorkspaceLockDirectory.acquire(
                        WorkspaceLockDirectory.prepare(home), PhysicalDirectoryLease.REGISTRY_LOCK);
                case "legacy" -> WorkspaceLockDirectory.acquire(WorkspaceLockDirectory.prepare(home),
                        new ResourceFingerprint(root).rootFingerprint() + ".lock");
                default -> PhysicalDirectoryLease.acquire(root, home);
            }) {
                System.out.println("HELD");
                System.out.flush();
                System.in.read();
            } catch (IOException rejected) {
                System.out.println("REJECTED");
                System.exit(2);
            }
        }
    }
}
