package com.akhil.prep.repository;

import com.akhil.prep.entity.AttemptAnswer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface AttemptAnswerRepository extends JpaRepository<AttemptAnswer, Long> {

    Optional<AttemptAnswer> findByAttemptIdAndQuestionId(Long attemptId, Long questionId);

    @Query("""
            SELECT aa FROM AttemptAnswer aa
            JOIN FETCH aa.question q
            LEFT JOIN FETCH aa.selectedOption so
            WHERE aa.attempt.id = :attemptId
            """)
    List<AttemptAnswer> findByAttemptIdWithQuestionAndOption(@Param("attemptId") Long attemptId);

    boolean existsByQuestionId(Long questionId);

    @Query(value = """
            SELECT t.id AS topicId,
                   t.name AS topic,
                   t.category AS category,
                   COUNT(*) AS attempted,
                   SUM(CASE WHEN aa.is_correct = TRUE THEN 1 ELSE 0 END) AS correct,
                   ROUND(100.0 * SUM(CASE WHEN aa.is_correct = TRUE THEN 1 ELSE 0 END) / COUNT(*), 1) AS accuracy
            FROM attempt_answers aa
            JOIN attempts a  ON a.id = aa.attempt_id
            JOIN questions q ON q.id = aa.question_id
            JOIN topics t    ON t.id = q.topic_id
            WHERE a.user_id = :userId
              AND a.status = 'SUBMITTED'
              AND aa.selected_option_id IS NOT NULL
            GROUP BY t.id, t.name, t.category
            ORDER BY accuracy ASC, attempted DESC
            """, nativeQuery = true)
    List<TopicAccuracyProjection> findTopicAccuracyByUserId(@Param("userId") Long userId);

    @Query(value = """
            SELECT q.id AS questionId,
                   q.text AS questionText,
                   t.name AS topicName,
                   COUNT(aa.id) AS totalAnswered,
                   SUM(CASE WHEN aa.is_correct = TRUE THEN 1 ELSE 0 END) AS correctCount,
                   ROUND(100.0 * SUM(CASE WHEN aa.is_correct = TRUE THEN 1 ELSE 0 END) / COUNT(aa.id), 1) AS accuracy
            FROM attempt_answers aa
            JOIN attempts a  ON a.id = aa.attempt_id
            JOIN questions q ON q.id = aa.question_id
            JOIN topics t    ON t.id = q.topic_id
            WHERE a.test_id = :testId
              AND a.status = 'SUBMITTED'
              AND aa.selected_option_id IS NOT NULL
            GROUP BY q.id, q.text, t.name
            ORDER BY accuracy ASC, totalAnswered DESC
            """, nativeQuery = true)
    List<HardestQuestionProjection> findHardestQuestionsByTestId(@Param("testId") Long testId);

    interface TopicAccuracyProjection {
        Long getTopicId();
        String getTopic();
        String getCategory();
        Long getAttempted();
        Long getCorrect();
        Double getAccuracy();
    }

    interface HardestQuestionProjection {
        Long getQuestionId();
        String getQuestionText();
        String getTopicName();
        Long getTotalAnswered();
        Long getCorrectCount();
        Double getAccuracy();
    }
}
