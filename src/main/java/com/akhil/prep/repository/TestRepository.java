package com.akhil.prep.repository;

import com.akhil.prep.entity.TestEntity;
import com.akhil.prep.enums.Category;
import com.akhil.prep.enums.Difficulty;
import com.akhil.prep.enums.TestStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface TestRepository extends JpaRepository<TestEntity, Long> {

    @Query(value = """
            SELECT DISTINCT t FROM TestEntity t
            WHERE t.status = :status
              AND (:category IS NULL OR EXISTS (
                  SELECT 1 FROM TestQuestion tq
                  JOIN tq.question q
                  JOIN q.topic tp
                  WHERE tq.test = t AND tp.category = :category
              ))
              AND (:difficulty IS NULL OR EXISTS (
                  SELECT 1 FROM TestQuestion tq
                  JOIN tq.question q
                  WHERE tq.test = t AND q.difficulty = :difficulty
              ))
            ORDER BY t.id DESC
            """,
            countQuery = """
            SELECT COUNT(DISTINCT t) FROM TestEntity t
            WHERE t.status = :status
              AND (:category IS NULL OR EXISTS (
                  SELECT 1 FROM TestQuestion tq
                  JOIN tq.question q
                  JOIN q.topic tp
                  WHERE tq.test = t AND tp.category = :category
              ))
              AND (:difficulty IS NULL OR EXISTS (
                  SELECT 1 FROM TestQuestion tq
                  JOIN tq.question q
                  WHERE tq.test = t AND q.difficulty = :difficulty
              ))
            """)
    Page<TestEntity> findPublishedFiltered(
            @Param("status") TestStatus status,
            @Param("category") Category category,
            @Param("difficulty") Difficulty difficulty,
            Pageable pageable);

    List<TestEntity> findAllByOrderByIdDesc();
}
