package io.github.filesystemwatcher;

import static io.github.filesystemwatcher.FilesystemEventType.CREATED;
import static org.junit.jupiter.api.Assumptions.assumeFalse;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import io.github.filesystemwatcher.utilities.AwaitilityUtils;
import io.github.filesystemwatcher.utilities.FilesystemUtils;
import java.io.UncheckedIOException;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermission;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.assertj.core.api.Assertions;
import org.awaitility.Awaitility;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class MonitorLifecycleTest {

    @Test
    void shouldWatchAgainAfterRestart(@TempDir Path directory) {
        // given
        List<FilesystemEvent> receivedEvents = Collections.synchronizedList(new ArrayList<>());
        FilesystemNotifier monitor = FilesystemMonitor.builder()
                .watchedPath(directory)
                .watchedConsumer(receivedEvents::add)
                .build();
        monitor.startWatching();
        monitor.stopWatching();

        // when
        monitor.startWatching();
        try {
            Path file = FilesystemUtils.createFile(directory, "file.txt");

            // then
            AwaitilityUtils.awaitForElement(receivedEvents, FilesystemEvent.of(file, CREATED));
        } finally {
            monitor.stopWatching();
        }
    }

    @Test
    void shouldAllowStopBeforeStart(@TempDir Path directory) {
        FilesystemNotifier monitor = FilesystemMonitor.builder()
                .watchedPath(directory)
                .watchedConsumer(event -> {})
                .build();

        Assertions.assertThatCode(monitor::stopWatching).doesNotThrowAnyException();
    }

    @Test
    void shouldLeaveNoThreadsBehindWhenWatchedPathIsMissing(@TempDir Path directory) {
        // given
        Set<Thread> threadsBefore = watcherThreads();
        FilesystemNotifier monitor = FilesystemMonitor.builder()
                .watchedPath(directory.resolve("missing"))
                .watchedConsumer(event -> {})
                .build();

        // when
        Assertions.assertThatThrownBy(monitor::startWatching).isInstanceOf(IllegalStateException.class);

        // then
        awaitNoNewWatcherThreads(threadsBefore);
    }

    @Test
    void shouldLeaveNoThreadsBehindWhenInitialScanFails(@TempDir Path directory) {
        // given
        assumeTrue(FileSystems.getDefault().supportedFileAttributeViews().contains("posix"), "needs POSIX permissions");
        Path unreadable = FilesystemUtils.createDirectory(directory, "unreadable");
        FilesystemUtils.setPosixFilePermissions(unreadable, EnumSet.noneOf(PosixFilePermission.class));
        try {
            assumeFalse(Files.isReadable(unreadable), "needs a user that cannot read the directory (not root)");
            Set<Thread> threadsBefore = watcherThreads();
            FilesystemNotifier monitor = FilesystemMonitor.builder()
                    .watchedPath(directory)
                    .watchedConstraints(FilesystemConstraints.DEFAULT.withRecursive(true))
                    .watchedConsumer(event -> {})
                    .build();

            // when
            Assertions.assertThatThrownBy(monitor::startWatching).isInstanceOf(UncheckedIOException.class);

            // then
            awaitNoNewWatcherThreads(threadsBefore);
        } finally {
            FilesystemUtils.setPosixFilePermissions(unreadable, EnumSet.allOf(PosixFilePermission.class));
        }
    }

    private static void awaitNoNewWatcherThreads(Set<Thread> threadsBefore) {
        Awaitility.await()
                .atMost(Duration.ofSeconds(10))
                .until(() -> watcherThreads().stream().noneMatch(thread -> !threadsBefore.contains(thread)));
    }

    private static Set<Thread> watcherThreads() {
        return Thread.getAllStackTraces().keySet().stream()
                .filter(Thread::isAlive)
                .filter(thread -> thread.getName().startsWith("FilesystemMonitor")
                        || thread.getName().startsWith("FileSystemWatch"))
                .collect(Collectors.toSet());
    }
}
