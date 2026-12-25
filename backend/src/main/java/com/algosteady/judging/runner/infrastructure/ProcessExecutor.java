package com.algosteady.judging.runner.infrastructure;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 외부 명령 실행 및 시간·출력 제한 관리
 *
 * @author Joo
 * @since 2026.10
 */
@Component
public class ProcessExecutor {

    /**
     * 외부 명령 실행 및 제한 도달 시 지정된 종료 처리
     * @param command 실행할 명령과 인자 목록
     * @param input 표준 입력으로 사용할 파일 경로, 없으면 null
     * @param timeout 명령 응답 제한 시간
     * @param outputLimitBytes 표준 출력과 오류 출력의 합산 수집 제한
     * @param onLimit 제한 도달 시 실행을 종료하는 처리
     * @return 외부 명령의 상태·종료 코드·표준 출력·오류 출력
     */
    public Result execute(List<String> command, Path input, Duration timeout, int outputLimitBytes, TerminationAction onLimit) throws IOException, InterruptedException {
        ProcessBuilder processBuilder = new ProcessBuilder(command);
        if (input != null) {
            processBuilder.redirectInput(input.toFile());
        }

        // 한쪽 버퍼가 차서 프로세스가 멈추지 않도록 두 스트림을 동시에 수집
        Process process = processBuilder.start();
        OutputCollector outputCollector = new OutputCollector(outputLimitBytes);
        Thread stdoutThread = Thread.ofVirtual().start(() -> outputCollector.read(process.getInputStream(), outputCollector.stdout));
        Thread stderrThread = Thread.ofVirtual().start(() -> outputCollector.read(process.getErrorStream(), outputCollector.stderr));

        Status status = Status.COMPLETED;
        boolean terminationRequested = false;
        long startedAt = System.nanoTime();
        long timeoutNanos = timeout.toNanos();

        try {
            if (input == null) {
                process.getOutputStream().close();
            }

            // 출력 초과로 종료를 요청했다면 시간 초과 시 같은 요청을 반복하지 않음
            while (!process.waitFor(20, TimeUnit.MILLISECONDS)) {
                if (outputCollector.exceeded && !terminationRequested) {
                    onLimit.terminate();
                    terminationRequested = true;
                }

                if (System.nanoTime() - startedAt >= timeoutNanos) {
                    status = Status.RESPONSE_TIMEOUT;

                    if (!terminationRequested) {
                        onLimit.terminate();
                    }
                    process.destroyForcibly();
                    break;
                }
            }

            if (!process.waitFor(timeoutNanos, TimeUnit.NANOSECONDS)) {
                throw new IOException("호스트 명령이 종료되지 않았습니다.");
            }

            // 프로세스 종료 후 버퍼에 남은 출력까지 확인
            boolean stdoutFinished = stdoutThread.join(timeout);
            boolean stderrFinished = stderrThread.join(timeout);
            if (!stdoutFinished || !stderrFinished) {
                throw new IOException("명령 출력 수집이 종료되지 않았습니다.");
            }

            if (outputCollector.readFailure != null) {
                throw outputCollector.readFailure;
            }

            if (status != Status.RESPONSE_TIMEOUT && outputCollector.exceeded) {
                status = Status.OUTPUT_LIMIT_EXCEEDED;
            }

            return new Result(status, process.exitValue(), outputCollector.text(outputCollector.stdout), outputCollector.text(outputCollector.stderr));
        } finally {
            if (process.isAlive()) {
                process.destroyForcibly();
            }
            process.getOutputStream().close();
            process.getInputStream().close();
            process.getErrorStream().close();
        }
    }

    /**
     * 외부 명령 완료 및 제한 상태
     */
    public enum Status {
        COMPLETED,
        OUTPUT_LIMIT_EXCEEDED,
        RESPONSE_TIMEOUT
    }

    /**
     * 외부 명령 상태·종료 코드·출력
     */
    public record Result(
            Status status,
            int exitCode,
            String stdout,
            String stderr
    ) {
        /**
         * 제한 없이 종료 코드 0으로 완료되었는지 확인
         * @return 제한 없이 종료 코드 0으로 완료했으면 true
         */
        public boolean succeeded() {
            return status == Status.COMPLETED && exitCode == 0;
        }

        /**
         * 명령 실패 원인 반환
         * @return 실패 상태에 따른 진단 메시지
         */
        public String diagnostic() {
            return switch (status) {
                case RESPONSE_TIMEOUT -> "호스트 명령 응답 시간 초과";
                case OUTPUT_LIMIT_EXCEEDED -> "명령 출력 제한 초과";
                case COMPLETED -> stdout + stderr;
            };
        }
    }

    /**
     * 실행 제한 도달 시 종료 처리
     */
    @FunctionalInterface
    public interface TerminationAction {
        /**
         * 실행 프로세스 종료
         */
        void terminate() throws IOException, InterruptedException;
    }

    /**
     * 출력 제한을 적용한 프로세스 스트림 수집
     */
    @RequiredArgsConstructor(access = AccessLevel.PRIVATE)
    private static class OutputCollector {
        private final ByteArrayOutputStream stdout = new ByteArrayOutputStream();

        private final ByteArrayOutputStream stderr = new ByteArrayOutputStream();

        private final int outputLimitBytes;

        private int capturedBytes;

        private volatile boolean exceeded;

        private volatile IOException readFailure;

        /**
         * 공유 출력 한도 내에서 프로세스 스트림 수집
         * @param stream 읽을 프로세스 출력 스트림
         * @param destination 수집한 바이트를 저장할 버퍼
         */
        private void read(InputStream stream, ByteArrayOutputStream destination) {
            try (stream) {
                byte[] buffer = new byte[8192];
                int count;
                while ((count = stream.read(buffer)) != -1) {
                    // 표준 출력과 오류 출력이 하나의 바이트 한도를 공유
                    synchronized (this) {
                        int accepted = Math.min(count, outputLimitBytes - capturedBytes);
                        destination.write(buffer, 0, accepted);
                        capturedBytes += accepted;

                        if (accepted < count) {
                            exceeded = true;
                        }
                    }
                }
            } catch (IOException exception) {
                readFailure = exception;
            }
        }

        /**
         * 수집한 출력을 저장 가능한 UTF-8 문자열로 변환
         * @param stream 출력 바이트를 저장한 버퍼
         * @return 디코딩한 출력 문자열
         */
        private String text(ByteArrayOutputStream stream) throws IOException {
            // 잘못된 바이트를 조용히 지우면 오답이 정답과 같아질 수 있어 한 바이트로 대체
            String output = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPLACE)
                    .replaceWith("?")
                    .decode(ByteBuffer.wrap(stream.toByteArray())).toString();

            // PostgreSQL의 text와 jsonb에는 널 문자를 저장할 수 없음
            return output.replace('\0', '?');
        }
    }
}
