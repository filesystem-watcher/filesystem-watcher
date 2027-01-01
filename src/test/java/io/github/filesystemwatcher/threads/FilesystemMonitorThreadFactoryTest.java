package io.github.filesystemwatcher.threads;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;

class FilesystemMonitorThreadFactoryTest {

    @Test
    void shouldGiveEveryThreadAUniqueNameWhenCalledConcurrently() throws InterruptedException {
        // given
        FilesystemMonitorThreadFactory factory = new FilesystemMonitorThreadFactory("Test");
        Set<String> names = ConcurrentHashMap.newKeySet();
        int threads = 10_000;
        CountDownLatch created = new CountDownLatch(threads);
        ExecutorService executor = Executors.newFixedThreadPool(8);

        // when
        for (int i = 0; i < threads; i++) {
            executor.execute(() -> {
                names.add(factory.newThread(() -> {}).getName());
                created.countDown();
            });
        }
        created.await();
        executor.shutdown();

        // then
        Assertions.assertThat(names).hasSize(threads);
    }
}
