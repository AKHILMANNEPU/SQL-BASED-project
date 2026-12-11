package com.akhil.prep.service;

import com.akhil.prep.dto.request.OptionRequest;
import com.akhil.prep.dto.request.QuestionRequest;
import com.akhil.prep.dto.response.AdminOptionResponse;
import com.akhil.prep.dto.response.AdminQuestionResponse;
import com.akhil.prep.entity.Option;
import com.akhil.prep.entity.Question;
import com.akhil.prep.entity.Topic;
import com.akhil.prep.entity.User;
import com.akhil.prep.enums.Category;
import com.akhil.prep.enums.Difficulty;
import com.akhil.prep.exception.BadRequestException;
import com.akhil.prep.exception.ResourceNotFoundException;
import com.akhil.prep.repository.AttemptAnswerRepository;
import com.akhil.prep.repository.QuestionRepository;
import com.akhil.prep.repository.TestQuestionRepository;
import com.akhil.prep.repository.TopicRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class QuestionService {

    private final QuestionRepository questionRepository;
    private final TopicRepository topicRepository;
    private final TestQuestionRepository testQuestionRepository;
    private final AttemptAnswerRepository attemptAnswerRepository;

    public QuestionService(
            QuestionRepository questionRepository,
            TopicRepository topicRepository,
            TestQuestionRepository testQuestionRepository,
            AttemptAnswerRepository attemptAnswerRepository) {
        this.questionRepository = questionRepository;
        this.topicRepository = topicRepository;
        this.testQuestionRepository = testQuestionRepository;
        this.attemptAnswerRepository = attemptAnswerRepository;
    }

    @Transactional(readOnly = true)
    public Page<AdminQuestionResponse> search(Long topicId, Category category, Difficulty difficulty, int page, int size) {
        return questionRepository.searchQuestions(topicId, category, difficulty, PageRequest.of(page, size))
                .map(this::toAdminResponse);
    }

    @Transactional(readOnly = true)
    public AdminQuestionResponse getById(Long id) {
        Question q = questionRepository.findByIdWithTopicAndOptions(id)
                .orElseThrow(() -> new ResourceNotFoundException("Question not found: " + id));
        return toAdminResponse(q);
    }

    @Transactional
    public AdminQuestionResponse create(QuestionRequest request, User creator) {
        validateOptions(request.options());
        Topic topic = topicRepository.findById(request.topicId())
                .orElseThrow(() -> new ResourceNotFoundException("Topic not found: " + request.topicId()));

        Question question = new Question();
        question.setTopic(topic);
        question.setText(request.text().trim());
        question.setDifficulty(request.difficulty());
        question.setExplanation(request.explanation() != null ? request.explanation().trim() : null);
        question.setCreatedBy(creator);

        for (OptionRequest opt : request.options()) {
            question.addOption(new Option(opt.text().trim(), opt.correct()));
        }

        Question saved = questionRepository.save(question);
        return toAdminResponse(saved);
    }

    @Transactional
    public AdminQuestionResponse update(Long id, QuestionRequest request) {
        validateOptions(request.options());
        Question question = questionRepository.findByIdWithTopicAndOptions(id)
                .orElseThrow(() -> new ResourceNotFoundException("Question not found: " + id));
        Topic topic = topicRepository.findById(request.topicId())
                .orElseThrow(() -> new ResourceNotFoundException("Topic not found: " + request.topicId()));

        question.setTopic(topic);
        question.setText(request.text().trim());
        question.setDifficulty(request.difficulty());
        question.setExplanation(request.explanation() != null ? request.explanation().trim() : null);

        question.clearOptions();
        questionRepository.flush();
        for (OptionRequest opt : request.options()) {
            question.addOption(new Option(opt.text().trim(), opt.correct()));
        }

        Question saved = questionRepository.save(question);
        return toAdminResponse(saved);
    }

    @Transactional
    public void delete(Long id) {
        Question question = questionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Question not found: " + id));
        if (testQuestionRepository.existsByQuestionId(id) || attemptAnswerRepository.existsByQuestionId(id)) {
            throw new BadRequestException("Cannot delete question that is assigned to a test or has student attempts");
        }
        questionRepository.delete(question);
    }

    public void validateOptions(List<OptionRequest> options) {
        if (options == null || options.size() != 4) {
            throw new BadRequestException("A question must have exactly 4 options");
        }
        long correctCount = options.stream().filter(OptionRequest::correct).count();
        if (correctCount != 1) {
            throw new BadRequestException("A question must have exactly 1 correct option");
        }
    }

    public AdminQuestionResponse toAdminResponse(Question q) {
        List<AdminOptionResponse> opts = q.getOptions().stream()
                .map(o -> new AdminOptionResponse(o.getId(), o.getText(), o.isCorrect()))
                .toList();
        return new AdminQuestionResponse(
                q.getId(),
                q.getTopic().getId(),
                q.getTopic().getName(),
                q.getTopic().getCategory(),
                q.getText(),
                q.getDifficulty(),
                q.getExplanation(),
                opts
        );
    }
}
