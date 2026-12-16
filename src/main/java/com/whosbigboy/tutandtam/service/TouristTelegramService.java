package com.whosbigboy.tutandtam.service;

import com.whosbigboy.tutandtam.dto.AuthDtos;
import com.whosbigboy.tutandtam.entity.Contract;
import com.whosbigboy.tutandtam.entity.PendingContractNotification;
import com.whosbigboy.tutandtam.entity.Tour;
import com.whosbigboy.tutandtam.entity.Tourist;
import com.whosbigboy.tutandtam.repository.ContractRepository;
import com.whosbigboy.tutandtam.repository.PendingContractNotificationRepository;
import com.whosbigboy.tutandtam.repository.TourRepository;
import com.whosbigboy.tutandtam.repository.TouristRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Связка Telegram username и chat id при первом /start, выдача ожидающих уведомлений. */
@Service
public class TouristTelegramService {

    private final TouristRepository touristRepository;
    private final PendingContractNotificationRepository pendingRepository;
    private final ContractRepository contractRepository;
    private final TourRepository tourRepository;

    public TouristTelegramService(TouristRepository touristRepository,
                                  PendingContractNotificationRepository pendingRepository,
                                  ContractRepository contractRepository,
                                  TourRepository tourRepository) {
        this.touristRepository = touristRepository;
        this.pendingRepository = pendingRepository;
        this.contractRepository = contractRepository;
        this.tourRepository = tourRepository;
    }

    @Transactional
    public AuthDtos.TelegramStartResponse start(Long tgId, String username) {
        String normalized = TelegramUsernames.normalize(username);
        if (!TelegramUsernames.isValid(normalized)) {
            return new AuthDtos.TelegramStartResponse(false, null, List.of());
        }
        List<Tourist> candidates = touristRepository.findAllByTgUsernameIgnoreCase(normalized);
        if (candidates.isEmpty()) {
            return new AuthDtos.TelegramStartResponse(false, null, List.of());
        }
        Tourist tourist = candidates.get(0);
        Optional<Tourist> alreadyLinked = touristRepository.findByTgId(tgId);
        if (alreadyLinked.isPresent() && !alreadyLinked.get().getId().equals(tourist.getId())) {
            // Telegram username в /start — текущий username этого чата. Если чат был привязан
            // к другому туристу (например, к старой demo-записи или после смены username),
            // переносим привязку на актуального владельца username, иначе номер договора
            // никогда не дойдёт до пользователя.
            Tourist previous = alreadyLinked.get();
            previous.setTgId(null);
            touristRepository.save(previous);
        }
        tourist.setTgId(tgId);
        touristRepository.save(tourist);

        List<AuthDtos.TelegramPendingMessage> pending = new ArrayList<>();
        for (PendingContractNotification notification
                : pendingRepository.findByTouristIdAndSentAtIsNullOrderByCreatedAtAsc(tourist.getId())) {
            Contract contract = contractRepository.findById(notification.getContractId()).orElse(null);
            if (contract == null) {
                continue;
            }
            Tour tour = contract.getTourId() == null ? null
                    : tourRepository.findById(contract.getTourId()).orElse(null);
            String text = "CONTRACT_PAID".equals(notification.getKind())
                    ? ContractNotificationText.paid(contract, tour)
                    : ContractNotificationText.created(contract, tour);
            pending.add(new AuthDtos.TelegramPendingMessage(notification.getId(), text));
        }
        return new AuthDtos.TelegramStartResponse(true, tourist.getId(), pending);
    }

    @Transactional
    public void markDelivered(Long tgId, List<String> notificationIds) {
        if (notificationIds == null || notificationIds.isEmpty()) {
            return;
        }
        Instant now = Instant.now();
        for (String id : notificationIds) {
            PendingContractNotification pending = pendingRepository.findById(id).orElse(null);
            if (pending == null || pending.getSentAt() != null) {
                continue;
            }
            Tourist tourist = touristRepository.findById(pending.getTouristId()).orElse(null);
            if (tourist == null || tourist.getTgId() == null || !tourist.getTgId().equals(tgId)) {
                continue;
            }
            pending.setSentAt(now);
            pendingRepository.save(pending);
            contractRepository.findById(pending.getContractId()).ifPresent(contract -> {
                contract.setNotificationSentAt(now);
                contractRepository.save(contract);
            });
        }
    }
}
