package com.akhil.prep.service;

import com.akhil.prep.dto.request.TopicRequest;
import com.akhil.prep.dto.response.TopicResponse;
import com.akhil.prep.entity.Topic;
import com.akhil.prep.exception.BadRequestException;
import com.akhil.prep.repository.TopicRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class TopicService {

    private final TopicRepository topicRepository;

    public TopicService(TopicRepository topicRepository) {
        this.topicRepository = topicRepository;
    }

    @Transactional(readOnly = true)
    public List<TopicResponse> listAll() {
        return topicRepository.findAllByOrderByCategoryAscNameAsc().stream()
                .map(t -> new TopicResponse(t.getId(), t.getName(), t.getCategory()))
                .toList();
    }

    @Transactional
    public TopicResponse create(TopicRequest request) {
        String name = request.name().trim();
        if (topicRepository.findByNameIgnoreCaseAndCategory(name, request.category()).isPresent()) {
            throw new BadRequestException("Topic already exists in category " + request.category());
        }
        Topic saved = topicRepository.save(new Topic(name, request.category()));
        return new TopicResponse(saved.getId(), saved.getName(), saved.getCategory());
    }
}
