package com.climbup.service.productivity;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.climbup.model.User;
import com.climbup.model.UserAchievement;
import com.climbup.repository.UserAchievementRepository;

@ExtendWith(MockitoExtension.class)
class AchievementServiceTest {

    @Mock
    private UserAchievementRepository userAchievementRepository;

    @InjectMocks
    private AchievementService achievementService;

    @Test
    void hasNew_shouldReturnTrue_whenNewlyUnlockedExists() {
        User user = mock(User.class);
        when(userAchievementRepository.existsByUserAndNewlyUnlockedTrue(user)).thenReturn(true);

        assertTrue(achievementService.hasNew(user));
    }

    @Test
    void hasNew_shouldReturnFalse_whenNothingNew() {
        User user = mock(User.class);
        when(userAchievementRepository.existsByUserAndNewlyUnlockedTrue(user)).thenReturn(false);

        assertFalse(achievementService.hasNew(user));
    }

    @Test
    void markSeen_shouldMarkEachAchievementAndSave() {
        User user = mock(User.class);
        UserAchievement a1 = mock(UserAchievement.class);
        UserAchievement a2 = mock(UserAchievement.class);
        List<UserAchievement> list = List.of(a1, a2);

        when(userAchievementRepository.findByUserAndNewlyUnlockedTrue(user)).thenReturn(list);

        achievementService.markSeen(user);

        verify(a1).markSeen();
        verify(a2).markSeen();
        verify(userAchievementRepository).saveAll(list);
    }
}