package com.akhil.prep.service;

import com.akhil.prep.dto.response.CsvImportResponse;
import com.akhil.prep.entity.Topic;
import com.akhil.prep.entity.User;
import com.akhil.prep.enums.Category;
import com.akhil.prep.enums.Role;
import com.akhil.prep.exception.BadRequestException;
import com.akhil.prep.repository.QuestionRepository;
import com.akhil.prep.repository.TopicRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CsvImportServiceTest {

    @Mock
    private TopicRepository topicRepository;
    @Mock
    private QuestionRepository questionRepository;

    @InjectMocks
    private CsvImportService csvImportService;

    @Test
    void rejectsCsvRowMissingCorrectOptionWithRowNumber() {
        String csv = """
                topic,category,difficulty,question,option_a,option_b,option_c,option_d,correct,explanation
                Time and Work,APTITUDE,EASY,"Q1 text?",1,2,3,4,B,"Explanation 1"
                Time and Work,APTITUDE,MEDIUM,"Q2 missing correct?",10,20,30,40,,"Explanation 2"
                """;
        MockMultipartFile file = new MockMultipartFile(
                "file", "questions.csv", "text/csv", csv.getBytes(StandardCharsets.UTF_8));
        User admin = new User("Admin", "admin@prep.com", "hash", Role.ADMIN);

        when(topicRepository.findByNameIgnoreCaseAndCategory("Time and Work", Category.APTITUDE))
                .thenReturn(Optional.of(new Topic("Time and Work", Category.APTITUDE)));

        BadRequestException ex = assertThrows(BadRequestException.class, () ->
                csvImportService.importQuestions(file, admin));
        assertTrue(ex.getMessage().contains("Row 3"), "Expected row number 3 in error: " + ex.getMessage());
        assertTrue(ex.getMessage().toLowerCase().contains("correct option"));
    }

    @Test
    void importsValidCsvRows() {
        String csv = """
                topic,category,difficulty,question,option_a,option_b,option_c,option_d,correct,explanation
                Time and Work,APTITUDE,EASY,"A does a job in 10 days, B in 15. Together?",5,6,8,12,B,"1/10 + 1/15 = 1/6, so 6 days"
                """;
        MockMultipartFile file = new MockMultipartFile(
                "file", "questions.csv", "text/csv", csv.getBytes(StandardCharsets.UTF_8));
        User admin = new User("Admin", "admin@prep.com", "hash", Role.ADMIN);

        when(topicRepository.findByNameIgnoreCaseAndCategory("Time and Work", Category.APTITUDE))
                .thenReturn(Optional.of(new Topic("Time and Work", Category.APTITUDE)));
        when(questionRepository.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));

        CsvImportResponse res = csvImportService.importQuestions(file, admin);
        assertEquals(1, res.importedCount());
    }

    @Test
    void importsBundledSampleQuestionsCsvWithoutErrors() throws Exception {
        byte[] bytes = java.nio.file.Files.readAllBytes(java.nio.file.Path.of("sample_questions.csv"));
        MockMultipartFile file = new MockMultipartFile("file", "sample_questions.csv", "text/csv", bytes);
        User admin = new User("Admin", "admin@prep.com", "hash", Role.ADMIN);

        when(topicRepository.findByNameIgnoreCaseAndCategory(org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.any()))
                .thenReturn(Optional.of(new Topic("Topic", Category.APTITUDE)));
        when(questionRepository.saveAll(anyList())).thenAnswer(inv -> inv.getArgument(0));

        CsvImportResponse res = csvImportService.importQuestions(file, admin);
        assertEquals(16, res.importedCount());
    }
}
