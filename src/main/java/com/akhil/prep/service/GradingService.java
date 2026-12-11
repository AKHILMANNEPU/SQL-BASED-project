package com.akhil.prep.service;

import com.akhil.prep.dto.response.AttemptResultResponse;
import com.akhil.prep.dto.response.QuestionReviewResponse;
import com.akhil.prep.dto.response.ReviewOptionResponse;
import com.akhil.prep.entity.Attempt;
import com.akhil.prep.entity.AttemptAnswer;
import com.akhil.prep.entity.Option;
import com.akhil.prep.entity.Question;
import com.akhil.prep.entity.TestEntity;
import com.akhil.prep.entity.TestQuestion;
import com.akhil.prep.enums.AttemptStatus;
import com.akhil.prep.repository.AttemptAnswerRepository;
import com.akhil.prep.repository.AttemptRepository;
import com.akhil.prep.repository.TestQuestionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class GradingService {

    private final AttemptRepository attemptRepository;
    private final AttemptAnswerRepository attemptAnswerRepository;
    private final TestQuestionRepository testQuestionRepository;

    public GradingService(
            AttemptRepository attemptRepository,
            AttemptAnswerRepository attemptAnswerRepository,
            TestQuestionRepository testQuestionRepository) {
        this.attemptRepository = attemptRepository;
        this.attemptAnswerRepository = attemptAnswerRepository;
        this.testQuestionRepository = testQuestionRepository;
    }

    @Transactional
    public AttemptResultResponse gradeAndSave(Attempt attempt, Instant submittedAt) {
        TestEntity test = attempt.getTest();
        List<TestQuestion> testQuestions = testQuestionRepository.findByTestIdWithQuestions(test.getId());
        List<AttemptAnswer> answers = attemptAnswerRepository.findByAttemptIdWithQuestionAndOption(attempt.getId());

        Map<Long, AttemptAnswer> answerByQId = new HashMap<>();
        for (AttemptAnswer aa : answers) {
            answerByQId.put(aa.getQuestion().getId(), aa);
        }

        int correctCount = 0;
        int wrongCount = 0;
        for (TestQuestion tq : testQuestions) {
            AttemptAnswer aa = answerByQId.get(tq.getQuestion().getId());
            if (aa != null && aa.getSelectedOption() != null) {
                boolean isCorrect = aa.getSelectedOption().isCorrect();
                aa.setIsCorrect(isCorrect);
                if (isCorrect) {
                    correctCount++;
                } else {
                    wrongCount++;
                }
                attemptAnswerRepository.save(aa);
            } else if (aa != null) {
                aa.setIsCorrect(null);
                attemptAnswerRepository.save(aa);
            }
        }

        BigDecimal marksPerQ = test.getMarksPerQ();
        BigDecimal negativeMarks = test.getNegativeMarks() != null ? test.getNegativeMarks() : BigDecimal.ZERO;
        BigDecimal score = marksPerQ.multiply(BigDecimal.valueOf(correctCount))
                .subtract(negativeMarks.multiply(BigDecimal.valueOf(wrongCount)))
                .setScale(2, RoundingMode.HALF_UP);

        attempt.setCorrect(correctCount);
        attempt.setWrong(wrongCount);
        attempt.setScore(score);
        attempt.setSubmittedAt(submittedAt);
        attempt.setStatus(AttemptStatus.SUBMITTED);
        attemptRepository.save(attempt);

        return buildResult(attempt, testQuestions, answerByQId);
    }

    @Transactional(readOnly = true)
    public AttemptResultResponse buildResult(Attempt attempt) {
        List<TestQuestion> testQuestions = testQuestionRepository.findByTestIdWithQuestions(attempt.getTest().getId());
        List<AttemptAnswer> answers = attemptAnswerRepository.findByAttemptIdWithQuestionAndOption(attempt.getId());
        Map<Long, AttemptAnswer> answerByQId = new HashMap<>();
        for (AttemptAnswer aa : answers) {
            answerByQId.put(aa.getQuestion().getId(), aa);
        }
        return buildResult(attempt, testQuestions, answerByQId);
    }

    private AttemptResultResponse buildResult(
            Attempt attempt,
            List<TestQuestion> testQuestions,
            Map<Long, AttemptAnswer> answerByQId) {

        TestEntity test = attempt.getTest();
        int totalQ = testQuestions.size();
        int correct = attempt.getCorrect() != null ? attempt.getCorrect() : 0;
        int wrong = attempt.getWrong() != null ? attempt.getWrong() : 0;
        int skipped = Math.max(0, totalQ - correct - wrong);

        double accuracy = totalQ > 0 ? Math.round((correct * 1000.0) / totalQ) / 10.0 : 0.0;
        BigDecimal maxScore = test.getMarksPerQ().multiply(BigDecimal.valueOf(totalQ)).setScale(2, RoundingMode.HALF_UP);
        long timeTakenSec = (attempt.getStartedAt() != null && attempt.getSubmittedAt() != null)
                ? Math.max(0, Duration.between(attempt.getStartedAt(), attempt.getSubmittedAt()).getSeconds())
                : 0;

        List<QuestionReviewResponse> reviews = new ArrayList<>();
        for (TestQuestion tq : testQuestions) {
            Question q = tq.getQuestion();
            AttemptAnswer aa = answerByQId.get(q.getId());
            Long selectedOptionId = (aa != null && aa.getSelectedOption() != null) ? aa.getSelectedOption().getId() : null;
            boolean isSkipped = selectedOptionId == null;
            boolean isCorrect = aa != null && Boolean.TRUE.equals(aa.getIsCorrect());

            Long correctOptionId = null;
            List<ReviewOptionResponse> opts = new ArrayList<>();
            for (Option o : q.getOptions()) {
                if (o.isCorrect()) {
                    correctOptionId = o.getId();
                }
                opts.add(new ReviewOptionResponse(o.getId(), o.getText(), o.isCorrect()));
            }

            reviews.add(new QuestionReviewResponse(
                    q.getId(),
                    tq.getPosition(),
                    q.getText(),
                    q.getTopic().getName(),
                    q.getDifficulty(),
                    selectedOptionId,
                    correctOptionId,
                    isCorrect,
                    isSkipped,
                    q.getExplanation(),
                    opts
            ));
        }

        return new AttemptResultResponse(
                attempt.getId(),
                test.getId(),
                test.getTitle(),
                attempt.getStartedAt(),
                attempt.getSubmittedAt(),
                attempt.getScore(),
                maxScore,
                correct,
                wrong,
                skipped,
                accuracy,
                timeTakenSec,
                test.getMarksPerQ(),
                test.getNegativeMarks(),
                reviews
        );
    }
}
