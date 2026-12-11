package com.akhil.prep.repository;

import com.akhil.prep.entity.Option;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OptionRepository extends JpaRepository<Option, Long> {
    List<Option> findByQuestionIdOrderByIdAsc(Long questionId);
}
