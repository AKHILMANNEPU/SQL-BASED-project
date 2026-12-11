package com.akhil.prep.dto.response;

public record HardestQuestionResponse(
        Long questionId,
        String questionText,
        String topicName,
        long totalAnswered,
        long correctCount,
        double accuracy
) {}
