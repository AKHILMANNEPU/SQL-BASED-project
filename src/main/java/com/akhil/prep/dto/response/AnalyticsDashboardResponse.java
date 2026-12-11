package com.akhil.prep.dto.response;

import java.math.BigDecimal;
import java.util.List;

public record AnalyticsDashboardResponse(
        int totalAttempts,
        double averageAccuracy,
        BigDecimal bestScore,
        List<TopicAccuracyResponse> topics,
        List<TopicAccuracyResponse> weakestTopics
) {}
