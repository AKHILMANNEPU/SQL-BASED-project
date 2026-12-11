package com.akhil.prep.controller.admin;

import com.akhil.prep.dto.request.AddTestQuestionsRequest;
import com.akhil.prep.dto.request.TestRequest;
import com.akhil.prep.dto.request.TestStatusRequest;
import com.akhil.prep.dto.response.AdminQuestionResponse;
import com.akhil.prep.dto.response.TestStatsResponse;
import com.akhil.prep.dto.response.TestSummaryResponse;
import com.akhil.prep.entity.User;
import com.akhil.prep.service.AuthService;
import com.akhil.prep.service.TestService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/tests")
@PreAuthorize("hasRole('ADMIN')")
public class AdminTestController {

    private final TestService testService;
    private final AuthService authService;

    public AdminTestController(TestService testService, AuthService authService) {
        this.testService = testService;
        this.authService = authService;
    }

    @GetMapping
    public ResponseEntity<List<TestSummaryResponse>> listAll() {
        return ResponseEntity.ok(testService.listAllAdmin());
    }

    @PostMapping
    public ResponseEntity<TestSummaryResponse> createTest(
            @Valid @RequestBody TestRequest request,
            Authentication auth) {
        User creator = authService.findByEmail(auth.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(testService.create(request, creator));
    }

    @PutMapping("/{id}")
    public ResponseEntity<TestSummaryResponse> updateTest(
            @PathVariable Long id,
            @Valid @RequestBody TestRequest request) {
        return ResponseEntity.ok(testService.update(id, request));
    }

    @GetMapping("/{id}/questions")
    public ResponseEntity<List<AdminQuestionResponse>> getTestQuestions(@PathVariable Long id) {
        return ResponseEntity.ok(testService.getTestQuestionsAdmin(id));
    }

    @PostMapping("/{id}/questions")
    public ResponseEntity<TestSummaryResponse> addQuestions(
            @PathVariable Long id,
            @Valid @RequestBody AddTestQuestionsRequest request) {
        return ResponseEntity.ok(testService.addQuestions(id, request));
    }

    @DeleteMapping("/{id}/questions/{questionId}")
    public ResponseEntity<Void> removeQuestion(
            @PathVariable Long id,
            @PathVariable Long questionId) {
        testService.removeQuestion(id, questionId);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<TestSummaryResponse> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody TestStatusRequest request) {
        return ResponseEntity.ok(testService.updateStatus(id, request.status()));
    }

    @GetMapping("/{id}/stats")
    public ResponseEntity<TestStatsResponse> getStats(@PathVariable Long id) {
        return ResponseEntity.ok(testService.getStats(id));
    }
}
