package com.akhil.prep.dto.response;

import java.math.BigDecimal;
import java.util.List;

public record TestStatsResponse(
        Long testId,
        String testTitle,
        long totalAttempts,
        BigDecimal averageScore,
        BigDecimal highestScore,
        long averageTimeSec,
        List<HardestQuestionResponse> hardestQuestions
) {}
