package com.akhil.prep.dto.response;

public record TopicAccuracyResponse(
        Long topicId,
        String topic,
        String category,
        long attempted,
        long correct,
        double accuracy
) {}
