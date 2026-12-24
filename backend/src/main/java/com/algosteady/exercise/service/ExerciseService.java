package com.algosteady.exercise.service;

import com.algosteady.exercise.domain.ExerciseCategory;
import com.algosteady.exercise.domain.ExerciseContent;
import com.algosteady.exercise.dto.response.ExerciseCategoryResponseDto;
import com.algosteady.exercise.dto.response.ExerciseDetailsResponseDto;
import com.algosteady.exercise.dto.response.ExerciseSummaryResponseDto;
import com.algosteady.exercise.dto.response.ReferenceResponseDto;
import com.algosteady.exercise.repository.ExerciseCategoryRepository;
import com.algosteady.exercise.repository.ExerciseContentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * 콘텐츠 검증·버전 등록 및 조회
 *
 * @author Joo
 * @since 2026.11
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ExerciseService implements ApplicationRunner {

    private final ExerciseContentRepository exerciseContentRepository;
    private final JsonMapper jsonMapper;
    private final ExerciseLearningValidator exerciseLearningValidator;
    private final ExerciseCategoryRepository exerciseCategoryRepository;

    /**
     * 서버 시작 시 콘텐츠 파일과 테스트 연결 검증
     * @param arguments 애플리케이션 실행 인자
     */
    @Override
    @Transactional
    public void run(ApplicationArguments arguments) throws Exception {
        Resource[] resources = new PathMatchingResourcePatternResolver().getResources("classpath*:content/*/exercise.json");

        if (resources.length == 0) {
            throw new IllegalStateException("과제 콘텐츠 파일이 없습니다.");
        }

        for (Resource resource : resources) {
            ObjectNode exercise = (ObjectNode) jsonMapper.readTree(resource.getContentAsString(StandardCharsets.UTF_8));

            // 목록 순서는 채점 원본에서 분리해 별도 컬럼에 저장
            JsonNode order = exercise.remove("displayOrder");
            if (order == null || !order.isInt() || order.asInt() < 1) {
                throw new IllegalStateException("실습 표시 순서는 1 이상의 정수여야 합니다: " + exercise.path("id").asString());
            }

            validateExercise(exercise);

            // 언어별 학습 내용과 테스트까지 검증한 뒤 한 버전으로 등록
            ObjectNode sources = jsonMapper.createObjectNode();
            for (Map.Entry<String, JsonNode> entry : exercise.path("languages").properties()) {
                String language = entry.getKey();
                ObjectNode source = loadSource(resource, exercise, language, entry.getValue());
                sources.set(language, source);
            }

            registerSnapshot(exercise, sources, order.asInt());
        }
    }

    private void validateExercise(JsonNode exercise) {
        for (String field : new String[]{"id", "version", "title", "description", "category"}) {
            if (!exercise.path(field).isString() || exercise.path(field).asString().isBlank()) {
                throw new IllegalStateException("필수 콘텐츠 항목이 없습니다: " + field);
            }
        }

        if (!exercise.path("learning").isObject() || !exercise.path("contract").isObject()
                || !exercise.path("criteria").isArray() || exercise.path("criteria").isEmpty()
                || !exercise.path("languages").isObject() || exercise.path("languages").isEmpty()) {
            throw new IllegalStateException("학습 내용, 규격, 기준과 언어를 확인해 주세요.");
        }

        exerciseLearningValidator.validate(exercise);
    }

    private ObjectNode loadSource(Resource resource, JsonNode exercise, String language, JsonNode settings) throws IOException {
        if (!Set.of("c", "python").contains(language)) {
            throw new IllegalStateException("지원하지 않는 콘텐츠 언어입니다: " + language);
        }

        String standard = language.equals("c") ? "c17" : "python3.14";
        if (!standard.equals(settings.path("standard").asString(""))) {
            throw new IllegalStateException("콘텐츠 언어 표준을 확인해 주세요: " + language);
        }

        JsonNode languageContent = resolveLanguageContent(exercise, language);
        exerciseLearningValidator.validate(languageContent);

        Set<String> criterionIds = new HashSet<>();
        for (JsonNode criterion : languageContent.path("criteria")) {
            String criterionId = criterion.path("id").asString("");
            if (criterionId.isBlank() || criterionIds.contains(criterionId)) {
                throw new IllegalStateException("채점 기준 ID가 없거나 중복됩니다.");
            }
            criterionIds.add(criterionId);
        }

        ObjectNode source = jsonMapper.createObjectNode();
        for (String file : new String[]{"starter", "reference", "harness", "tests"}) {
            String filename = settings.path(file).asString("");

            if (filename.isBlank() || filename.startsWith("/") || filename.contains("..")) {
                throw new IllegalStateException("콘텐츠 파일 경로를 확인해 주세요: " + file);
            }

            String text = resource.createRelative(filename).getContentAsString(StandardCharsets.UTF_8);

            if (text.isBlank()) {
                throw new IllegalStateException("콘텐츠 파일이 비어 있습니다: " + filename);
            }

            if (file.equals("tests")) {
                source.set(file, jsonMapper.readTree(text));
            } else {
                source.put(file, text);
            }
        }

        if (language.equals("c") && !source.path("harness").asString().contains("#include \"submission.c\"")) {
            throw new IllegalStateException("호출 코드의 submission.c 연결을 확인해 주세요.");
        }

        if (language.equals("python") && !source.path("harness").asString().contains("/input/submission.py")) {
            throw new IllegalStateException("호출 코드의 submission.py 연결을 확인해 주세요.");
        }

        validateTests(source.path("tests"), criterionIds);
        return source;
    }

    private void validateTests(JsonNode tests, Set<String> criterionIds) {
        if (!tests.isArray() || tests.isEmpty()) {
            throw new IllegalStateException("테스트 목록이 없습니다.");
        }

        Set<String> testIds = new HashSet<>();
        Set<String> testedCriteria = new HashSet<>();
        boolean hasPublicExample = false;

        for (JsonNode test : tests) {
            String testId = test.path("id").asString("");
            String criterionId = test.path("criterionId").asString("");
            JsonNode expected = test.path("expected");

            if (testId.isBlank() || testIds.contains(testId) || !criterionIds.contains(criterionId)
                    || !test.path("public").isBoolean() || !test.path("input").isString() || !test.path("description").isString()
                    || !expected.path("stdout").isString() || !expected.path("exitCode").isInt() || !expected.path("stderrRequired").isBoolean()) {
                throw new IllegalStateException("테스트 ID, 기준 연결, 입력과 기대값을 확인해 주세요.");
            }

            testIds.add(testId);
            testedCriteria.add(criterionId);
            if (test.path("public").asBoolean()) {
                hasPublicExample = true;
            }
        }

        if (!testedCriteria.equals(criterionIds)) {
            throw new IllegalStateException("테스트가 연결되지 않은 채점 기준이 있습니다.");
        }

        if (!hasPublicExample) {
            throw new IllegalStateException("공개 예시가 없습니다.");
        }
    }

    private void registerSnapshot(ObjectNode exercise, ObjectNode sources, int displayOrder) {
        ObjectNode snapshot = jsonMapper.createObjectNode();
        snapshot.set("exercise", exercise);
        snapshot.set("sources", sources);

        String exerciseId = exercise.path("id").asString();
        String contentVersion = exercise.path("version").asString();
        Optional<ExerciseContent> existing = exerciseContentRepository.findByExerciseIdAndContentVersion(exerciseId, contentVersion);

        // 같은 버전에서는 표시 순서만 변경 가능
        if (existing.isPresent()) {
            if (!jsonMapper.readTree(existing.get().getSnapshot()).equals(snapshot)) {
                throw new IllegalStateException("등록된 콘텐츠와 다릅니다. 콘텐츠 버전을 올려 주세요: " + exerciseId + " " + contentVersion);
            }
            existing.get().updateDisplayOrder(displayOrder);
        } else {
            exerciseContentRepository.save(ExerciseContent.create(exerciseId, contentVersion, jsonMapper.writeValueAsString(snapshot), displayOrder));
        }
    }

    /**
     * 표시 순서에 따른 학습 분류와 소속 관계 반환
     * @return 학습 목록에서 사용하는 분류 목록
     */
    public List<ExerciseCategoryResponseDto> findCategories() {
        List<ExerciseCategoryResponseDto> response = new ArrayList<>();

        for (ExerciseCategory category : exerciseCategoryRepository.findAllByOrderByDisplayOrderAscIdAsc()) {
            List<String> categories = category.getContentCategories().stream()
                    .sorted()
                    .toList();

            response.add(ExerciseCategoryResponseDto.builder()
                    .id(category.getId())
                    .label(category.getLabel())
                    .categories(categories)
                    .build());
        }

        return response;
    }

    /**
     * 최신 콘텐츠를 분류·실습 표시 순서로 조회
     * @return 분류와 분류 내 실습 순서로 정렬한 최신 콘텐츠 목록
     */
    public List<ExerciseSummaryResponseDto> findAll() {
        List<ExerciseSummaryResponseDto> response = new ArrayList<>();
        Set<String> exerciseIds = new HashSet<>();
        Map<String, Integer> categoryOrders = new HashMap<>();
        Map<String, Integer> displayOrders = new HashMap<>();

        for (ExerciseCategory category : exerciseCategoryRepository.findAllByOrderByDisplayOrderAscIdAsc()) {
            for (String contentCategory : category.getContentCategories()) {
                categoryOrders.put(contentCategory, category.getDisplayOrder());
            }
        }

        // 등록 순서의 역순으로 읽어 각 과제의 최신 버전만 표시
        for (ExerciseContent content : exerciseContentRepository.findAllByOrderByIdDesc()) {
            if (exerciseIds.contains(content.getExerciseId())) {
                continue;
            }
            exerciseIds.add(content.getExerciseId());

            JsonNode exercise = jsonMapper.readTree(content.getSnapshot()).path("exercise");
            displayOrders.put(content.getExerciseId(), content.getDisplayOrder());

            response.add(ExerciseSummaryResponseDto.builder()
                    .id(content.getExerciseId())
                    .contentVersion(content.getContentVersion())
                    .title(exercise.path("title").asString())
                    .description(exercise.path("description").asString())
                    .category(exercise.path("category").asString())
                    .languages(new ArrayList<>(exercise.path("languages").propertyNames()))
                    .contract(exercise.path("contract"))
                    .criteria(exercise.path("criteria"))
                    .build());
        }

        // 등록 ID와 무관하게 분류 순서 → 실습 순서로 표시
        response.sort(Comparator.comparingInt((ExerciseSummaryResponseDto exercise) -> categoryOrders.getOrDefault(exercise.getCategory(), Integer.MAX_VALUE))
                .thenComparingInt(exercise -> displayOrders.get(exercise.getId()))
                .thenComparing(ExerciseSummaryResponseDto::getId));
        return response;
    }

    /**
     * 기준 코드와 비공개 테스트를 제외한 상세 정보 반환
     * @param exerciseId 조회 또는 실행할 과제 ID
     * @param language 구현 언어 코드
     * @return 학습 정보, 규격, 시작 코드와 공개 예시
     */
    public ExerciseDetailsResponseDto findDetails(String exerciseId, String language) {
        JsonNode snapshot = findSnapshot(exerciseId, null, language);
        JsonNode exercise = snapshot.path("exercise");
        JsonNode source = snapshot.path("sources").path(language);
        ArrayNode examples = jsonMapper.createArrayNode();

        // 공개 테스트의 입력·기대값만 상세 응답에 포함
        for (JsonNode test : source.path("tests")) {
            if (test.path("public").asBoolean()) {
                ObjectNode example = jsonMapper.createObjectNode();

                for (String field : new String[]{"id", "description", "input", "expected"}) {
                    example.set(field, test.path(field));
                }
                examples.add(example);
            }
        }

        return ExerciseDetailsResponseDto.builder()
                .id(exerciseId)
                .version(exercise.path("version").asString())
                .title(exercise.path("title").asString())
                .description(exercise.path("description").asString())
                .category(exercise.path("category").asString())
                .language(language)
                .languages(new ArrayList<>(exercise.path("languages").propertyNames()))
                .standard(exercise.path("languages").path(language).path("standard").asString())
                .learning(exercise.path("learning"))
                .contract(exercise.path("contract"))
                .criteria(exercise.path("criteria"))
                .starterCode(source.path("starter").asString())
                .publicExamples(examples)
                .build();
    }

    /**
     * 선택한 버전의 기준 코드 반환
     * @param exerciseId 조회 또는 실행할 과제 ID
     * @param contentVersion 조회 또는 실행할 콘텐츠 버전
     * @param language 구현 언어 코드
     * @return 선택한 콘텐츠 버전의 기준 코드
     */
    public ReferenceResponseDto findReference(String exerciseId, String contentVersion, String language) {
        JsonNode snapshot = findSnapshot(exerciseId, contentVersion, language);

        return ReferenceResponseDto.builder()
                .exerciseId(exerciseId)
                .contentVersion(contentVersion)
                .language(language)
                .code(snapshot.path("sources").path(language).path("reference").asString())
                .build();
    }

    /**
     * 실행부에 전달할 버전별 콘텐츠 원본 조회
     * @param exerciseId 조회 또는 실행할 과제 ID
     * @param contentVersion 조회 또는 실행할 콘텐츠 버전
     * @param language 구현 언어 코드
     * @return 선택한 버전의 콘텐츠 스냅샷
     */
    public JsonNode findSnapshot(String exerciseId, String contentVersion, String language) {
        if (!"c".equals(language) && !"python".equals(language)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "지원하지 않는 언어입니다.");
        }

        // 학습 화면은 최신 버전, 채점과 기록 조회는 제출 당시 버전 사용
        Optional<ExerciseContent> selectedContent;
        if (contentVersion == null) {
            selectedContent = exerciseContentRepository.findFirstByExerciseIdOrderByIdDesc(exerciseId);
        } else {
            selectedContent = exerciseContentRepository.findByExerciseIdAndContentVersion(exerciseId, contentVersion);
        }

        ExerciseContent content = selectedContent.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "실습 또는 콘텐츠 버전을 찾을 수 없습니다."));
        ObjectNode snapshot = (ObjectNode) jsonMapper.readTree(content.getSnapshot());

        if (!snapshot.path("sources").has(language)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "이 실습에서 지원하지 않는 언어입니다.");
        }

        // 요청마다 새로 읽은 객체에 선택 언어의 설명과 채점 기준을 적용
        snapshot.set("exercise", resolveLanguageContent(snapshot.path("exercise"), language));
        return snapshot;
    }

    /**
     * 공통 개념·시각화에 언어별 설명·함수 규격·채점 기준 반영
     * @param exercise 저장된 콘텐츠 메타데이터
     * @param language 구현 언어 코드
     * @return 선택 언어의 차이를 반영한 콘텐츠 사본
     */
    private JsonNode resolveLanguageContent(JsonNode exercise, String language) {
        ObjectNode selected = ((ObjectNode) exercise).deepCopy();
        JsonNode overrides = exercise.path("languages").path(language);

        // 설명과 구현 규격은 언어별로 지정한 항목만 덮어씀
        for (String field : new String[]{"learning", "contract"}) {
            if (!overrides.has(field)) {
                continue;
            }

            JsonNode override = overrides.path(field);
            if (!override.isObject()) {
                throw new IllegalStateException("언어별 설명과 규격은 객체여야 합니다: " + field);
            }

            ObjectNode merged = (ObjectNode) selected.path(field);
            for (Map.Entry<String, JsonNode> entry : override.properties()) {
                merged.set(entry.getKey(), entry.getValue());
            }
        }

        // 테스트와 연결되는 채점 기준은 목록 전체를 교체
        if (overrides.has("criteria")) {
            if (!overrides.path("criteria").isArray() || overrides.path("criteria").isEmpty()) {
                throw new IllegalStateException("언어별 채점 기준이 비어 있거나 목록이 아닙니다.");
            }
            selected.set("criteria", overrides.path("criteria"));
        }

        return selected;
    }

    /**
     * 등록된 공개 예시만 실행 대상으로 선택
     * @param snapshot 버전별 과제 정보와 언어별 소스 스냅샷
     * @param language 구현 언어 코드
     * @param exampleId 실행할 공개 예시 ID
     * @return ID가 일치하는 공개 테스트 정의
     */
    public JsonNode findPublicExample(JsonNode snapshot, String language, String exampleId) {
        for (JsonNode test : snapshot.path("sources").path(language).path("tests")) {
            if (test.path("public").asBoolean() && test.path("id").asString().equals(exampleId)) {
                return test;
            }
        }
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "공개 예시를 찾을 수 없습니다.");
    }
}
