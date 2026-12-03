package com.climbup.service.task;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.climbup.dto.request.TaskRequestDTO;
import com.climbup.dto.request.TaskUpdateDTO;
import com.climbup.dto.response.TaskResponseDTO;
import com.climbup.model.ActivityType;
import com.climbup.model.Task;
import com.climbup.model.User;
import com.climbup.repository.TaskRepository;
import com.climbup.repository.UserRepository;
import com.climbup.service.productivity.AchievementService;
import com.climbup.service.productivity.ProductivityService;
import com.climbup.service.productivity.StreakTrackerService;
import com.climbup.service.productivity.XPService;

@ExtendWith(MockitoExtension.class)
class TaskServiceTest {

    @Mock private TaskRepository taskRepository;
    @Mock private UserRepository userRepository;
    @Mock private ActivityService activityService;
    @Mock private XPService xpService;
    @Mock private StreakTrackerService streakTrackerService;
    @Mock private AchievementService achievementService;
    @Mock private ProductivityService productivityService;

    @InjectMocks
    private TaskCommandService taskCommandService;

    private User user;
    private Task task;

    @BeforeEach
    void setUp() {
        user = mock(User.class);

        task = new Task();
        task.setId(1L);
        task.setTitle("Test Task");
        task.setUser(user);
        task.setCompleted(false);
        task.setPriority(Task.Priority.MEDIUM);
    }

    /* ---------------- CREATE ---------------- */

    @Test
    void createTask_shouldSaveTaskAndLogActivity() {
        TaskRequestDTO dto = new TaskRequestDTO();
        dto.setTitle("New Task");

        when(taskRepository.save(any(Task.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        TaskResponseDTO response = taskCommandService.createTask(dto, user);

        assertEquals("New Task", response.getTitle());
        assertFalse(response.isCompleted());
        verify(activityService).log("Created task: New Task", ActivityType.TASK_CREATED, user);
    }

    @Test
    void createTask_emptyTitle_shouldThrowException() {
        TaskRequestDTO dto = new TaskRequestDTO();
        dto.setTitle("");

        assertThrows(IllegalArgumentException.class,
                () -> taskCommandService.createTask(dto, user));

        verifyNoInteractions(taskRepository, activityService);
    }

    /* ---------------- UPDATE ---------------- */

    @Test
    void updateTask_changeTitle_shouldSaveWithoutTouchingXp() {
        TaskUpdateDTO dto = new TaskUpdateDTO();
        dto.setTitle("Updated Title");

        when(taskRepository.findByIdAndUser(1L, user)).thenReturn(Optional.of(task));
        when(taskRepository.save(any(Task.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        TaskResponseDTO response = taskCommandService.updateTask(1L, dto, user);

        assertEquals("Updated Title", response.getTitle());
        verifyNoInteractions(xpService, streakTrackerService);
    }

    @Test
    void updateTask_reopenCompletedTask_shouldRemoveXpAndRefreshStreak() {
        task.setCompleted(true);
        task.setCompletedDateTime(Instant.now());
        task.setPriority(Task.Priority.HIGH);

        TaskUpdateDTO dto = new TaskUpdateDTO();
        dto.setCompleted(false);

        when(taskRepository.findByIdAndUser(1L, user)).thenReturn(Optional.of(task));
        when(taskRepository.save(any(Task.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        TaskResponseDTO response = taskCommandService.updateTask(1L, dto, user);

        assertFalse(response.isCompleted());
        verify(xpService).removeXp(user, 5);          // HIGH = 5 points
        verify(streakTrackerService).refreshUserStreak(user);
    }

    @Test
    void updateTask_taskNotFound_shouldThrowException() {
        TaskUpdateDTO dto = new TaskUpdateDTO();
        dto.setTitle("Whatever");

        when(taskRepository.findByIdAndUser(1L, user)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class,
                () -> taskCommandService.updateTask(1L, dto, user));
        verify(taskRepository, never()).save(any(Task.class));
    }

    /* ---------------- DELETE ---------------- */

    @Test
    void deleteTask_shouldDeleteTask() {
        when(taskRepository.findByIdAndUser(1L, user)).thenReturn(Optional.of(task));

        taskCommandService.deleteTask(1L, user);

        verify(taskRepository).delete(task);
    }

    /* ---------------- MARK DONE ---------------- */

    @Test
    void markDone_shouldCompleteTaskAndTriggerGamification() {
        when(taskRepository.findByIdAndUser(1L, user)).thenReturn(Optional.of(task));
        when(taskRepository.save(any(Task.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(productivityService.calculate(user)).thenReturn(50);

        TaskResponseDTO response = taskCommandService.markDone(1L, user);

        assertTrue(response.isCompleted());
        assertNotNull(response.getCompletedDateTime());

        verify(activityService).logTaskCompleted(task, user);
        verify(xpService).handleTaskCompletion(user, 3);   // MEDIUM = 3 points
        verify(streakTrackerService).refreshUserStreak(user);
        verify(achievementService).evaluate(user);
        verify(user).setProductivityScore(50);
        verify(userRepository).save(user);
    }

    @Test
    void markDone_alreadyCompleted_shouldThrowAndNotAwardXp() {
        task.setCompleted(true);
        when(taskRepository.findByIdAndUser(1L, user)).thenReturn(Optional.of(task));

        assertThrows(IllegalStateException.class,
                () -> taskCommandService.markDone(1L, user));

        verifyNoInteractions(xpService, achievementService);
    }

    @Test
    void markDone_taskNotFound_shouldThrowException() {
        when(taskRepository.findByIdAndUser(1L, user)).thenReturn(Optional.empty());

        assertThrows(RuntimeException.class,
                () -> taskCommandService.markDone(1L, user));
    }
}