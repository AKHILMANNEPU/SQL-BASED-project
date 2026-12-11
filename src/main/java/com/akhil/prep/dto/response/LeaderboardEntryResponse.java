package com.akhil.prep.dto.response;

import java.math.BigDecimal;

public record LeaderboardEntryResponse(
        int rank,
        Long userId,
        String studentName,
        Long testId,
        String testTitle,
        BigDecimal score,
        long timeTakenSec,
        int testsTaken,
        boolean currentUser
) {}
