package com.akhil.prep.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;
import java.util.Objects;

@Embeddable
public class TestQuestionId implements Serializable {

    @Column(name = "test_id")
    private Long testId;

    @Column(name = "question_id")
    private Long questionId;

    public TestQuestionId() {}

    public TestQuestionId(Long testId, Long questionId) {
        this.testId = testId;
        this.questionId = questionId;
    }

    public Long getTestId() { return testId; }
    public void setTestId(Long testId) { this.testId = testId; }

    public Long getQuestionId() { return questionId; }
    public void setQuestionId(Long questionId) { this.questionId = questionId; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof TestQuestionId that)) return false;
        return Objects.equals(testId, that.testId) && Objects.equals(questionId, that.questionId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(testId, questionId);
    }
}
