package com.algosteady.exercise;

import com.algosteady.exercise.domain.ExerciseContent;
import com.algosteady.exercise.domain.ExerciseCategory;
import com.algosteady.exercise.repository.ExerciseCategoryRepository;
import com.algosteady.exercise.dto.response.ExerciseSummaryResponseDto;
import com.algosteady.exercise.repository.ExerciseContentRepository;
import com.algosteady.exercise.service.ExerciseService;
import com.algosteady.exercise.service.ExerciseLearningValidator;
import com.algosteady.support.ExerciseContentSource;
import org.springframework.core.io.Resource;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 콘텐츠 리소스 및 공개 범위 검증
 *
 * @author Joo
 * @since 2026.10
 */
@ExtendWith(MockitoExtension.class)
class ExerciseContentTests {

    @InjectMocks
    private ExerciseService exerciseService;

    @Mock
    private ExerciseContentRepository exerciseContentRepository;

    @Mock
    private ExerciseCategoryRepository exerciseCategoryRepository;

    @Spy
    private JsonMapper jsonMapper = JsonMapper.builder().build();

    @Spy
    private ExerciseLearningValidator exerciseLearningValidator = new ExerciseLearningValidator();

    @Test
    @DisplayName("학습 데이터 검증에 실패하면 콘텐츠를 저장하지 않습니다.")
    void register_fail_withInvalidLearning() {
        // given
        Mockito.doThrow(new IllegalStateException("학습 콘텐츠 오류")).when(exerciseLearningValidator).validate(Mockito.any());

        // when / then
        Assertions.assertThrows(IllegalStateException.class, () -> exerciseService.run(new DefaultApplicationArguments()));
        Mockito.verifyNoInteractions(exerciseContentRepository);
    }

    @Test
    @DisplayName("동일 버전은 재등록하지 않고 변경된 원본은 거부합니다.")
    void register_sameVersionIsImmutable() throws Exception {
        // given
        List<Resource> resources = ExerciseContentSource.contents();
        exerciseService.run(new DefaultApplicationArguments());
        ArgumentCaptor<ExerciseContent> captured = ArgumentCaptor.forClass(ExerciseContent.class);
        Mockito.verify(exerciseContentRepository, Mockito.times(resources.size())).save(captured.capture());
        Set<List<String>> expectedVersions = new HashSet<>();
        for (Resource resource : resources) {
            JsonNode metadata = jsonMapper.readTree(resource.getContentAsString(StandardCharsets.UTF_8));
            expectedVersions.add(List.of(metadata.path("id").asString(), metadata.path("version").asString()));
        }
        Assertions.assertEquals(expectedVersions, captured.getAllValues().stream()
                .map(content -> List.of(content.getExerciseId(), content.getContentVersion()))
                .collect(Collectors.toSet()));
        for (ExerciseContent content : captured.getAllValues()) {
            Mockito.when(exerciseContentRepository.findByExerciseIdAndContentVersion(content.getExerciseId(), content.getContentVersion())).thenReturn(Optional.of(content));
        }

        ExerciseContent first = captured.getAllValues().getFirst();
        int originalOrder = first.getDisplayOrder();
        String originalSnapshot = first.getSnapshot();
        first.updateDisplayOrder(999);

        // when
        exerciseService.run(new DefaultApplicationArguments());

        // then
        Assertions.assertEquals(originalOrder, first.getDisplayOrder());
        Assertions.assertEquals(originalSnapshot, first.getSnapshot());
        Mockito.verify(exerciseContentRepository, Mockito.times(resources.size())).save(Mockito.any());

        // given
        ExerciseContent original = captured.getAllValues().getFirst();
        ExerciseContent changed = ExerciseContent.create(original.getExerciseId(), original.getContentVersion(), "{}", original.getDisplayOrder());
        Mockito.when(exerciseContentRepository.findByExerciseIdAndContentVersion(original.getExerciseId(), original.getContentVersion())).thenReturn(Optional.of(changed));

        // when / then
        IllegalStateException failure = Assertions.assertThrows(IllegalStateException.class, () -> exerciseService.run(new DefaultApplicationArguments()));
        Assertions.assertTrue(failure.getMessage().contains("버전을 올려"));
    }

