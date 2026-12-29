package io.github.filesystemwatcher;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FilesystemWatcherLifecycleTest {

    private FilesystemWatcher watcher(Path path, ExecutorService producers, ExecutorService consumers) {
        return FilesystemWatcher.builder()
                .watchedPath(path)
                .watchedConsumer(event -> { })
                .watchedConstraints(FilesystemConstraints.DEFAULT)
                .blockingQueue(new LinkedBlockingQueue<>())
                .producersExecutor(producers)
                .consumersExecutor(consumers)
                .build();
    }

    @Test
    void stopsConsumerIfProducerSubmissionFails(@TempDir Path directory) throws InterruptedException {
        ExecutorService producers = Executors.newSingleThreadExecutor();
        ExecutorService consumers = Executors.newSingleThreadExecutor();
        FilesystemWatcher watcher = watcher(directory, producers, consumers);
        producers.shutdown();
        try {
            assertThrows(RejectedExecutionException.class, watcher::startWatching);
            assertTrue(consumers.isShutdown());
            assertTrue(consumers.awaitTermination(5, TimeUnit.SECONDS));
        } finally {
            watcher.stopWatching();
        }
    }

    @Test
    void shutsDownBothExecutorsIfRegistrationFails(@TempDir Path directory) {
        ExecutorService producers = Executors.newSingleThreadExecutor();
        ExecutorService consumers = Executors.newSingleThreadExecutor();
        FilesystemWatcher watcher = watcher(directory.resolve("missing"), producers, consumers);
        try {
            assertThrows(IllegalStateException.class, watcher::startWatching);
            assertTrue(producers.isShutdown());
            assertTrue(consumers.isShutdown());
        } finally {
            watcher.stopWatching();
        }
    }
}
