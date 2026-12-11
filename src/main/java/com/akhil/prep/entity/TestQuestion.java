package com.akhil.prep.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "test_questions")
public class TestQuestion {

    @EmbeddedId
    private TestQuestionId id;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("testId")
    @JoinColumn(name = "test_id")
    private TestEntity test;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("questionId")
    @JoinColumn(name = "question_id")
    private Question question;

    @Column(nullable = false)
    private Integer position;

    public TestQuestion() {}

    public TestQuestion(TestEntity test, Question question, Integer position) {
        this.id = new TestQuestionId(test.getId(), question.getId());
        this.test = test;
        this.question = question;
        this.position = position;
    }

    public TestQuestionId getId() { return id; }
    public void setId(TestQuestionId id) { this.id = id; }

    public TestEntity getTest() { return test; }
    public void setTest(TestEntity test) { this.test = test; }

    public Question getQuestion() { return question; }
    public void setQuestion(Question question) { this.question = question; }

    public Integer getPosition() { return position; }
    public void setPosition(Integer position) { this.position = position; }
}
