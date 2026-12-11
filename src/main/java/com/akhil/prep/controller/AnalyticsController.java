package com.akhil.prep.controller;

import com.akhil.prep.dto.response.AnalyticsDashboardResponse;
import com.akhil.prep.entity.User;
import com.akhil.prep.service.AnalyticsService;
import com.akhil.prep.service.AuthService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {

    private final AnalyticsService analyticsService;
    private final AuthService authService;

    public AnalyticsController(AnalyticsService analyticsService, AuthService authService) {
        this.analyticsService = analyticsService;
        this.authService = authService;
    }

    @GetMapping("/me/topics")
    public ResponseEntity<AnalyticsDashboardResponse> myTopicAnalytics(Authentication auth) {
        User user = authService.findByEmail(auth.getName());
        return ResponseEntity.ok(analyticsService.getTopicAnalytics(user));
    }
}
