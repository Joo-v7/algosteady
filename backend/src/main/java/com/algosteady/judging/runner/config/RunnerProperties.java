package com.algosteady.judging.runner.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.Map;

/**
 * 실행 이미지 및 시간·출력·자원 제한 설정
 *
 * @author Joo
 * @since 2026.10
 */
@ConfigurationProperties("algosteady.runner")
public record RunnerProperties(
        Map<String, String> images,
        Duration preparationTimeout,
        Duration testTimeout,
        Duration dockerTimeout,
        int outputLimitBytes,
        double cpus,
        String memory,
        int pidsLimit,
        int workerCount,
        int queueCapacity,
        Duration executionWaitTimeout
) {
    public RunnerProperties {
        images = Map.copyOf(images);

        boolean invalidTimeout = preparationTimeout == null || !preparationTimeout.isPositive()
                || testTimeout == null || !testTimeout.isPositive()
                || dockerTimeout == null || !dockerTimeout.isPositive()
                || executionWaitTimeout == null || !executionWaitTimeout.isPositive();
        boolean invalidPool = workerCount <= 0 || queueCapacity <= 0;
        boolean invalidResources = outputLimitBytes <= 0 || !Double.isFinite(cpus) || cpus <= 0
                || memory == null || memory.isBlank() || pidsLimit <= 0;

        if (invalidTimeout || invalidPool || invalidResources) {
            throw new IllegalArgumentException("실행 제한 설정은 양수 값이어야 합니다.");
        }
    }
}
