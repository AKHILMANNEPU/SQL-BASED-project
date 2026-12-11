package com.akhil.prep.dto.response;

import com.akhil.prep.enums.AttemptStatus;
import java.math.BigDecimal;
import java.time.Instant;

public record AttemptSummaryResponse(
        Long attemptId,
        Long testId,
        String testTitle,
        Instant startedAt,
        Instant submittedAt,
        BigDecimal score,
        BigDecimal maxScore,
        Integer correct,
        Integer wrong,
        Integer skipped,
        Double accuracy,
        Long timeTakenSec,
        AttemptStatus status
) {}
