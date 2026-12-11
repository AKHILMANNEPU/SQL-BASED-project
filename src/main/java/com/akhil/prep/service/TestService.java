package com.akhil.prep.service;

import com.akhil.prep.dto.request.AddTestQuestionsRequest;
import com.akhil.prep.dto.request.TestRequest;
import com.akhil.prep.dto.response.AdminQuestionResponse;
import com.akhil.prep.dto.response.HardestQuestionResponse;
import com.akhil.prep.dto.response.TestStatsResponse;
import com.akhil.prep.dto.response.TestSummaryResponse;
import com.akhil.prep.entity.Attempt;
import com.akhil.prep.entity.Question;
import com.akhil.prep.entity.TestEntity;
import com.akhil.prep.entity.TestQuestion;
import com.akhil.prep.entity.TestQuestionId;
import com.akhil.prep.entity.User;
import com.akhil.prep.enums.AttemptStatus;
import com.akhil.prep.enums.Category;
import com.akhil.prep.enums.Difficulty;
import com.akhil.prep.enums.TestStatus;
import com.akhil.prep.exception.BadRequestException;
import com.akhil.prep.exception.ResourceNotFoundException;
import com.akhil.prep.repository.AttemptAnswerRepository;
import com.akhil.prep.repository.AttemptRepository;
import com.akhil.prep.repository.QuestionRepository;
import com.akhil.prep.repository.TestQuestionRepository;
import com.akhil.prep.repository.TestRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class TestService {

    private final TestRepository testRepository;
    private final TestQuestionRepository testQuestionRepository;
    private final QuestionRepository questionRepository;
    private final AttemptRepository attemptRepository;
    private final AttemptAnswerRepository attemptAnswerRepository;
    private final QuestionService questionService;

    public TestService(
            TestRepository testRepository,
            TestQuestionRepository testQuestionRepository,
            QuestionRepository questionRepository,
            AttemptRepository attemptRepository,
            AttemptAnswerRepository attemptAnswerRepository,
            QuestionService questionService) {
        this.testRepository = testRepository;
        this.testQuestionRepository = testQuestionRepository;
        this.questionRepository = questionRepository;
        this.attemptRepository = attemptRepository;
        this.attemptAnswerRepository = attemptAnswerRepository;
        this.questionService = questionService;
    }

    @Transactional(readOnly = true)
    public List<TestSummaryResponse> listAllAdmin() {
        return testRepository.findAllByOrderByIdDesc().stream()
                .map(this::toSummary)
                .toList();
    }

    @Transactional(readOnly = true)
    public Page<TestSummaryResponse> listPublished(Category category, Difficulty difficulty, int page, int size) {
        return testRepository.findPublishedFiltered(TestStatus.PUBLISHED, category, difficulty, PageRequest.of(page, size))
                .map(this::toSummary);
    }

    @Transactional(readOnly = true)
    public TestSummaryResponse getPublishedDetails(Long id) {
        TestEntity test = testRepository.findById(id)
                .filter(t -> t.getStatus() == TestStatus.PUBLISHED)
                .orElseThrow(() -> new ResourceNotFoundException("Published test not found: " + id));
        return toSummary(test);
    }

    @Transactional(readOnly = true)
    public List<AdminQuestionResponse> getTestQuestionsAdmin(Long testId) {
        if (!testRepository.existsById(testId)) {
            throw new ResourceNotFoundException("Test not found: " + testId);
        }
        return testQuestionRepository.findByTestIdWithQuestions(testId).stream()
                .map(tq -> questionService.toAdminResponse(tq.getQuestion()))
                .toList();
    }

    @Transactional
    public TestSummaryResponse create(TestRequest request, User creator) {
        TestEntity test = new TestEntity();
        test.setTitle(request.title().trim());
        test.setDescription(request.description() != null ? request.description().trim() : null);
        test.setDurationMin(request.durationMin());
        test.setMarksPerQ(request.marksPerQ());
        test.setNegativeMarks(request.negativeMarks());
        test.setStatus(TestStatus.DRAFT);
        test.setCreatedBy(creator);
        return toSummary(testRepository.save(test));
    }

    @Transactional
    public TestSummaryResponse update(Long id, TestRequest request) {
        TestEntity test = testRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Test not found: " + id));
        test.setTitle(request.title().trim());
        test.setDescription(request.description() != null ? request.description().trim() : null);
        test.setDurationMin(request.durationMin());
        test.setMarksPerQ(request.marksPerQ());
        test.setNegativeMarks(request.negativeMarks());
        return toSummary(testRepository.save(test));
    }

    @Transactional
    public TestSummaryResponse addQuestions(Long testId, AddTestQuestionsRequest request) {
        TestEntity test = testRepository.findById(testId)
                .orElseThrow(() -> new ResourceNotFoundException("Test not found: " + testId));

        List<TestQuestion> existing = testQuestionRepository.findByTestIdWithQuestions(testId);
        Set<Long> existingIds = new HashSet<>();
        for (TestQuestion tq : existing) {
            existingIds.add(tq.getQuestion().getId());
        }

        List<Question> candidates = new ArrayList<>();
        if (request.questionIds() != null && !request.questionIds().isEmpty()) {
            for (Long qId : request.questionIds()) {
                if (!existingIds.contains(qId)) {
                    Question q = questionRepository.findById(qId)
                            .orElseThrow(() -> new ResourceNotFoundException("Question not found: " + qId));
                    candidates.add(q);
                    existingIds.add(qId);
                }
            }
        } else if (request.randomCount() != null && request.randomCount() > 0) {
            List<Question> pool = new ArrayList<>(questionRepository.findMatchingQuestions(
                    request.topicId(), request.category(), request.difficulty()));
            pool.removeIf(q -> existingIds.contains(q.getId()));
            if (pool.isEmpty()) {
                throw new BadRequestException("No matching unassigned questions available for the selected filters");
            }
            Collections.shuffle(pool);
            int take = Math.min(request.randomCount(), pool.size());
            candidates.addAll(pool.subList(0, take));
        } else {
            throw new BadRequestException("Provide either questionIds or randomCount");
        }

        int nextPos = testQuestionRepository.findMaxPositionByTestId(testId) + 1;
        for (Question q : candidates) {
            TestQuestion tq = new TestQuestion();
            tq.setId(new TestQuestionId(test.getId(), q.getId()));
            tq.setTest(test);
            tq.setQuestion(q);
            tq.setPosition(nextPos++);
            testQuestionRepository.save(tq);
        }

        return toSummary(testRepository.findById(testId).orElseThrow());
    }

    @Transactional
    public void removeQuestion(Long testId, Long questionId) {
        if (!testRepository.existsById(testId)) {
            throw new ResourceNotFoundException("Test not found: " + testId);
        }
        testQuestionRepository.deleteByTestIdAndQuestionId(testId, questionId);
    }

    @Transactional
    public TestSummaryResponse updateStatus(Long id, TestStatus status) {
        TestEntity test = testRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Test not found: " + id));
        if (status == TestStatus.PUBLISHED && testQuestionRepository.countByTestId(id) == 0) {
            throw new BadRequestException("Cannot publish a test with no questions");
        }
        test.setStatus(status);
        return toSummary(testRepository.save(test));
    }

    @Transactional(readOnly = true)
    public TestStatsResponse getStats(Long testId) {
        TestEntity test = testRepository.findById(testId)
                .orElseThrow(() -> new ResourceNotFoundException("Test not found: " + testId));

        List<Attempt> submitted = attemptRepository.findSubmittedByTestIdOrderByScoreDesc(testId);
        long totalAttempts = submitted.size();
        BigDecimal averageScore = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal highestScore = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        long averageTimeSec = 0;

        if (!submitted.isEmpty()) {
            BigDecimal sum = BigDecimal.ZERO;
            long totalTime = 0;
            for (Attempt a : submitted) {
                BigDecimal sc = a.getScore() != null ? a.getScore() : BigDecimal.ZERO;
                sum = sum.add(sc);
                if (sc.compareTo(highestScore) > 0) {
                    highestScore = sc;
                }
                if (a.getStartedAt() != null && a.getSubmittedAt() != null) {
                    totalTime += Math.max(0, Duration.between(a.getStartedAt(), a.getSubmittedAt()).getSeconds());
                }
            }
            averageScore = sum.divide(BigDecimal.valueOf(submitted.size()), 2, RoundingMode.HALF_UP);
            averageTimeSec = totalTime / submitted.size();
        }

        List<HardestQuestionResponse> hardest = attemptAnswerRepository.findHardestQuestionsByTestId(testId)
                .stream()
                .map(p -> new HardestQuestionResponse(
                        p.getQuestionId(),
                        p.getQuestionText(),
                        p.getTopicName(),
                        p.getTotalAnswered(),
                        p.getCorrectCount(),
                        p.getAccuracy() != null ? p.getAccuracy() : 0.0
                ))
                .toList();

        return new TestStatsResponse(
                test.getId(),
                test.getTitle(),
                totalAttempts,
                averageScore,
                highestScore,
                averageTimeSec,
                hardest
        );
    }

    public TestSummaryResponse toSummary(TestEntity test) {
        List<TestQuestion> items = testQuestionRepository.findByTestIdWithQuestions(test.getId());
        List<Category> categories = items.stream()
                .map(tq -> tq.getQuestion().getTopic().getCategory())
                .distinct()
                .toList();
        List<Difficulty> difficulties = items.stream()
                .map(tq -> tq.getQuestion().getDifficulty())
                .distinct()
                .toList();

        return new TestSummaryResponse(
                test.getId(),
                test.getTitle(),
                test.getDescription(),
                test.getDurationMin(),
                test.getMarksPerQ(),
                test.getNegativeMarks(),
                test.getStatus(),
                items.size(),
                categories,
                difficulties
        );
    }
}
