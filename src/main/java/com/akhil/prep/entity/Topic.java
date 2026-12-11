package com.akhil.prep.entity;

import com.akhil.prep.enums.Category;
import jakarta.persistence.*;

@Entity
@Table(name = "topics", uniqueConstraints = @UniqueConstraint(columnNames = {"name", "category"}))
public class Topic {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "ENUM('APTITUDE','REASONING','VERBAL','TECHNICAL')")
    private Category category;

    public Topic() {}

    public Topic(String name, Category category) {
        this.name = name;
        this.category = category;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public Category getCategory() { return category; }
    public void setCategory(Category category) { this.category = category; }
}
