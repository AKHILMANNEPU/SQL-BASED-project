package com.akhil.prep.service;

import com.akhil.prep.dto.response.LeaderboardEntryResponse;
import com.akhil.prep.entity.Attempt;
import com.akhil.prep.entity.User;
import com.akhil.prep.exception.ResourceNotFoundException;
import com.akhil.prep.repository.AttemptRepository;
import com.akhil.prep.repository.TestRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class LeaderboardService {

    private static final int LEADERBOARD_LIMIT = 50;

    private final AttemptRepository attemptRepository;
    private final TestRepository testRepository;

    public LeaderboardService(AttemptRepository attemptRepository, TestRepository testRepository) {
        this.attemptRepository = attemptRepository;
        this.testRepository = testRepository;
    }

    @Transactional(readOnly = true)
    public List<LeaderboardEntryResponse> getTestLeaderboard(Long testId, User currentUser) {
        if (!testRepository.existsById(testId)) {
            throw new ResourceNotFoundException("Test not found: " + testId);
        }

        List<Attempt> attempts = attemptRepository.findSubmittedByTestIdOrderByScoreDesc(testId);
        Map<Long, Attempt> bestByUser = new HashMap<>();
        for (Attempt a : attempts) {
            Long uid = a.getUser().getId();
            Attempt prev = bestByUser.get(uid);
            if (prev == null || isBetterAttempt(a, prev)) {
                bestByUser.put(uid, a);
            }
        }

        List<Attempt> sorted = bestByUser.values().stream()
                .sorted((a, b) -> {
                    int scoreCmp = safeScore(b).compareTo(safeScore(a));
                    if (scoreCmp != 0) return scoreCmp;
                    return Long.compare(timeTakenSec(a), timeTakenSec(b));
                })
                .limit(LEADERBOARD_LIMIT)
                .toList();

        List<LeaderboardEntryResponse> result = new ArrayList<>();
        int rank = 1;
        for (Attempt a : sorted) {
            result.add(new LeaderboardEntryResponse(
                    rank++,
                    a.getUser().getId(),
                    a.getUser().getName(),
                    a.getTest().getId(),
                    a.getTest().getTitle(),
                    safeScore(a),
                    timeTakenSec(a),
                    1,
                    a.getUser().getId().equals(currentUser.getId())
            ));
        }
        return result;
    }

    @Transactional(readOnly = true)
    public List<LeaderboardEntryResponse> getOverallLeaderboard(User currentUser) {
        List<Attempt> allSubmitted = attemptRepository.findAllSubmittedWithUserAndTest();

        // Best attempt per (userId, testId)
        Map<Long, Map<Long, Attempt>> bestPerUserTest = new HashMap<>();
        Map<Long, String> userNames = new HashMap<>();
        for (Attempt a : allSubmitted) {
            Long uid = a.getUser().getId();
            userNames.put(uid, a.getUser().getName());
            Map<Long, Attempt> byTest = bestPerUserTest.computeIfAbsent(uid, k -> new HashMap<>());
            Long tid = a.getTest().getId();
            Attempt prev = byTest.get(tid);
            if (prev == null || isBetterAttempt(a, prev)) {
                byTest.put(tid, a);
            }
        }

        record OverallRow(Long userId, String name, BigDecimal totalScore, long totalTimeSec, int testsTaken) {}

        List<OverallRow> rows = new ArrayList<>();
        for (Map.Entry<Long, Map<Long, Attempt>> entry : bestPerUserTest.entrySet()) {
            Long uid = entry.getKey();
            BigDecimal totalScore = BigDecimal.ZERO;
            long totalTime = 0;
            for (Attempt best : entry.getValue().values()) {
                totalScore = totalScore.add(safeScore(best));
                totalTime += timeTakenSec(best);
            }
            rows.add(new OverallRow(uid, userNames.get(uid), totalScore, totalTime, entry.getValue().size()));
        }

        rows.sort(Comparator.comparing(OverallRow::totalScore).reversed()
                .thenComparingLong(OverallRow::totalTimeSec));

        List<LeaderboardEntryResponse> result = new ArrayList<>();
        int rank = 1;
        for (OverallRow r : rows.stream().limit(LEADERBOARD_LIMIT).toList()) {
            result.add(new LeaderboardEntryResponse(
                    rank++,
                    r.userId(),
                    r.name(),
                    null,
                    "All Tests",
                    r.totalScore(),
                    r.totalTimeSec(),
                    r.testsTaken(),
                    r.userId().equals(currentUser.getId())
            ));
        }
        return result;
    }

    private boolean isBetterAttempt(Attempt candidate, Attempt existing) {
        int cmp = safeScore(candidate).compareTo(safeScore(existing));
        if (cmp != 0) return cmp > 0;
        return timeTakenSec(candidate) < timeTakenSec(existing);
    }

    private BigDecimal safeScore(Attempt a) {
        return a.getScore() != null ? a.getScore() : BigDecimal.ZERO;
    }

    private long timeTakenSec(Attempt a) {
        if (a.getStartedAt() == null || a.getSubmittedAt() == null) return Long.MAX_VALUE;
        return Math.max(0, Duration.between(a.getStartedAt(), a.getSubmittedAt()).getSeconds());
    }
}
