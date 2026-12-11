package com.akhil.prep.repository;

import com.akhil.prep.entity.Question;
import com.akhil.prep.enums.Category;
import com.akhil.prep.enums.Difficulty;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface QuestionRepository extends JpaRepository<Question, Long> {

    @Query("""
            SELECT DISTINCT q FROM Question q
            JOIN FETCH q.topic t
            LEFT JOIN FETCH q.options
            WHERE q.id = :id
            """)
    Optional<Question> findByIdWithTopicAndOptions(@Param("id") Long id);

    @Query(value = """
            SELECT q FROM Question q
            JOIN FETCH q.topic t
            WHERE (:topicId IS NULL OR t.id = :topicId)
              AND (:category IS NULL OR t.category = :category)
              AND (:difficulty IS NULL OR q.difficulty = :difficulty)
            ORDER BY q.id DESC
            """,
            countQuery = """
            SELECT COUNT(q) FROM Question q
            JOIN q.topic t
            WHERE (:topicId IS NULL OR t.id = :topicId)
              AND (:category IS NULL OR t.category = :category)
              AND (:difficulty IS NULL OR q.difficulty = :difficulty)
            """)
    Page<Question> searchQuestions(
            @Param("topicId") Long topicId,
            @Param("category") Category category,
            @Param("difficulty") Difficulty difficulty,
            Pageable pageable);

    @Query("""
            SELECT q FROM Question q
            JOIN q.topic t
            WHERE (:topicId IS NULL OR t.id = :topicId)
              AND (:category IS NULL OR t.category = :category)
              AND (:difficulty IS NULL OR q.difficulty = :difficulty)
            """)
    List<Question> findMatchingQuestions(
            @Param("topicId") Long topicId,
            @Param("category") Category category,
            @Param("difficulty") Difficulty difficulty);
}
