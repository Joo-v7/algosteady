package com.algosteady.judging.runner.language;

import lombok.Getter;

import java.util.List;

/**
 * 언어별 파일명 및 컴파일·실행 명령
 *
 * @author Joo
 * @since 2026.10
 */
@Getter
public enum LanguageSpec {

    C("c", "submission.c", "harness.c",
            List.of("gcc", "-std=c17", "-Wall", "-Wextra", "/input/harness.c", "-o", "/work/program"),
            List.of("/work/program")),
    PYTHON("python", "submission.py", "harness.py",
            List.of("python3", "-I", "-c", "import py_compile; py_compile.compile('/input/submission.py', cfile='/work/submission.pyc', doraise=True); py_compile.compile('/input/harness.py', cfile='/work/harness.pyc', doraise=True)"),
            List.of("python3", "-I", "-B", "/input/harness.py"));

    private final String id;

    private final String submissionFilename;

    private final String harnessFilename;

    private final List<String> preparationCommand;

    private final List<String> executionCommand;

    LanguageSpec(String id, String submissionFilename, String harnessFilename, List<String> preparationCommand, List<String> executionCommand) {
        this.id = id;
        this.submissionFilename = submissionFilename;
        this.harnessFilename = harnessFilename;
        this.preparationCommand = List.copyOf(preparationCommand);
        this.executionCommand = List.copyOf(executionCommand);
    }

    /**
     * 언어 코드에 대응하는 실행 규격 조회
     * @param id 콘텐츠와 작업에 저장된 언어 코드
     * @return 해당 언어의 파일명과 준비·실행 명령
     */
    public static LanguageSpec fromId(String id) {
        for (LanguageSpec language : values()) {
            if (language.id.equals(id)) {
                return language;
            }
        }
        throw new IllegalArgumentException("지원하지 않는 언어입니다: " + id);
    }

}
