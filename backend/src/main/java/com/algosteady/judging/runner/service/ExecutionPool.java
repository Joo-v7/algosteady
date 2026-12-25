package com.algosteady.judging.runner.service;

import com.algosteady.judging.runner.config.RunnerProperties;
import com.algosteady.judging.runner.model.ExecutionResult;
import jakarta.annotation.PreDestroy;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * 예제와 제출이 공유하는 FIFO 대기열과 고정 크기 작업자 풀
 *
 * @author Joo
 * @since 2026.12
 */
@Component
public class ExecutionPool {

    private final ThreadPoolExecutor workers;
    private final long waitNanos;

    public ExecutionPool(RunnerProperties properties) {
        int count = properties.workerCount();
        workers = new ThreadPoolExecutor(count, count, 0, TimeUnit.MILLISECONDS,
                new ArrayBlockingQueue<>(properties.queueCapacity()),
                Thread.ofPlatform().name("algosteady-worker-", 1).factory());
        waitNanos = properties.executionWaitTimeout().toNanos();
    }

    /**
     * 큐가 가득 차면 호출 스레드에서 실행하지 않고 접수 거부
     * @param task 채점부터 결과 저장까지 수행할 작업
     */
    public void submitGrading(Runnable task) {
        workers.execute(task);
    }

    /**
     * 예제의 시작 대기 시간만 제한하고 이미 시작한 실행은 별도 Docker 제한 적용
     * @param execution 예제 한 건을 처리하는 작업
     * @return 작업자가 실행한 결과
     */
    public ExecutionResult runExample(Callable<ExecutionResult> execution) throws IOException, InterruptedException, TimeoutException {
        long queuedAt = System.nanoTime();
        CountDownLatch started = new CountDownLatch(1);

        // 대기 시간이 지난 직후 작업자가 가져간 예제도 Docker 실행 전에 중단
        FutureTask<ExecutionResult> task = new FutureTask<>(() -> {
            started.countDown();
            if (System.nanoTime() - queuedAt >= waitNanos) {
                throw new TimeoutException();
            }
            return execution.call();
        });
        workers.execute(task);

        try {
            // 아직 큐에 남아 있으면 제거하고, 이미 시작했다면 실행 결과를 기다림
            if (!started.await(waitNanos, TimeUnit.NANOSECONDS) && workers.remove(task)) {
                throw new TimeoutException();
            }
            return task.get();
        } catch (InterruptedException exception) {
            workers.remove(task);
            throw exception;
        } catch (ExecutionException exception) {
            if (exception.getCause() instanceof TimeoutException timeout) {
                throw timeout;
            }
            if (exception.getCause() instanceof IOException failure) {
                throw failure;
            }
            throw new IOException("예제 실행 중 작업자 오류", exception.getCause());
        }
    }

    /** 실행 중인 컨테이너 정리를 기다린 뒤 남은 작업 중단 */
    @PreDestroy
    public void stop() {
        workers.shutdown();
        try {
            if (workers.awaitTermination(30, TimeUnit.SECONDS)) {
                return;
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }

        for (Runnable task : workers.shutdownNow()) {
            if (task instanceof FutureTask<?> pending) {
                pending.cancel(false);
            }
        }
    }
}
