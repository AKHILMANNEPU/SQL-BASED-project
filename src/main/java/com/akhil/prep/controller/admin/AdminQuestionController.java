package com.akhil.prep.controller.admin;

import com.akhil.prep.dto.request.QuestionRequest;
import com.akhil.prep.dto.response.AdminQuestionResponse;
import com.akhil.prep.dto.response.CsvImportResponse;
import com.akhil.prep.entity.User;
import com.akhil.prep.enums.Category;
import com.akhil.prep.enums.Difficulty;
import com.akhil.prep.service.AuthService;
import com.akhil.prep.service.CsvImportService;
import com.akhil.prep.service.QuestionService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/admin/questions")
@PreAuthorize("hasRole('ADMIN')")
public class AdminQuestionController {

    private final QuestionService questionService;
    private final CsvImportService csvImportService;
    private final AuthService authService;

    public AdminQuestionController(
            QuestionService questionService,
            CsvImportService csvImportService,
            AuthService authService) {
        this.questionService = questionService;
        this.csvImportService = csvImportService;
        this.authService = authService;
    }

    @GetMapping
    public ResponseEntity<Page<AdminQuestionResponse>> listQuestions(
            @RequestParam(required = false) Long topicId,
            @RequestParam(required = false) Category category,
            @RequestParam(required = false) Difficulty difficulty,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(questionService.search(topicId, category, difficulty, page, size));
    }

    @GetMapping("/{id}")
    public ResponseEntity<AdminQuestionResponse> getQuestion(@PathVariable Long id) {
        return ResponseEntity.ok(questionService.getById(id));
    }

    @PostMapping
    public ResponseEntity<AdminQuestionResponse> createQuestion(
            @Valid @RequestBody QuestionRequest request,
            Authentication auth) {
        User creator = authService.findByEmail(auth.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(questionService.create(request, creator));
    }

    @PutMapping("/{id}")
    public ResponseEntity<AdminQuestionResponse> updateQuestion(
            @PathVariable Long id,
            @Valid @RequestBody QuestionRequest request) {
        return ResponseEntity.ok(questionService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteQuestion(@PathVariable Long id) {
        questionService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping(value = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<CsvImportResponse> importCsv(
            @RequestParam("file") MultipartFile file,
            Authentication auth) {
        User creator = authService.findByEmail(auth.getName());
        return ResponseEntity.ok(csvImportService.importQuestions(file, creator));
    }
}
