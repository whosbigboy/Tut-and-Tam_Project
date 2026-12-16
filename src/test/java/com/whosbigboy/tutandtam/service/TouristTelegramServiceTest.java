package com.whosbigboy.tutandtam.service;

import com.whosbigboy.tutandtam.dto.AuthDtos;
import com.whosbigboy.tutandtam.entity.Tourist;
import com.whosbigboy.tutandtam.repository.ContractRepository;
import com.whosbigboy.tutandtam.repository.PendingContractNotificationRepository;
import com.whosbigboy.tutandtam.repository.TourRepository;
import com.whosbigboy.tutandtam.repository.TouristRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TouristTelegramServiceTest {

    @Mock
    private TouristRepository touristRepository;
    @Mock
    private PendingContractNotificationRepository pendingRepository;
    @Mock
    private ContractRepository contractRepository;
    @Mock
    private TourRepository tourRepository;

    @InjectMocks
    private TouristTelegramService service;

    @Test
    void startReassignsChatIdFromStaleTouristToCurrentUsernameOwner() {
        Tourist stale = new Tourist();
        stale.setId("stale");
        stale.setTgId(1124581237L);
        Tourist target = new Tourist();
        target.setId("target");
        target.setTgUsername("xysiboi");

        when(touristRepository.findAllByTgUsernameIgnoreCase("xysiboi")).thenReturn(List.of(target));
        when(touristRepository.findByTgId(1124581237L)).thenReturn(Optional.of(stale));
        when(pendingRepository.findByTouristIdAndSentAtIsNullOrderByCreatedAtAsc("target"))
                .thenReturn(List.of());

        AuthDtos.TelegramStartResponse response = service.start(1124581237L, "@Xysiboi");

        assertThat(response.linked()).isTrue();
        assertThat(target.getTgId()).isEqualTo(1124581237L);
        assertThat(stale.getTgId()).isNull();
        verify(touristRepository).save(stale);
        verify(touristRepository).save(target);
    }
}
