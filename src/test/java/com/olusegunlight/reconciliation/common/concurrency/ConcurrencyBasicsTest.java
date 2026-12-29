package com.olusegunlight.reconciliation.common.concurrency;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ConcurrencyBasicsTest {

    @Test
    void tenThousandVirtualThreadsCanWaitAtTheSameTime() {
        long started = System.nanoTime();

        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            IntStream.range(0, 10_000).forEach(i -> executor.submit(() -> {
                Thread.sleep(Duration.ofSeconds(1));
                return i;
            }));
        }

        assertThat(Duration.ofNanos(System.nanoTime() - started)).isLessThan(Duration.ofSeconds(5));
    }

    @Test
    void independentWaitsOverlapInsteadOfAddingUp() {
        long started = System.nanoTime();

        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            CompletableFuture<Long> bank = CompletableFuture.supplyAsync(() -> slowly(500, 70_000L), executor);
            CompletableFuture<Long> ledger = CompletableFuture.supplyAsync(() -> slowly(500, 50_000L), executor);
            CompletableFuture<Long> fees = CompletableFuture.supplyAsync(() -> slowly(500, 5_000L), executor);

            long difference = bank.thenCombine(ledger, (b, l) -> b - l)
                    .thenCombine(fees, (gap, fee) -> gap - fee)
                    .join();

            assertThat(difference).isEqualTo(15_000L);
        }

        assertThat(Duration.ofNanos(System.nanoTime() - started)).isLessThan(Duration.ofMillis(1_200));
    }

    @Test
    void aFailureInsideAFutureArrivesWrappedInACompletionException() {
        CompletableFuture<Long> failing = CompletableFuture.supplyAsync(() -> {
            throw new IllegalStateException("bank API is down");
        });

        assertThatThrownBy(failing::join)
                .isInstanceOf(CompletionException.class)
                .hasCauseInstanceOf(IllegalStateException.class)
                .hasRootCauseMessage("bank API is down");
    }

    private static long slowly(long millis, long result) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
        return result;
    }
}