    @Test
    @DisplayName("분류와 실습을 커리큘럼 순서로 표시하고 새 버전 등록 후에도 위치를 유지합니다.")
    void findAll_success_withCurriculumOrder() throws Exception {
        // given
        exerciseService.run(new DefaultApplicationArguments());
        ArgumentCaptor<ExerciseContent> captured = ArgumentCaptor.forClass(ExerciseContent.class);
        Mockito.verify(exerciseContentRepository, Mockito.atLeastOnce()).save(captured.capture());
        Map<String, ExerciseContent> contents = new HashMap<>();
        for (ExerciseContent content : captured.getAllValues()) {
            contents.put(content.getExerciseId(), content);
        }
        List<String> expectedIds = new ArrayList<>();
        List<ExerciseCategory> categories = new ArrayList<>();
        Set<String> contentCategories = new HashSet<>();
        Pattern link = Pattern.compile("\\.\\./content/([^/]+)/exercise\\.json");
        int displayOrder = 0;
        for (String line : Files.readAllLines(Path.of("../docs/curriculum.md"))) {
            if (line.startsWith("## ") && !line.equals("## 관리 기준")) {
                contentCategories = new HashSet<>();
                ExerciseCategory category = Mockito.mock(ExerciseCategory.class);
                Mockito.when(category.getContentCategories()).thenReturn(contentCategories);
                Mockito.when(category.getDisplayOrder()).thenReturn(categories.size() + 1);
                categories.add(category);
                displayOrder = 0;
            }
            Matcher matcher = link.matcher(line);
            if (matcher.find()) {
                String exerciseId = matcher.group(1);
                ExerciseContent content = contents.get(exerciseId);
                Assertions.assertNotNull(content);
                Assertions.assertEquals(++displayOrder, content.getDisplayOrder());
                JsonNode exercise = jsonMapper.readTree(content.getSnapshot()).path("exercise");
                Assertions.assertFalse(exercise.has("displayOrder"));
                contentCategories.add(exercise.path("category").asString());
                expectedIds.add(exerciseId);
            }
        }
        // 조회 입력을 뒤섞고 가장 최근 버전을 맨 앞에 추가
        List<ExerciseContent> registered = new ArrayList<>(captured.getAllValues().reversed());
        ExerciseContent previous = contents.get("recursion-factorial");
        ExerciseContent latest = ExerciseContent.create(previous.getExerciseId(), "9.0.0", previous.getSnapshot(), previous.getDisplayOrder());
        registered.addFirst(latest);
        Mockito.when(exerciseContentRepository.findAllByOrderByIdDesc()).thenReturn(registered);
        Mockito.when(exerciseCategoryRepository.findAllByOrderByDisplayOrderAscIdAsc()).thenReturn(categories);

        // when
        List<ExerciseSummaryResponseDto> result = exerciseService.findAll();

        // then
        Assertions.assertEquals(contents.size(), expectedIds.size());
        Assertions.assertEquals(expectedIds, result.stream().map(item -> item.getId()).toList());
        Assertions.assertEquals("9.0.0", result.getFirst().getContentVersion());
    }

