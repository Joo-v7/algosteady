package com.algosteady.support;

import lombok.NoArgsConstructor;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.params.provider.Arguments;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

/**
 * 콘텐츠 파일 기반 공통 테스트 대상 조회
 *
 * @author Joo
 * @since 2026.10
 */
@NoArgsConstructor
public final class ExerciseContentSource {

    /**
     * 콘텐츠 메타데이터를 확인하고 경로 순서대로 조회
     * @return ID와 버전이 유효한 콘텐츠 리소스 목록
     */
    public static List<Resource> contents() throws IOException {
        Resource[] resources = new PathMatchingResourcePatternResolver().getResources("classpath*:content/*/exercise.json");
        Assertions.assertTrue(resources.length > 0, "테스트할 과제 콘텐츠가 없습니다.");
        JsonMapper jsonMapper = JsonMapper.builder().build();
        Set<List<String>> versions = new HashSet<>();

        for (Resource resource : resources) {
            JsonNode content = jsonMapper.readTree(resource.getContentAsString(StandardCharsets.UTF_8));
            for (String field : List.of("id", "version")) {
                Assertions.assertTrue(content.path(field).isString() && !content.path(field).asString().isBlank(), resource.getDescription() + ": " + field);
            }
            Assertions.assertTrue(versions.add(List.of(content.path("id").asString(), content.path("version").asString())), "중복된 콘텐츠 ID·버전: " + resource.getDescription());
        }

        return Arrays.stream(resources)
                .sorted(Comparator.comparing(Resource::getDescription))
                .toList();
    }

    /**
     * API 테스트에 사용할 과제 ID와 버전 조회
     * @return 콘텐츠 파일에서 읽은 ID·버전 인자 목록
     */
    public static Stream<Arguments> exercises() throws IOException {
        JsonMapper jsonMapper = JsonMapper.builder().build();
        List<Arguments> arguments = new ArrayList<>();
        for (Resource resource : contents()) {
            JsonNode content = jsonMapper.readTree(resource.getContentAsString(StandardCharsets.UTF_8));
            arguments.add(Arguments.of(content.path("id").asString(), content.path("version").asString()));
        }
        return arguments.stream();
    }

    /**
     * 기본 검증은 고정 배열 스택의 지원 언어를 사용하고 전체 검증은 모든 과제를 조회
     * @return API 검증에 사용할 콘텐츠와 언어 코드
     */
    public static Stream<Arguments> apiContents() throws IOException {
        if (Boolean.getBoolean("algosteady.content.full")) {
            return languageContents();
        }
        return languageContents("stack-array");
    }

    /**
     * API·실행 검증에 사용할 콘텐츠와 지원 언어 조회
     * @return 콘텐츠 리소스와 언어 코드 인자 목록
     */
    public static Stream<Arguments> languageContents() throws IOException {
        return languageContents(null);
    }

    /**
     * 과제와 선택한 분류·언어에 맞는 테스트 인자 조회
     * @param exerciseId 대상 과제 ID, null이면 모든 과제
     * @return 콘텐츠와 언어 코드
     */
    private static Stream<Arguments> languageContents(String exerciseId) throws IOException {
        JsonMapper jsonMapper = JsonMapper.builder().build();
        List<Arguments> arguments = new ArrayList<>();
        String selectedLanguage = System.getProperty("algosteady.content.language");
        String selectedCategories = System.getProperty("algosteady.content.categories");
        for (Resource resource : contents()) {
            JsonNode content = jsonMapper.readTree(resource.getContentAsString(StandardCharsets.UTF_8));
            if (exerciseId != null && !exerciseId.equals(content.path("id").asString())) {
                continue;
            }
            if (selectedCategories != null && !Set.of(selectedCategories.split(",")).contains(content.path("category").asString())) {
                continue;
            }
            for (String language : content.path("languages").propertyNames()) {
                if (selectedLanguage != null && !selectedLanguage.equals(language)) {
                    continue;
                }
                arguments.add(Arguments.of(resource, language));
            }
        }
        return arguments.stream();
    }
}
