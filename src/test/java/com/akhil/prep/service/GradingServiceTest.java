package com.akhil.prep.service;

import com.akhil.prep.dto.response.AttemptResultResponse;
import com.akhil.prep.entity.*;
import com.akhil.prep.enums.AttemptStatus;
import com.akhil.prep.enums.Category;
import com.akhil.prep.enums.Difficulty;
import com.akhil.prep.enums.Role;
import com.akhil.prep.repository.AttemptAnswerRepository;
import com.akhil.prep.repository.AttemptRepository;
import com.akhil.prep.repository.TestQuestionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GradingServiceTest {

    @Mock
    private AttemptRepository attemptRepository;
    @Mock
    private AttemptAnswerRepository attemptAnswerRepository;
    @Mock
    private TestQuestionRepository testQuestionRepository;

    @InjectMocks
    private GradingService gradingService;

    @Test
    void grades10Correct2Wrong3SkippedWithNegativeMarkingTo9Point5() {
        TestEntity test = new TestEntity();
        test.setId(1L);
        test.setTitle("Placement Mock");
        test.setDurationMin(30);
        test.setMarksPerQ(new BigDecimal("1.00"));
        test.setNegativeMarks(new BigDecimal("0.25"));

        User student = new User("Akhil", "akhil@example.com", "hash", Role.STUDENT);
        student.setId(10L);

        Attempt attempt = new Attempt();
        attempt.setId(100L);
        attempt.setTest(test);
        attempt.setUser(student);
        attempt.setStartedAt(Instant.parse("2026-12-20T10:00:00Z"));
        attempt.setStatus(AttemptStatus.IN_PROGRESS);

        Topic topic = new Topic("Time and Work", Category.APTITUDE);
        topic.setId(1L);

        List<TestQuestion> testQuestions = new ArrayList<>();
        List<AttemptAnswer> answers = new ArrayList<>();

        for (int i = 1; i <= 15; i++) {
            Question q = new Question();
            q.setId((long) i);
            q.setTopic(topic);
            q.setDifficulty(Difficulty.EASY);
            q.setText("Question " + i);

            Option correctOpt = new Option("Correct", true);
            correctOpt.setId(i * 10L + 1);
            Option wrongOpt = new Option("Wrong", false);
            wrongOpt.setId(i * 10L + 2);
            q.addOption(correctOpt);
            q.addOption(wrongOpt);

            testQuestions.add(new TestQuestion(test, q, i));

            if (i <= 10) {
                AttemptAnswer aa = new AttemptAnswer();
                aa.setAttempt(attempt);
                aa.setQuestion(q);
                aa.setSelectedOption(correctOpt);
                answers.add(aa);
            } else if (i <= 12) {
                AttemptAnswer aa = new AttemptAnswer();
                aa.setAttempt(attempt);
                aa.setQuestion(q);
                aa.setSelectedOption(wrongOpt);
                answers.add(aa);
            }
            // 13..15 skipped (no AttemptAnswer row)
        }

        when(testQuestionRepository.findByTestIdWithQuestions(1L)).thenReturn(testQuestions);
        when(attemptAnswerRepository.findByAttemptIdWithQuestionAndOption(100L)).thenReturn(answers);
        when(attemptAnswerRepository.save(any(AttemptAnswer.class))).thenAnswer(inv -> inv.getArgument(0));
        when(attemptRepository.save(any(Attempt.class))).thenAnswer(inv -> inv.getArgument(0));

        AttemptResultResponse result = gradingService.gradeAndSave(attempt, Instant.parse("2026-12-20T10:20:00Z"));

        assertEquals(0, new BigDecimal("9.50").compareTo(result.score()));
        assertEquals(10, result.correct());
        assertEquals(2, result.wrong());
        assertEquals(3, result.skipped());
        assertEquals(AttemptStatus.SUBMITTED, attempt.getStatus());
    }

    @Test
    void gradesWithoutNegativeMarksWhenZero() {
        TestEntity test = new TestEntity();
        test.setId(2L);
        test.setTitle("No Negative");
        test.setDurationMin(10);
        test.setMarksPerQ(new BigDecimal("2.00"));
        test.setNegativeMarks(BigDecimal.ZERO);

        Attempt attempt = new Attempt();
        attempt.setId(200L);
        attempt.setTest(test);
        attempt.setStartedAt(Instant.parse("2026-12-20T10:00:00Z"));
        attempt.setStatus(AttemptStatus.IN_PROGRESS);

        Topic topic = new Topic("Java", Category.TECHNICAL);
        Question q1 = new Question();
        q1.setId(1L);
        q1.setTopic(topic);
        q1.setDifficulty(Difficulty.MEDIUM);
        q1.setText("Q1");
        Option c1 = new Option("A", true);
        c1.setId(11L);
        Option w1 = new Option("B", false);
        w1.setId(12L);
        q1.addOption(c1);
        q1.addOption(w1);

        Question q2 = new Question();
        q2.setId(2L);
        q2.setTopic(topic);
        q2.setDifficulty(Difficulty.MEDIUM);
        q2.setText("Q2");
        Option c2 = new Option("A", true);
        c2.setId(21L);
        Option w2 = new Option("B", false);
        w2.setId(22L);
        q2.addOption(c2);
        q2.addOption(w2);

        AttemptAnswer a1 = new AttemptAnswer();
        a1.setAttempt(attempt);
        a1.setQuestion(q1);
        a1.setSelectedOption(c1);

        AttemptAnswer a2 = new AttemptAnswer();
        a2.setAttempt(attempt);
        a2.setQuestion(q2);
        a2.setSelectedOption(w2);

        when(testQuestionRepository.findByTestIdWithQuestions(2L))
                .thenReturn(List.of(new TestQuestion(test, q1, 1), new TestQuestion(test, q2, 2)));
        when(attemptAnswerRepository.findByAttemptIdWithQuestionAndOption(200L)).thenReturn(List.of(a1, a2));
        when(attemptAnswerRepository.save(any(AttemptAnswer.class))).thenAnswer(inv -> inv.getArgument(0));
        when(attemptRepository.save(any(Attempt.class))).thenAnswer(inv -> inv.getArgument(0));

        AttemptResultResponse result = gradingService.gradeAndSave(attempt, Instant.parse("2026-12-20T10:05:00Z"));
        assertEquals(0, new BigDecimal("2.00").compareTo(result.score()));
        assertEquals(1, result.correct());
        assertEquals(1, result.wrong());
    }
}
