package com.climbup.controller.productivity;

import com.climbup.dto.request.GoalRequestDTO;
import com.climbup.model.Goal;
import com.climbup.model.User;
import com.climbup.service.productivity.GoalService;
import com.climbup.service.user.UserService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class GoalControllerTest {

    private MockMvc mockMvc;

    @Mock
    private GoalService goalService;

    @Mock
    private UserService userService;

    @InjectMocks
    private GoalController goalController;

    private User testUser;
    private Goal testGoal;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        mockMvc = MockMvcBuilders.standaloneSetup(goalController).build();

        testUser = new User("email@test.com", "password123");

        testGoal = new Goal();
        testGoal.setId(1L);
        testGoal.setTitle("Test Goal");
        testGoal.setDescription("Goal Description");
        testGoal.setUser(testUser);
        testGoal.setProgress(50);

        // The controller asks UserService who is logged in
        when(userService.getCurrentUser()).thenReturn(testUser);
    }

    @Test
    void getGoals_ShouldReturnList() throws Exception {
        when(goalService.filterGoals(testUser, "ALL", "ALL"))
                .thenReturn(List.of(testGoal));

        mockMvc.perform(get("/api/goals"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Test Goal"));
    }

    @Test
    void createGoal_ShouldReturn201() throws Exception {
        when(goalService.createGoal(any(GoalRequestDTO.class), any(User.class)))
                .thenReturn(testGoal);

        mockMvc.perform(post("/api/goals")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Test Goal\",\"description\":\"Goal Description\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Test Goal"));
    }

    @Test
    void updateGoal_ShouldReturn200() throws Exception {
        when(goalService.updateGoal(eq(1L), any(GoalRequestDTO.class), any(User.class)))
                .thenReturn(testGoal);

        mockMvc.perform(put("/api/goals/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Updated Goal\",\"description\":\"Goal Description\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void completeGoal_ShouldReturn200() throws Exception {
        when(goalService.completeGoal(1L, testUser)).thenReturn(testGoal);

        mockMvc.perform(put("/api/goals/1/complete"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Test Goal"));
    }

    @Test
    void deleteGoal_ShouldReturnNoContent() throws Exception {
        doNothing().when(goalService).deleteGoal(1L, testUser);

        mockMvc.perform(delete("/api/goals/1"))
                .andExpect(status().isNoContent());

        verify(goalService, times(1)).deleteGoal(1L, testUser);
    }
}