package com.akhil.prep.controller;

import com.akhil.prep.dto.request.SaveAnswerRequest;
import com.akhil.prep.dto.response.AttemptResultResponse;
import com.akhil.prep.dto.response.AttemptSummaryResponse;
import com.akhil.prep.dto.response.StartAttemptResponse;
import com.akhil.prep.entity.User;
import com.akhil.prep.service.AttemptService;
import com.akhil.prep.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class AttemptController {

    private final AttemptService attemptService;
    private final AuthService authService;

    public AttemptController(AttemptService attemptService, AuthService authService) {
        this.attemptService = attemptService;
        this.authService = authService;
    }

    @PostMapping("/tests/{id}/attempts")
    public ResponseEntity<StartAttemptResponse> startAttempt(@PathVariable Long id, Authentication auth) {
        User user = authService.findByEmail(auth.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(attemptService.startAttempt(id, user));
    }

    @GetMapping("/attempts/{id}")
    public ResponseEntity<StartAttemptResponse> getActiveAttempt(@PathVariable Long id, Authentication auth) {
        User user = authService.findByEmail(auth.getName());
        return ResponseEntity.ok(attemptService.getAttemptState(id, user));
    }

    @PutMapping("/attempts/{id}/answers")
    public ResponseEntity<Map<String, String>> saveAnswer(
            @PathVariable Long id,
            @Valid @RequestBody SaveAnswerRequest request,
            Authentication auth) {
        User user = authService.findByEmail(auth.getName());
        attemptService.saveAnswer(id, request, user);
        return ResponseEntity.ok(Map.of("status", "saved"));
    }

    @PostMapping("/attempts/{id}/submit")
    public ResponseEntity<AttemptResultResponse> submitAttempt(@PathVariable Long id, Authentication auth) {
        User user = authService.findByEmail(auth.getName());
        return ResponseEntity.ok(attemptService.submitAttempt(id, user));
    }

    @GetMapping("/attempts/{id}/result")
    public ResponseEntity<AttemptResultResponse> getResult(@PathVariable Long id, Authentication auth) {
        User user = authService.findByEmail(auth.getName());
        return ResponseEntity.ok(attemptService.getResult(id, user));
    }

    @GetMapping("/attempts/my")
    public ResponseEntity<List<AttemptSummaryResponse>> myAttempts(Authentication auth) {
        User user = authService.findByEmail(auth.getName());
        return ResponseEntity.ok(attemptService.getMyAttempts(user));
    }
}
