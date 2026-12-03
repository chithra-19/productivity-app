package com.climbup.controller.productivity;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.climbup.dto.response.AchievementResponseDTO;
import com.climbup.model.User;
import com.climbup.service.productivity.AchievementService;
import com.climbup.service.user.UserService;

@ExtendWith(MockitoExtension.class)
class AchievementControllerWebTest {

    @Mock
    private AchievementService achievementService;

    @Mock
    private UserService userService;

    private MockMvc mockMvc;
    private User user;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new AchievementController(achievementService, userService))
                .build();
        user = mock(User.class);
        when(userService.getCurrentUser()).thenReturn(user);
    }

    private AchievementResponseDTO dto(Long id, String title, boolean unlocked) {
        AchievementResponseDTO dto = new AchievementResponseDTO();
        dto.setId(id);
        dto.setTitle(title);
        dto.setUnlocked(unlocked);
        return dto;
    }

    @Test
    @DisplayName("GET /api/achievements returns custom goals and default templates")
    void getAchievements_shouldReturnSplitView() throws Exception {
        when(achievementService.getUserGoals(user))
                .thenReturn(List.of(dto(1L, "Run 5km", false)));
        when(achievementService.getTemplateGoals(user))
                .thenReturn(List.of(dto(2L, "First Task", true)));

        mockMvc.perform(get("/api/achievements"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customGoals[0].title").value("Run 5km"))
                .andExpect(jsonPath("$.defaultTemplates[0].title").value("First Task"))
                .andExpect(jsonPath("$.defaultTemplates[0].unlocked").value(true));
    }

    @Test
    @DisplayName("GET /api/achievements hides the 'Custom Goal' template")
    void getAchievements_shouldFilterCustomGoalTemplate() throws Exception {
        when(achievementService.getUserGoals(user)).thenReturn(List.of());
        when(achievementService.getTemplateGoals(user))
                .thenReturn(List.of(dto(1L, "Custom Goal", false), dto(2L, "First Task", false)));

        mockMvc.perform(get("/api/achievements"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.defaultTemplates.length()").value(1))
                .andExpect(jsonPath("$.defaultTemplates[0].title").value("First Task"));
    }

    @Test
    @DisplayName("GET /api/achievements/list returns the flat list")
    void getUserAchievements_shouldReturnList() throws Exception {
        when(user.getId()).thenReturn(1L);
        when(achievementService.getUserAchievements(1L))
                .thenReturn(List.of(dto(1L, "Test Achievement", false)));

        mockMvc.perform(get("/api/achievements/list"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Test Achievement"));
    }

    @Test
    @DisplayName("GET /api/achievements/new returns true when something is new")
    void hasNew_shouldReturnTrue() throws Exception {
        when(achievementService.hasNew(user)).thenReturn(true);

        mockMvc.perform(get("/api/achievements/new"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").value(true));
    }

    @Test
    @DisplayName("POST /api/achievements/seen marks seen and returns the list")
    void markSeen_shouldMarkAndReturnList() throws Exception {
        when(user.getId()).thenReturn(1L);
        when(achievementService.getUserAchievements(1L))
                .thenReturn(List.of(dto(1L, "Test Achievement", true)));

        mockMvc.perform(post("/api/achievements/seen"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Test Achievement"));

        verify(achievementService).markSeen(user);
    }
}