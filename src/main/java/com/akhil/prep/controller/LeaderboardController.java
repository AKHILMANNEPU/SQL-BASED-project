package com.akhil.prep.controller;

import com.akhil.prep.dto.response.LeaderboardEntryResponse;
import com.akhil.prep.entity.User;
import com.akhil.prep.service.AuthService;
import com.akhil.prep.service.LeaderboardService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/leaderboard")
public class LeaderboardController {

    private final LeaderboardService leaderboardService;
    private final AuthService authService;

    public LeaderboardController(LeaderboardService leaderboardService, AuthService authService) {
        this.leaderboardService = leaderboardService;
        this.authService = authService;
    }

    @GetMapping("/tests/{id}")
    public ResponseEntity<List<LeaderboardEntryResponse>> testLeaderboard(
            @PathVariable Long id,
            Authentication auth) {
        User user = authService.findByEmail(auth.getName());
        return ResponseEntity.ok(leaderboardService.getTestLeaderboard(id, user));
    }

    @GetMapping("/overall")
    public ResponseEntity<List<LeaderboardEntryResponse>> overallLeaderboard(Authentication auth) {
        User user = authService.findByEmail(auth.getName());
        return ResponseEntity.ok(leaderboardService.getOverallLeaderboard(user));
    }
}
