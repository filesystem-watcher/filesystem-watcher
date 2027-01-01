package io.github.filesystemwatcher;

import io.github.filesystemwatcher.threads.FilesystemMonitorThreadFactory;
import io.github.filesystemwatcher.threads.LoggingExecutorService;
import lombok.Builder;
import lombok.extern.slf4j.Slf4j;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

@Slf4j
@Builder
public class FilesystemMonitor implements FilesystemNotifier {

    private final Path watchedPath;
    private final Consumer<FilesystemEvent> watchedConsumer;
    @Builder.Default
    private final FilesystemConstraints watchedConstraints = FilesystemConstraints.DEFAULT;

    private final AtomicReference<Watching> watching = new AtomicReference<>();

    @Override
    public void startWatching() {
        Watching started = new Watching();
        Watching previous = watching.getAndSet(started);
        if (previous != null) {
            previous.stop();
        }
        try {
            started.start();
        } catch (RuntimeException startFailure) {
            watching.compareAndSet(started, null);
            stopAfterFailedStart(started, startFailure);
            throw startFailure;
        }
    }

    private static void stopAfterFailedStart(Watching started, RuntimeException startFailure) {
        try {
            started.stop();
        } catch (RuntimeException stopFailure) {
            startFailure.addSuppressed(stopFailure);
        }
    }

    @Override
    public void stopWatching() {
        Watching stopped = watching.getAndSet(null);
        if (stopped != null) {
            stopped.stop();
        }
    }

    private class Watching {

        private final BlockingQueue<FilesystemEvent> queue = new ArrayBlockingQueue<>(100000);
        private final ExecutorService producersExecutor = createExecutor("Producers");
        private final ExecutorService consumersExecutor = createExecutor("Consumers");

        private final FilesystemWatcher watcher = FilesystemWatcher.builder()
                .watchedPath(watchedPath)
                .watchedConstraints(watchedConstraints)
                .watchedConsumer(watchedConsumer)
                .producersExecutor(producersExecutor)
                .consumersExecutor(consumersExecutor)
                .blockingQueue(queue)
                .build();

        private final FilesystemNotifier reader = FilesystemReader.builder()
                .watchedPath(watchedPath)
                .watchedConstraints(watchedConstraints.withoutFilters())
                .watchedConsumer(this::consumeEvent)
                .build();

        void start() {
            watcher.startWatching();
            reader.startWatching();
        }

        void stop() {
            reader.stopWatching();
            watcher.stopWatching();
        }

        private ExecutorService createExecutor(String role) {
            return new LoggingExecutorService(Executors.newSingleThreadExecutor(
                    new FilesystemMonitorThreadFactory(FilesystemMonitor.class.getSimpleName() + role)
            ));
        }

        private void consumeEvent(FilesystemEvent event) {
            Path path = event.getPath();
            if (watchedConstraints.isRecursive() && Files.isDirectory(path)) {
                try {
                    watcher.startWatching(path);
                } catch (RuntimeException e) {
                    log.error("Failed to watch directory: {}", path, e);
                }
            }

            try {
                queue.put(event);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }
}
