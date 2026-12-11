package com.akhil.prep.service;

import com.akhil.prep.dto.response.AnalyticsDashboardResponse;
import com.akhil.prep.dto.response.TopicAccuracyResponse;
import com.akhil.prep.entity.Attempt;
import com.akhil.prep.entity.User;
import com.akhil.prep.enums.AttemptStatus;
import com.akhil.prep.repository.AttemptAnswerRepository;
import com.akhil.prep.repository.AttemptRepository;
import com.akhil.prep.repository.TestQuestionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class AnalyticsService {

    private final AttemptAnswerRepository attemptAnswerRepository;
    private final AttemptRepository attemptRepository;
    private final TestQuestionRepository testQuestionRepository;

    public AnalyticsService(
            AttemptAnswerRepository attemptAnswerRepository,
            AttemptRepository attemptRepository,
            TestQuestionRepository testQuestionRepository) {
        this.attemptAnswerRepository = attemptAnswerRepository;
        this.attemptRepository = attemptRepository;
        this.testQuestionRepository = testQuestionRepository;
    }

    @Transactional(readOnly = true)
    public AnalyticsDashboardResponse getTopicAnalytics(User user) {
        List<TopicAccuracyResponse> topics = attemptAnswerRepository.findTopicAccuracyByUserId(user.getId())
                .stream()
                .map(p -> new TopicAccuracyResponse(
                        p.getTopicId(),
                        p.getTopic(),
                        p.getCategory(),
                        p.getAttempted(),
                        p.getCorrect(),
                        p.getAccuracy() != null ? p.getAccuracy() : 0.0
                ))
                .toList();

        List<TopicAccuracyResponse> weakest = topics.stream().limit(3).toList();

        List<Attempt> submitted = attemptRepository.findByUserIdWithTestOrderByStartedAtDesc(user.getId())
                .stream()
                .filter(a -> a.getStatus() == AttemptStatus.SUBMITTED)
                .toList();

        BigDecimal bestScore = BigDecimal.ZERO;
        double accuracySum = 0.0;
        for (Attempt a : submitted) {
            if (a.getScore() != null && a.getScore().compareTo(bestScore) > 0) {
                bestScore = a.getScore();
            }
            int totalQ = testQuestionRepository.countByTestId(a.getTest().getId());
            int correct = a.getCorrect() != null ? a.getCorrect() : 0;
            if (totalQ > 0) {
                accuracySum += (correct * 100.0) / totalQ;
            }
        }
        double averageAccuracy = submitted.isEmpty()
                ? 0.0
                : Math.round((accuracySum / submitted.size()) * 10.0) / 10.0;

        return new AnalyticsDashboardResponse(
                submitted.size(),
                averageAccuracy,
                bestScore,
                topics,
                weakest
        );
    }
}
