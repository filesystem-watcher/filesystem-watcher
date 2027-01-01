package io.github.filesystemwatcher;

import java.nio.file.Path;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FilesystemWatcherLifecycleTest {

    private FilesystemWatcher watcher(Path path, ExecutorService producers, ExecutorService consumers) {
        return FilesystemWatcher.builder()
                .watchedPath(path)
                .watchedConsumer(event -> {})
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
            Assertions.assertThatThrownBy(watcher::startWatching).isInstanceOf(RejectedExecutionException.class);
            Assertions.assertThat(consumers.isShutdown()).isTrue();
            Assertions.assertThat(consumers.awaitTermination(5, TimeUnit.SECONDS))
                    .isTrue();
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
            Assertions.assertThatThrownBy(watcher::startWatching).isInstanceOf(IllegalStateException.class);
            Assertions.assertThat(producers.isShutdown()).isTrue();
            Assertions.assertThat(consumers.isShutdown()).isTrue();
        } finally {
            watcher.stopWatching();
        }
    }
}
