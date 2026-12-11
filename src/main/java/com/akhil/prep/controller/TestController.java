package com.akhil.prep.controller;

import com.akhil.prep.dto.response.TestSummaryResponse;
import com.akhil.prep.enums.Category;
import com.akhil.prep.enums.Difficulty;
import com.akhil.prep.service.TestService;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/tests")
public class TestController {

    private final TestService testService;

    public TestController(TestService testService) {
        this.testService = testService;
    }

    @GetMapping
    public ResponseEntity<Page<TestSummaryResponse>> listPublished(
            @RequestParam(required = false) Category category,
            @RequestParam(required = false) Difficulty difficulty,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size) {
        return ResponseEntity.ok(testService.listPublished(category, difficulty, page, size));
    }

    @GetMapping("/{id}")
    public ResponseEntity<TestSummaryResponse> getDetails(@PathVariable Long id) {
        return ResponseEntity.ok(testService.getPublishedDetails(id));
    }
}
