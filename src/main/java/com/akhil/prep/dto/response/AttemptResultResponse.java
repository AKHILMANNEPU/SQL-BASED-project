package com.akhil.prep.dto.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record AttemptResultResponse(
        Long attemptId,
        Long testId,
        String testTitle,
        Instant startedAt,
        Instant submittedAt,
        BigDecimal score,
        BigDecimal maxScore,
        int correct,
        int wrong,
        int skipped,
        double accuracy,
        long timeTakenSec,
        BigDecimal marksPerQ,
        BigDecimal negativeMarks,
        List<QuestionReviewResponse> questions
) {}
