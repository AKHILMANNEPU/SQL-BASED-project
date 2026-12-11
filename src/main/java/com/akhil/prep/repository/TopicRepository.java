package com.akhil.prep.repository;

import com.akhil.prep.entity.Topic;
import com.akhil.prep.enums.Category;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TopicRepository extends JpaRepository<Topic, Long> {
    Optional<Topic> findByNameIgnoreCaseAndCategory(String name, Category category);
    List<Topic> findAllByOrderByCategoryAscNameAsc();
    List<Topic> findByCategoryOrderByNameAsc(Category category);
}
