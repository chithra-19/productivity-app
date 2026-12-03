package com.climbup.controller.productivity;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.climbup.model.StreakTracker;
import com.climbup.model.User;
import com.climbup.service.productivity.StreakTrackerService;
import com.climbup.service.user.UserService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDate;

public class StreakTrackerControllerTest {

    private MockMvc mockMvc;

    @Mock
    private StreakTrackerService streakTrackerService;

    @Mock
    private UserService userService;

    @InjectMocks
    private StreakTrackerController streakTrackerController;

    private User testUser;
    private StreakTracker testStreak;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        mockMvc = MockMvcBuilders.standaloneSetup(streakTrackerController).build();

        testUser = new User();
        testUser.setId(1L);

        testStreak = new StreakTracker();
        testStreak.setId(1L);
        testStreak.setUser(testUser);
        testStreak.setCategory("Task");
        testStreak.setCurrentStreak(5);
        testStreak.setLongestStreak(10);
        testStreak.setLastActiveDate(LocalDate.now());

        when(userService.getCurrentUser()).thenReturn(testUser);
    }

    @Test
    void getStreakSummary_ShouldReturnCurrentAndBest() throws Exception {
        when(streakTrackerService.getCurrentStreak(testUser)).thenReturn(5);
        when(streakTrackerService.getBestStreak(testUser)).thenReturn(10);

        mockMvc.perform(get("/api/streaks"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentStreak").value(5))
                .andExpect(jsonPath("$.bestStreak").value(10));
    }

    @Test
    void getStreakByCategory_ShouldReturnStreak() throws Exception {
        when(streakTrackerService.getStreakByUserAndCategory(testUser.getId(), "Task"))
                .thenReturn(testStreak);

        mockMvc.perform(get("/api/streaks/Task"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.category").value("Task"))
                .andExpect(jsonPath("$.currentStreak").value(5))
                .andExpect(jsonPath("$.longestStreak").value(10));
    }

    @Test
    void getBadges_ShouldReturnTwoBadgesForBestStreak120() throws Exception {
        when(streakTrackerService.getBestStreak(testUser)).thenReturn(120);

        mockMvc.perform(get("/api/streaks/badges"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void getBadges_ShouldReturnNoBadgesBelow50() throws Exception {
        when(streakTrackerService.getBestStreak(testUser)).thenReturn(10);

        mockMvc.perform(get("/api/streaks/badges"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }
}