    @Test
    @DisplayName("상세는 공개 예시만 포함하고 기준 코드와 호출 코드는 별도로 조회합니다.")
    void findDetails_hidesPrivateContent() throws Exception {
        // given
        List<Resource> resources = ExerciseContentSource.contents();
        exerciseService.run(new DefaultApplicationArguments());
        ArgumentCaptor<ExerciseContent> captured = ArgumentCaptor.forClass(ExerciseContent.class);
        Mockito.verify(exerciseContentRepository, Mockito.times(resources.size())).save(captured.capture());
        for (ExerciseContent content : captured.getAllValues()) {
            String exerciseId = content.getExerciseId();
            String version = content.getContentVersion();
            Mockito.when(exerciseContentRepository.findFirstByExerciseIdOrderByIdDesc(exerciseId)).thenReturn(Optional.of(content));
            Mockito.when(exerciseContentRepository.findByExerciseIdAndContentVersion(exerciseId, version)).thenReturn(Optional.of(content));

            // when
            JsonNode details = jsonMapper.valueToTree(exerciseService.findDetails(exerciseId, "c"));

            // then
            Assertions.assertEquals("c17", details.path("standard").asString());
            Assertions.assertFalse(details.has("reference"));
            Assertions.assertFalse(details.has("harness"));
            JsonNode original = jsonMapper.readTree(content.getSnapshot());
            Assertions.assertTrue(details.path("languages").isArray());
            Assertions.assertEquals(original.path("exercise").path("languages").propertyNames(), details.path("languages").valueStream()
                    .map(JsonNode::asString)
                    .collect(Collectors.toSet()));
            Assertions.assertEquals(original.path("exercise").path("category"), details.path("category"));
            Assertions.assertEquals(original.path("exercise").path("contract"), details.path("contract"));
            Assertions.assertEquals(original.path("exercise").path("learning"), details.path("learning"));
            Assertions.assertEquals(original.path("sources").path("c").path("tests").valueStream()
                    .filter(test -> test.path("public").asBoolean()).count(), details.path("publicExamples").size());
            Assertions.assertEquals(original.path("sources").path("c").path("reference").asString(), exerciseService.findReference(exerciseId, version, "c").getCode());
            if (exerciseId.startsWith("recursion-")) {
                Assertions.assertEquals("recursion", details.path("category").asString());
                Assertions.assertEquals(1, details.path("contract").path("functions").size());
                Assertions.assertTrue(details.path("learning").path("steps").get(0).path("trace").isArray());
            }
            if (exerciseId.equals("queue-circular") || exerciseId.equals("deque-circular")) {
                Assertions.assertTrue(details.path("contract").path("circular").asBoolean());
                Assertions.assertEquals(5, details.path("contract").path("capacity").asInt());
                Assertions.assertEquals(4, details.path("contract").path("usableCapacity").asInt());
                Assertions.assertEquals(exerciseId.equals("deque-circular") ? 9 : 6, details.path("contract").path("functions").size());
            }
            if (exerciseId.equals("list-doubly")) {
                Assertions.assertEquals("linked-list", details.path("category").asString());
                Assertions.assertTrue(details.path("contract").path("circular").asBoolean());
                Assertions.assertTrue(details.path("contract").path("doubly").asBoolean());
                Assertions.assertEquals(4, details.path("contract").path("functions").size());
                Assertions.assertFalse(details.path("contract").has("capacity"));
            }
            if (exerciseId.equals("list-circular")) {
                Assertions.assertEquals("linked-list", details.path("category").asString());
                Assertions.assertTrue(details.path("contract").path("circular").asBoolean());
                Assertions.assertEquals(3, details.path("contract").path("functions").size());
            }
            if (exerciseId.equals("list-singly")) {
                Assertions.assertEquals("linked-list", details.path("category").asString());
                Assertions.assertEquals(5, details.path("contract").path("functions").size());
                Assertions.assertFalse(details.path("contract").has("capacity"));
            }
            if (exerciseId.equals("tree-inorder")) {
                Assertions.assertEquals("tree", details.path("category").asString());
                Assertions.assertEquals(1, details.path("contract").path("functions").size());
                Assertions.assertEquals(3, details.path("learning").path("steps").get(1).path("activeNode").asInt());
                Assertions.assertEquals(6, details.path("learning").path("steps").get(7).path("visited").size());
                Assertions.assertEquals("[1] [4] [15] [16] [20] [25] ", details.path("learning").path("steps").get(7).path("trace").get(0).asString());
            }
            if (exerciseId.equals("tree-preorder")) {
                Assertions.assertEquals("tree", details.path("category").asString());
                Assertions.assertEquals(1, details.path("contract").path("functions").size());
                Assertions.assertEquals(0, details.path("learning").path("steps").get(1).path("activeNode").asInt());
                Assertions.assertEquals(6, details.path("learning").path("steps").get(7).path("visited").size());
                Assertions.assertTrue(details.path("learning").path("steps").get(1).path("trace").isArray());
            }
            if (exerciseId.equals("tree-binary")) {
                Assertions.assertEquals("tree", details.path("category").asString());
                Assertions.assertEquals(1, details.path("contract").path("functions").size());
                Assertions.assertTrue(details.path("learning").path("steps").get(0).path("tree").isArray());
                Assertions.assertEquals(3, details.path("learning").path("steps").get(3).path("tree").size());
                Assertions.assertFalse(details.path("contract").has("capacity"));
            }
            if (exerciseId.equals("deque-linked")) {
                Assertions.assertEquals("deque", details.path("category").asString());
                Assertions.assertEquals("linked", details.path("contract").path("storage").asString());
                Assertions.assertTrue(details.path("contract").path("doubly").asBoolean());
                Assertions.assertEquals(9, details.path("contract").path("functions").size());
                Assertions.assertFalse(details.path("contract").has("capacity"));
                Assertions.assertFalse(details.path("contract").has("circular"));
            }
            if (exerciseId.equals("queue-linked")) {
                Assertions.assertEquals("queue", details.path("category").asString());
                Assertions.assertEquals("linked", details.path("contract").path("storage").asString());
                Assertions.assertEquals(6, details.path("contract").path("functions").size());
                Assertions.assertFalse(details.path("contract").has("capacity"));
                Assertions.assertFalse(details.path("contract").has("circular"));
            }
            if (exerciseId.equals("stack-linked")) {
                Assertions.assertEquals("stack", details.path("category").asString());
                Assertions.assertEquals("linked", details.path("contract").path("storage").asString());
                Assertions.assertEquals(7, details.path("contract").path("functions").size());
                Assertions.assertFalse(details.path("contract").has("capacity"));
                Assertions.assertFalse(details.path("contract").has("initialCapacity"));
            }
            if (exerciseId.equals("stack-dynamic")) {
                Assertions.assertEquals(1, details.path("contract").path("initialCapacity").asInt());
                Assertions.assertEquals(2, details.path("contract").path("growthFactor").asInt());
                Assertions.assertFalse(details.path("contract").has("capacity"));
            }

            // when / then
            JsonNode snapshot = exerciseService.findSnapshot(exerciseId, version, "c");
            snapshot.path("sources").path("c").path("tests").valueStream()
                    .filter(test -> !test.path("public").asBoolean())
                    .forEach(test -> Assertions.assertThrows(ResponseStatusException.class,
                            () -> exerciseService.findPublicExample(snapshot, "c", test.path("id").asString())));
            Assertions.assertThrows(ResponseStatusException.class, () -> exerciseService.findSnapshot(exerciseId, null, "java"));
        }
    }
    @Test
    @DisplayName("Python 설명·규격·기준을 적용하고 공통 시각화와 C 원본은 보존합니다.")
    void findDetails_success_withLanguageOverrides() throws Exception {
        // given
        exerciseService.run(new DefaultApplicationArguments());
        ArgumentCaptor<ExerciseContent> captured = ArgumentCaptor.forClass(ExerciseContent.class);
        Mockito.verify(exerciseContentRepository, Mockito.atLeastOnce()).save(captured.capture());

        for (ExerciseContent content : captured.getAllValues()) {
            JsonNode original = jsonMapper.readTree(content.getSnapshot());
            JsonNode exercise = original.path("exercise");
            if (!exercise.path("languages").has("python")) {
                continue;
            }
            Mockito.when(exerciseContentRepository.findFirstByExerciseIdOrderByIdDesc(content.getExerciseId())).thenReturn(Optional.of(content));
            Mockito.when(exerciseContentRepository.findByExerciseIdAndContentVersion(content.getExerciseId(), content.getContentVersion())).thenReturn(Optional.of(content));

            // when
            JsonNode details = jsonMapper.valueToTree(exerciseService.findDetails(content.getExerciseId(), "python"));
            JsonNode selected = exerciseService.findSnapshot(content.getExerciseId(), content.getContentVersion(), "python");

            // then
            Assertions.assertEquals("python", details.path("language").asString());
            Assertions.assertEquals("python3.14", details.path("standard").asString());
            JsonNode commonSteps = exercise.path("learning").path("steps");
            JsonNode pythonLearning = exercise.path("languages").path("python").path("learning");
            JsonNode expectedSteps = pythonLearning.has("steps") ? pythonLearning.path("steps") : commonSteps;
            JsonNode actualSteps = details.path("learning").path("steps");
            Assertions.assertEquals(expectedSteps, actualSteps);
            Assertions.assertEquals(commonSteps.size(), actualSteps.size());
            // 언어별 반환 표기·설명 외의 공통 시각화 상태 보존
            for (int index = 0; index < commonSteps.size(); index++) {
                for (String field : commonSteps.get(index).propertyNames()) {
                    if (!Set.of("argument", "result", "trace", "description").contains(field)) {
                        Assertions.assertEquals(commonSteps.get(index).path(field), actualSteps.get(index).path(field), content.getExerciseId() + ": " + field);
                    }
                }
            }
            Assertions.assertEquals(exercise.path("languages").path("python").path("contract").path("functions"), details.path("contract").path("functions"));
            Assertions.assertEquals(original.path("sources").path("python").path("starter").asString(), details.path("starterCode").asString());
            Assertions.assertEquals(details.path("criteria"), selected.path("exercise").path("criteria"));
            Assertions.assertFalse(details.has("reference"));
            Assertions.assertFalse(details.has("harness"));
            Assertions.assertFalse(details.has("sources"));
            Assertions.assertTrue(details.path("languages").valueStream().allMatch(JsonNode::isString));
            Assertions.assertEquals(original, jsonMapper.readTree(content.getSnapshot()));
            Assertions.assertEquals(exercise.path("contract"), jsonMapper.valueToTree(exerciseService.findDetails(content.getExerciseId(), "c")).path("contract"));
        }
    }
}
