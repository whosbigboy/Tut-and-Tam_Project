package com.whosbigboy.tutandtam.service;

import com.whosbigboy.tutandtam.entity.Tour;
import com.whosbigboy.tutandtam.repository.TourRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProgramChangeNotifierTest {

    @Mock
    private TourRepository tourRepository;
    @Mock
    private GroupSupport groupSupport;
    @Mock
    private NotificationGateway gateway;
    @InjectMocks
    private ProgramChangeNotifier notifier;

    @Test
    void sendsOneMessageWithOldAndNewValue() {
        Tour tour = new Tour();
        tour.setId("tour-1");
        tour.setName("Алтай");
        tour.setActive(true);
        tour.setFinishDate(Instant.now().plus(2, ChronoUnit.DAYS));
        when(tourRepository.findById("tour-1")).thenReturn(Optional.of(tour));
        when(groupSupport.chatIdsWithGuidesOfTour("tour-1")).thenReturn(List.of("100", "200"));

        notifier.notifyChanges("tour-1", List.of(
                ProgramChange.changed("Время начала «Треккинг»", "12.12.2026 10:00", "12.12.2026 12:00"),
                ProgramChange.changed("Статус «Треккинг»", "В плане", "Пройдено")));

        ArgumentCaptor<NotificationGateway.Notification> captor =
                ArgumentCaptor.forClass(NotificationGateway.Notification.class);
        verify(gateway).send(captor.capture());
        NotificationGateway.Notification notification = captor.getValue();
        assertThat(notification.kind()).isEqualTo("PROGRAM_CHANGED");
        assertThat(notification.chatIds()).containsExactly("100", "200");
        assertThat(notification.text()).contains("Алтай", "12.12.2026 10:00", "12.12.2026 12:00",
                "В плане", "Пройдено");
    }

    @Test
    void doesNotSendForFinishedTour() {
        Tour tour = new Tour();
        tour.setId("tour-1");
        tour.setName("Алтай");
        tour.setActive(true);
        tour.setFinishDate(Instant.now().minus(1, ChronoUnit.DAYS));
        when(tourRepository.findById("tour-1")).thenReturn(Optional.of(tour));

        notifier.notifyChanges("tour-1", List.of(ProgramChange.added("Добавлено", "12.12.2026 10:00")));

        verify(gateway, never()).send(org.mockito.ArgumentMatchers.any());
    }
}
