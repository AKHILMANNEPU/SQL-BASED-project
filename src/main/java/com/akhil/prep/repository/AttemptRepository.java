package com.akhil.prep.repository;

import com.akhil.prep.entity.Attempt;
import com.akhil.prep.enums.AttemptStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface AttemptRepository extends JpaRepository<Attempt, Long> {

    Optional<Attempt> findByUserIdAndTestIdAndStatus(Long userId, Long testId, AttemptStatus status);

    @Query("""
            SELECT a FROM Attempt a
            JOIN FETCH a.test t
            WHERE a.user.id = :userId
            ORDER BY a.startedAt DESC
            """)
    List<Attempt> findByUserIdWithTestOrderByStartedAtDesc(@Param("userId") Long userId);

    @Query("""
            SELECT a FROM Attempt a
            JOIN FETCH a.user u
            JOIN FETCH a.test t
            WHERE a.id = :id
            """)
    Optional<Attempt> findByIdWithUserAndTest(@Param("id") Long id);

    @Query("""
            SELECT a FROM Attempt a
            JOIN FETCH a.user u
            WHERE a.test.id = :testId AND a.status = 'SUBMITTED'
            ORDER BY a.score DESC, a.submittedAt ASC
            """)
    List<Attempt> findSubmittedByTestIdOrderByScoreDesc(@Param("testId") Long testId);

    @Query("""
            SELECT a FROM Attempt a
            JOIN FETCH a.user u
            JOIN FETCH a.test t
            WHERE a.status = 'SUBMITTED'
            """)
    List<Attempt> findAllSubmittedWithUserAndTest();

    long countByTestIdAndStatus(Long testId, AttemptStatus status);
}
