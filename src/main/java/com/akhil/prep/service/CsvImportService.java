package com.akhil.prep.service;

import com.akhil.prep.dto.response.CsvImportResponse;
import com.akhil.prep.entity.Option;
import com.akhil.prep.entity.Question;
import com.akhil.prep.entity.Topic;
import com.akhil.prep.entity.User;
import com.akhil.prep.enums.Category;
import com.akhil.prep.enums.Difficulty;
import com.akhil.prep.exception.BadRequestException;
import com.akhil.prep.repository.QuestionRepository;
import com.akhil.prep.repository.TopicRepository;
import com.opencsv.CSVReader;
import com.opencsv.exceptions.CsvException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

@Service
public class CsvImportService {

    private final TopicRepository topicRepository;
    private final QuestionRepository questionRepository;

    public CsvImportService(TopicRepository topicRepository, QuestionRepository questionRepository) {
        this.topicRepository = topicRepository;
        this.questionRepository = questionRepository;
    }

    @Transactional
    public CsvImportResponse importQuestions(MultipartFile file, User creator) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("CSV file is empty");
        }

        List<String[]> rows;
        try (CSVReader reader = new CSVReader(new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            rows = reader.readAll();
        } catch (IOException | CsvException ex) {
            throw new BadRequestException("Failed to parse CSV file: " + ex.getMessage());
        }

        if (rows.size() < 2) {
            throw new BadRequestException("CSV file must contain a header row and at least one question row");
        }

        List<Question> toSave = new ArrayList<>();
        for (int i = 1; i < rows.size(); i++) {
            int rowNum = i + 1;
            String[] cols = rows.get(i);
            if (isBlankRow(cols)) {
                continue;
            }
            if (cols.length < 9) {
                throw new BadRequestException("Row " + rowNum + ": expected at least 9 columns (topic,category,difficulty,question,option_a,option_b,option_c,option_d,correct[,explanation])");
            }

            String topicName = cols[0].trim();
            String categoryRaw = cols[1].trim().toUpperCase();
            String difficultyRaw = cols[2].trim().toUpperCase();
            String questionText = cols[3].trim();
            String optA = cols[4].trim();
            String optB = cols[5].trim();
            String optC = cols[6].trim();
            String optD = cols[7].trim();
            String correctRaw = cols[8].trim().toUpperCase();
            String explanation = cols.length > 9 ? cols[9].trim() : null;

            if (topicName.isEmpty()) {
                throw new BadRequestException("Row " + rowNum + ": topic is missing");
            }
            Category category = parseCategory(categoryRaw, rowNum);
            Difficulty difficulty = parseDifficulty(difficultyRaw, rowNum);

            if (questionText.isEmpty()) {
                throw new BadRequestException("Row " + rowNum + ": question text is missing");
            }
            if (optA.isEmpty() || optB.isEmpty() || optC.isEmpty() || optD.isEmpty()) {
                throw new BadRequestException("Row " + rowNum + ": all 4 options (option_a to option_d) are required");
            }
            if (correctRaw.isEmpty() || !List.of("A", "B", "C", "D").contains(correctRaw)) {
                throw new BadRequestException("Row " + rowNum + ": missing or invalid correct option (expected A, B, C, or D)");
            }

            Topic topic = topicRepository.findByNameIgnoreCaseAndCategory(topicName, category)
                    .orElseGet(() -> topicRepository.save(new Topic(topicName, category)));

            Question q = new Question();
            q.setTopic(topic);
            q.setText(questionText);
            q.setDifficulty(difficulty);
            q.setExplanation(explanation != null && !explanation.isEmpty() ? explanation : null);
            q.setCreatedBy(creator);
            q.addOption(new Option(optA, "A".equals(correctRaw)));
            q.addOption(new Option(optB, "B".equals(correctRaw)));
            q.addOption(new Option(optC, "C".equals(correctRaw)));
            q.addOption(new Option(optD, "D".equals(correctRaw)));
            toSave.add(q);
        }

        if (toSave.isEmpty()) {
            throw new BadRequestException("CSV file contained no valid question rows");
        }

        questionRepository.saveAll(toSave);
        return new CsvImportResponse(toSave.size(), "Imported " + toSave.size() + " questions successfully");
    }

    private Category parseCategory(String raw, int rowNum) {
        try {
            return Category.valueOf(raw);
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Row " + rowNum + ": invalid category '" + raw + "'");
        }
    }

    private Difficulty parseDifficulty(String raw, int rowNum) {
        try {
            return Difficulty.valueOf(raw);
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Row " + rowNum + ": invalid difficulty '" + raw + "'");
        }
    }

    private boolean isBlankRow(String[] cols) {
        if (cols == null || cols.length == 0) return true;
        for (String col : cols) {
            if (col != null && !col.trim().isEmpty()) {
                return false;
            }
        }
        return true;
    }
}
