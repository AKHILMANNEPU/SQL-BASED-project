package com.akhil.prep.service;

import com.akhil.prep.dto.request.SaveAnswerRequest;
import com.akhil.prep.dto.response.AttemptOptionResponse;
import com.akhil.prep.dto.response.AttemptQuestionResponse;
import com.akhil.prep.dto.response.AttemptResultResponse;
import com.akhil.prep.dto.response.AttemptSummaryResponse;
import com.akhil.prep.dto.response.StartAttemptResponse;
import com.akhil.prep.entity.Attempt;
import com.akhil.prep.entity.AttemptAnswer;
import com.akhil.prep.entity.Option;
import com.akhil.prep.entity.Question;
import com.akhil.prep.entity.TestEntity;
import com.akhil.prep.entity.TestQuestion;
import com.akhil.prep.entity.User;
import com.akhil.prep.enums.AttemptStatus;
import com.akhil.prep.enums.TestStatus;
import com.akhil.prep.exception.BadRequestException;
import com.akhil.prep.exception.ResourceNotFoundException;
import com.akhil.prep.repository.AttemptAnswerRepository;
import com.akhil.prep.repository.AttemptRepository;
import com.akhil.prep.repository.OptionRepository;
import com.akhil.prep.repository.QuestionRepository;
import com.akhil.prep.repository.TestQuestionRepository;
import com.akhil.prep.repository.TestRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class AttemptService {

    private static final long GRACE_PERIOD_SECONDS = 30;

    private final AttemptRepository attemptRepository;
    private final AttemptAnswerRepository attemptAnswerRepository;
    private final TestRepository testRepository;
    private final TestQuestionRepository testQuestionRepository;
    private final QuestionRepository questionRepository;
    private final OptionRepository optionRepository;
    private final GradingService gradingService;
    private final Clock clock;

    public AttemptService(
            AttemptRepository attemptRepository,
            AttemptAnswerRepository attemptAnswerRepository,
            TestRepository testRepository,
            TestQuestionRepository testQuestionRepository,
            QuestionRepository questionRepository,
            OptionRepository optionRepository,
            GradingService gradingService,
            Clock clock) {
        this.attemptRepository = attemptRepository;
        this.attemptAnswerRepository = attemptAnswerRepository;
        this.testRepository = testRepository;
        this.testQuestionRepository = testQuestionRepository;
        this.questionRepository = questionRepository;
        this.optionRepository = optionRepository;
        this.gradingService = gradingService;
        this.clock = clock;
    }

    @Transactional
    public StartAttemptResponse startAttempt(Long testId, User user) {
        TestEntity test = testRepository.findById(testId)
                .orElseThrow(() -> new ResourceNotFoundException("Test not found: " + testId));

        if (test.getStatus() != TestStatus.PUBLISHED) {
            throw new BadRequestException("Test is not published");
        }

        List<TestQuestion> testQuestions = testQuestionRepository.findByTestIdWithQuestions(testId);
        if (testQuestions.isEmpty()) {
            throw new BadRequestException("Test has no questions");
        }

        var existingInProgress = attemptRepository.findByUserIdAndTestIdAndStatus(
                user.getId(), testId, AttemptStatus.IN_PROGRESS);
        if (existingInProgress.isPresent()) {
            Attempt existing = existingInProgress.get();
            Instant endsAt = computeEndsAt(existing);
            if (Instant.now(clock).isAfter(endsAt)) {
                gradingService.gradeAndSave(existing, endsAt);
            } else {
                throw new BadRequestException("You already have an active attempt in progress for this test (attemptId=" + existing.getId() + ")");
            }
        }

        Instant now = Instant.now(clock);
        Attempt attempt = new Attempt();
        attempt.setUser(user);
        attempt.setTest(test);
        attempt.setStartedAt(now);
        attempt.setStatus(AttemptStatus.IN_PROGRESS);
        Attempt saved = attemptRepository.save(attempt);

        return buildStartResponse(saved, testQuestions, Map.of());
    }

    @Transactional(readOnly = true)
    public StartAttemptResponse getAttemptState(Long attemptId, User user) {
        Attempt attempt = loadOwnedAttempt(attemptId, user);
        if (attempt.getStatus() == AttemptStatus.SUBMITTED) {
            throw new BadRequestException("Attempt already submitted");
        }

        List<TestQuestion> testQuestions = testQuestionRepository.findByTestIdWithQuestions(attempt.getTest().getId());
        List<AttemptAnswer> existingAnswers = attemptAnswerRepository.findByAttemptIdWithQuestionAndOption(attemptId);
        Map<Long, Long> selectedMap = new HashMap<>();
        for (AttemptAnswer aa : existingAnswers) {
            if (aa.getSelectedOption() != null) {
                selectedMap.put(aa.getQuestion().getId(), aa.getSelectedOption().getId());
            }
        }
        return buildStartResponse(attempt, testQuestions, selectedMap);
    }

    @Transactional
    public void saveAnswer(Long attemptId, SaveAnswerRequest request, User user) {
        Attempt attempt = loadOwnedAttempt(attemptId, user);
        if (attempt.getStatus() == AttemptStatus.SUBMITTED) {
            throw new BadRequestException("Attempt already submitted");
        }

        Instant endsAt = computeEndsAt(attempt);
        Instant now = Instant.now(clock);
        if (now.isAfter(endsAt.plusSeconds(GRACE_PERIOD_SECONDS))) {
            throw new BadRequestException("Time limit exceeded; answer cannot be saved");
        }

        boolean belongsToTest = testQuestionRepository.findByTestIdWithQuestions(attempt.getTest().getId())
                .stream()
                .anyMatch(tq -> tq.getQuestion().getId().equals(request.questionId()));
        if (!belongsToTest) {
            throw new BadRequestException("Question does not belong to this test");
        }

        Question question = questionRepository.findById(request.questionId())
                .orElseThrow(() -> new ResourceNotFoundException("Question not found: " + request.questionId()));

        Option selectedOption = null;
        if (request.optionId() != null) {
            selectedOption = optionRepository.findById(request.optionId())
                    .orElseThrow(() -> new ResourceNotFoundException("Option not found: " + request.optionId()));
            if (!selectedOption.getQuestion().getId().equals(question.getId())) {
                throw new BadRequestException("Option does not belong to the specified question");
            }
        }

        AttemptAnswer answer = attemptAnswerRepository
                .findByAttemptIdAndQuestionId(attemptId, question.getId())
                .orElseGet(() -> {
                    AttemptAnswer aa = new AttemptAnswer();
                    aa.setAttempt(attempt);
                    aa.setQuestion(question);
                    return aa;
                });

        answer.setSelectedOption(selectedOption);
        if (request.timeSpent() != null) {
            answer.setTimeSpentSec(request.timeSpent());
        }
        attemptAnswerRepository.save(answer);
    }

    @Transactional
    public AttemptResultResponse submitAttempt(Long attemptId, User user) {
        Attempt attempt = loadOwnedAttempt(attemptId, user);
        if (attempt.getStatus() == AttemptStatus.SUBMITTED) {
            throw new BadRequestException("Attempt already submitted");
        }

        Instant now = Instant.now(clock);
        Instant endsAt = computeEndsAt(attempt);
        Instant effectiveSubmitTime = now.isAfter(endsAt) ? endsAt : now;
        return gradingService.gradeAndSave(attempt, effectiveSubmitTime);
    }

    @Transactional
    public AttemptResultResponse getResult(Long attemptId, User user) {
        Attempt attempt = loadOwnedAttempt(attemptId, user);
        if (attempt.getStatus() == AttemptStatus.IN_PROGRESS) {
            Instant endsAt = computeEndsAt(attempt);
            if (Instant.now(clock).isAfter(endsAt)) {
                return gradingService.gradeAndSave(attempt, endsAt);
            }
            throw new BadRequestException("Attempt has not been submitted yet");
        }
        return gradingService.buildResult(attempt);
    }

    @Transactional(readOnly = true)
    public List<AttemptSummaryResponse> getMyAttempts(User user) {
        List<Attempt> attempts = attemptRepository.findByUserIdWithTestOrderByStartedAtDesc(user.getId());
        return attempts.stream().map(a -> {
            int totalQ = testQuestionRepository.countByTestId(a.getTest().getId());
            int correct = a.getCorrect() != null ? a.getCorrect() : 0;
            int wrong = a.getWrong() != null ? a.getWrong() : 0;
            int skipped = Math.max(0, totalQ - correct - wrong);
            double accuracy = totalQ > 0 ? Math.round((correct * 1000.0) / totalQ) / 10.0 : 0.0;
            BigDecimal maxScore = a.getTest().getMarksPerQ()
                    .multiply(BigDecimal.valueOf(totalQ))
                    .setScale(2, RoundingMode.HALF_UP);
            long timeTakenSec = (a.getStartedAt() != null && a.getSubmittedAt() != null)
                    ? Math.max(0, Duration.between(a.getStartedAt(), a.getSubmittedAt()).getSeconds())
                    : 0;
            return new AttemptSummaryResponse(
                    a.getId(),
                    a.getTest().getId(),
                    a.getTest().getTitle(),
                    a.getStartedAt(),
                    a.getSubmittedAt(),
                    a.getScore(),
                    maxScore,
                    correct,
                    wrong,
                    skipped,
                    accuracy,
                    timeTakenSec,
                    a.getStatus()
            );
        }).toList();
    }

    private Attempt loadOwnedAttempt(Long attemptId, User user) {
        Attempt attempt = attemptRepository.findByIdWithUserAndTest(attemptId)
                .orElseThrow(() -> new ResourceNotFoundException("Attempt not found: " + attemptId));
        if (!attempt.getUser().getId().equals(user.getId())) {
            throw new AccessDeniedException("You are not allowed to access another student's attempt");
        }
        return attempt;
    }

    private Instant computeEndsAt(Attempt attempt) {
        return attempt.getStartedAt().plus(Duration.ofMinutes(attempt.getTest().getDurationMin()));
    }

    private StartAttemptResponse buildStartResponse(
            Attempt attempt,
            List<TestQuestion> testQuestions,
            Map<Long, Long> selectedOptionByQId) {

        TestEntity test = attempt.getTest();
        Instant endsAt = computeEndsAt(attempt);

        List<AttemptQuestionResponse> questions = testQuestions.stream()
                .map(tq -> {
                    Question q = tq.getQuestion();
                    List<AttemptOptionResponse> opts = q.getOptions().stream()
                            .map(o -> new AttemptOptionResponse(o.getId(), o.getText()))
                            .toList();
                    return new AttemptQuestionResponse(
                            q.getId(),
                            tq.getPosition(),
                            q.getText(),
                            q.getTopic().getName(),
                            q.getDifficulty(),
                            opts,
                            selectedOptionByQId.get(q.getId())
                    );
                })
                .toList();

        return new StartAttemptResponse(
                attempt.getId(),
                test.getId(),
                test.getTitle(),
                test.getDurationMin(),
                test.getMarksPerQ(),
                test.getNegativeMarks(),
                attempt.getStartedAt(),
                endsAt,
                questions
        );
    }
}
