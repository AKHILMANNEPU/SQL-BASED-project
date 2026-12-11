package com.akhil.prep.repository;

import com.akhil.prep.entity.TestQuestion;
import com.akhil.prep.entity.TestQuestionId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface TestQuestionRepository extends JpaRepository<TestQuestion, TestQuestionId> {

    @Query("""
            SELECT tq FROM TestQuestion tq
            JOIN FETCH tq.question q
            JOIN FETCH q.topic tp
            WHERE tq.test.id = :testId
            ORDER BY tq.position ASC
            """)
    List<TestQuestion> findByTestIdWithQuestions(@Param("testId") Long testId);

    int countByTestId(Long testId);

    boolean existsByQuestionId(Long questionId);

    @Query("SELECT COALESCE(MAX(tq.position), 0) FROM TestQuestion tq WHERE tq.test.id = :testId")
    int findMaxPositionByTestId(@Param("testId") Long testId);

    void deleteByTestIdAndQuestionId(Long testId, Long questionId);
}
