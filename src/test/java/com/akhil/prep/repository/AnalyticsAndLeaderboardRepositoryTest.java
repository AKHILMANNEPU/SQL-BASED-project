package com.akhil.prep.repository;

import com.akhil.prep.entity.*;
import com.akhil.prep.enums.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
class AnalyticsAndLeaderboardRepositoryTest {

    @Autowired private UserRepository userRepository;
    @Autowired private TopicRepository topicRepository;
    @Autowired private QuestionRepository questionRepository;
    @Autowired private TestRepository testRepository;
    @Autowired private TestQuestionRepository testQuestionRepository;
    @Autowired private AttemptRepository attemptRepository;
    @Autowired private AttemptAnswerRepository attemptAnswerRepository;

    @Test
    void topicAccuracyReturnsWeakestTopicsFirstAndLeaderboardSortsByScore() {
        User student1 = userRepository.save(new User("Student One", "s1@test.com", "hash", Role.STUDENT));
        User student2 = userRepository.save(new User("Student Two", "s2@test.com", "hash", Role.STUDENT));

        Topic weakTopic = topicRepository.findByNameIgnoreCaseAndCategory("Time and Work", Category.APTITUDE)
                .orElseGet(() -> topicRepository.save(new Topic("Time and Work", Category.APTITUDE)));
        Topic strongTopic = topicRepository.findByNameIgnoreCaseAndCategory("Java & OOP Concepts", Category.TECHNICAL)
                .orElseGet(() -> topicRepository.save(new Topic("Java & OOP Concepts", Category.TECHNICAL)));

        Question qWeak = new Question();
        qWeak.setTopic(weakTopic);
        qWeak.setDifficulty(Difficulty.EASY);
        qWeak.setText("Weak Q");
        Option qwRight = new Option("A", true);
        Option qwWrong = new Option("B", false);
        qWeak.addOption(qwRight);
        qWeak.addOption(qwWrong);
        qWeak.addOption(new Option("C", false));
        qWeak.addOption(new Option("D", false));
        qWeak = questionRepository.save(qWeak);

        Question qStrong = new Question();
        qStrong.setTopic(strongTopic);
        qStrong.setDifficulty(Difficulty.EASY);
        qStrong.setText("Strong Q");
        Option qsRight = new Option("A", true);
        Option qsWrong = new Option("B", false);
        qStrong.addOption(qsRight);
        qStrong.addOption(qsWrong);
        qStrong.addOption(new Option("C", false));
        qStrong.addOption(new Option("D", false));
        qStrong = questionRepository.save(qStrong);

        TestEntity test = new TestEntity();
        test.setTitle("Repo Test");
        test.setDurationMin(10);
        test.setMarksPerQ(BigDecimal.ONE);
        test.setNegativeMarks(BigDecimal.ZERO);
        test.setStatus(TestStatus.PUBLISHED);
        test = testRepository.save(test);

        testQuestionRepository.save(new TestQuestion(test, qWeak, 1));
        testQuestionRepository.save(new TestQuestion(test, qStrong, 2));

        Attempt a1 = new Attempt();
        a1.setUser(student1);
        a1.setTest(test);
        a1.setStartedAt(Instant.parse("2026-12-20T10:00:00Z"));
        a1.setSubmittedAt(Instant.parse("2026-12-20T10:05:00Z"));
        a1.setScore(new BigDecimal("1.00"));
        a1.setCorrect(1);
        a1.setWrong(1);
        a1.setStatus(AttemptStatus.SUBMITTED);
        a1 = attemptRepository.save(a1);

        AttemptAnswer aa1 = new AttemptAnswer();
        aa1.setAttempt(a1);
        aa1.setQuestion(qWeak);
        aa1.setSelectedOption(qWeak.getOptions().get(1)); // wrong
        aa1.setIsCorrect(false);
        attemptAnswerRepository.save(aa1);

        AttemptAnswer aa2 = new AttemptAnswer();
        aa2.setAttempt(a1);
        aa2.setQuestion(qStrong);
        aa2.setSelectedOption(qStrong.getOptions().get(0)); // correct
        aa2.setIsCorrect(true);
        attemptAnswerRepository.save(aa2);

        Attempt a2 = new Attempt();
        a2.setUser(student2);
        a2.setTest(test);
        a2.setStartedAt(Instant.parse("2026-12-20T10:00:00Z"));
        a2.setSubmittedAt(Instant.parse("2026-12-20T10:03:00Z"));
        a2.setScore(new BigDecimal("2.00"));
        a2.setCorrect(2);
        a2.setWrong(0);
        a2.setStatus(AttemptStatus.SUBMITTED);
        attemptRepository.save(a2);

        List<AttemptAnswerRepository.TopicAccuracyProjection> acc =
                attemptAnswerRepository.findTopicAccuracyByUserId(student1.getId());
        assertEquals(2, acc.size());
        assertEquals("Time and Work", acc.get(0).getTopic());
        assertEquals(0.0, acc.get(0).getAccuracy());
        assertEquals("Java & OOP Concepts", acc.get(1).getTopic());
        assertEquals(100.0, acc.get(1).getAccuracy());

        List<Attempt> lb = attemptRepository.findSubmittedByTestIdOrderByScoreDesc(test.getId());
        assertEquals(2, lb.size());
        assertEquals("Student Two", lb.get(0).getUser().getName());
    }
}
