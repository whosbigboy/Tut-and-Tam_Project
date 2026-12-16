package com.whosbigboy.tutandtam.service;

import com.whosbigboy.tutandtam.entity.Tour;
import com.whosbigboy.tutandtam.repository.TourRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

/**
 * Сервер сам определяет получателей и собирает текст уведомления.
 * Бот остаётся тонким клиентом: принимает готовый текст и список chat id.
 */
@Service
public class ProgramChangeNotifier {

    private static final Logger log = LoggerFactory.getLogger(ProgramChangeNotifier.class);

    private final TourRepository tourRepository;
    private final GroupSupport groupSupport;
    private final NotificationGateway gateway;

    public ProgramChangeNotifier(TourRepository tourRepository,
                                 GroupSupport groupSupport,
                                 NotificationGateway gateway) {
        this.tourRepository = tourRepository;
        this.groupSupport = groupSupport;
        this.gateway = gateway;
    }

    public void notifyChanges(String tourId, List<ProgramChange> changes) {
        if (changes == null || changes.isEmpty()) {
            return;
        }
        Tour tour = tourRepository.findById(tourId).orElse(null);
        if (tour == null) {
            return;
        }
        // Завершённые и выключенные туры не должны получать изменения программы.
        if (!Boolean.TRUE.equals(tour.getActive())) {
            return;
        }
        if (tour.getFinishDate() != null && tour.getFinishDate().isBefore(Instant.now())) {
            return;
        }
        List<String> chatIds = groupSupport.chatIdsWithGuidesOfTour(tourId);
        if (chatIds.isEmpty()) {
            log.info("Program change for tour {} has no messenger recipients", tourId);
            return;
        }

        StringBuilder text = new StringBuilder("Изменения в программе тура «")
                .append(tour.getName()).append("»:\n");
        for (ProgramChange change : changes) {
            text.append(change.render()).append('\n');
        }
        text.append("Проверьте расписание в боте.");
        gateway.send(new NotificationGateway.Notification(
                "PROGRAM_CHANGED", text.toString(), chatIds, List.of(),
                "Изменения в программе тура «" + tour.getName() + "»"));
        log.info("Program change for tour {} sent to {} recipient(s), {} change(s)",
                tourId, chatIds.size(), changes.size());
    }
}
