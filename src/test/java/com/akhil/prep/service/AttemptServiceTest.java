package com.akhil.prep.service;

import com.akhil.prep.dto.request.SaveAnswerRequest;
import com.akhil.prep.entity.Attempt;
import com.akhil.prep.entity.TestEntity;
import com.akhil.prep.entity.User;
import com.akhil.prep.enums.AttemptStatus;
import com.akhil.prep.enums.Role;
import com.akhil.prep.exception.BadRequestException;
import com.akhil.prep.repository.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AttemptServiceTest {

    @Mock private AttemptRepository attemptRepository;
    @Mock private AttemptAnswerRepository attemptAnswerRepository;
    @Mock private TestRepository testRepository;
    @Mock private TestQuestionRepository testQuestionRepository;
    @Mock private QuestionRepository questionRepository;
    @Mock private OptionRepository optionRepository;
    @Mock private GradingService gradingService;

    @Test
    void rejectsAnswerSavedAfterEndsAtPlus30Seconds() {
        // Test started at 10:00, duration 10 min -> endsAt = 10:10:00.
        // Current clock = 10:10:31 (past 30s grace).
        Clock lateClock = Clock.fixed(Instant.parse("2026-12-20T10:10:31Z"), ZoneOffset.UTC);
        AttemptService service = new AttemptService(
                attemptRepository, attemptAnswerRepository, testRepository,
                testQuestionRepository, questionRepository, optionRepository,
                gradingService, lateClock);

        User student = new User("Akhil", "akhil@example.com", "hash", Role.STUDENT);
        student.setId(5L);

        TestEntity test = new TestEntity();
        test.setId(1L);
        test.setDurationMin(10);

        Attempt attempt = new Attempt();
        attempt.setId(88L);
        attempt.setUser(student);
        attempt.setTest(test);
        attempt.setStartedAt(Instant.parse("2026-12-20T10:00:00Z"));
        attempt.setStatus(AttemptStatus.IN_PROGRESS);

        when(attemptRepository.findByIdWithUserAndTest(88L)).thenReturn(Optional.of(attempt));

        BadRequestException ex = assertThrows(BadRequestException.class, () ->
                service.saveAnswer(88L, new SaveAnswerRequest(1L, 10L, 5), student));
        assertTrue(ex.getMessage().contains("Time limit exceeded"));
    }

    @Test
    void rejectsSecondSubmitOfSameAttempt() {
        Clock clock = Clock.fixed(Instant.parse("2026-12-20T10:05:00Z"), ZoneOffset.UTC);
        AttemptService service = new AttemptService(
                attemptRepository, attemptAnswerRepository, testRepository,
                testQuestionRepository, questionRepository, optionRepository,
                gradingService, clock);

        User student = new User("Akhil", "akhil@example.com", "hash", Role.STUDENT);
        student.setId(5L);

        Attempt attempt = new Attempt();
        attempt.setId(88L);
        attempt.setUser(student);
        attempt.setStatus(AttemptStatus.SUBMITTED);

        when(attemptRepository.findByIdWithUserAndTest(88L)).thenReturn(Optional.of(attempt));

        BadRequestException ex = assertThrows(BadRequestException.class, () ->
                service.submitAttempt(88L, student));
        assertTrue(ex.getMessage().contains("already submitted"));
    }
}
