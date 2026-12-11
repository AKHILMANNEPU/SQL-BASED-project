package com.akhil.prep.dto.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record StartAttemptResponse(
        Long attemptId,
        Long testId,
        String testTitle,
        Integer durationMin,
        BigDecimal marksPerQ,
        BigDecimal negativeMarks,
        Instant startedAt,
        Instant endsAt,
        List<AttemptQuestionResponse> questions
) {}
