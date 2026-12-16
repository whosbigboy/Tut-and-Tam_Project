package com.whosbigboy.tutandtam.service;

import com.whosbigboy.tutandtam.entity.Contract;
import com.whosbigboy.tutandtam.entity.MemberList;
import com.whosbigboy.tutandtam.entity.PendingContractNotification;
import com.whosbigboy.tutandtam.entity.Tour;
import com.whosbigboy.tutandtam.entity.Tourist;
import com.whosbigboy.tutandtam.repository.ContractRepository;
import com.whosbigboy.tutandtam.repository.MemberListRepository;
import com.whosbigboy.tutandtam.repository.PendingContractNotificationRepository;
import com.whosbigboy.tutandtam.repository.TourRepository;
import com.whosbigboy.tutandtam.repository.TouristRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Фоновая отправка уведомлений по договору. Email уходит сразу; Telegram — если покупатель уже
 * запускал бота, иначе остаётся ожидающее уведомление до первого /start.
 */
@Service
public class ContractNotifier {

    private static final Logger log = LoggerFactory.getLogger(ContractNotifier.class);

    private final ContractRepository contractRepository;
    private final TourRepository tourRepository;
    private final TouristRepository touristRepository;
    private final MemberListRepository memberListRepository;
    private final PendingContractNotificationRepository pendingRepository;
    private final NotificationGateway gateway;

    public ContractNotifier(ContractRepository contractRepository,
                            TourRepository tourRepository,
                            TouristRepository touristRepository,
                            MemberListRepository memberListRepository,
                            PendingContractNotificationRepository pendingRepository,
                            NotificationGateway gateway) {
        this.contractRepository = contractRepository;
        this.tourRepository = tourRepository;
        this.touristRepository = touristRepository;
        this.memberListRepository = memberListRepository;
        this.pendingRepository = pendingRepository;
        this.gateway = gateway;
    }

    @Async
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void notifyCreated(String contractId) {
        deliver(contractId, "CONTRACT_CREATED");
    }

    @Async
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void notifyPaid(String contractId) {
        deliver(contractId, "CONTRACT_PAID");
    }

    private void deliver(String contractId, String kind) {
        try {
            Contract contract = contractRepository.findById(contractId).orElse(null);
            if (contract == null) {
                return;
            }
            Tour tour = contract.getTourId() == null ? null
                    : tourRepository.findById(contract.getTourId()).orElse(null);
            List<Tourist> participants = participantsOf(contract);
            Set<String> emailSet = new LinkedHashSet<>();
            Set<String> chatSet = new LinkedHashSet<>();
            List<Tourist> telegramTargets = new ArrayList<>();
            for (Tourist tourist : participants) {
                if (tourist.getEmail() != null && !tourist.getEmail().isBlank()) {
                    emailSet.add(tourist.getEmail().trim());
                }
                if (tourist.getTgId() != null) {
                    chatSet.add(String.valueOf(tourist.getTgId()));
                }
                if (tourist.getTgUsername() != null && !tourist.getTgUsername().isBlank()) {
                    telegramTargets.add(tourist);
                }
            }
            // Для старых договоров без member_list сохраняем fallback на сохранённый email договора.
            if (emailSet.isEmpty() && contract.getCustomerEmail() != null && !contract.getCustomerEmail().isBlank()) {
                emailSet.add(contract.getCustomerEmail().trim());
            }
            List<String> chatIds = List.copyOf(chatSet);
            List<String> emails = List.copyOf(emailSet);
            String text = "CONTRACT_CREATED".equals(kind)
                    ? ContractNotificationText.created(contract, tour)
                    : ContractNotificationText.paid(contract, tour);

            List<PendingContractNotification> pending = new ArrayList<>();
            for (Tourist tourist : telegramTargets) {
                pending.add(ensurePending(contract, tourist, kind));
            }
            NotificationGateway.Delivery delivery = gateway.sendAndReport(
                    new NotificationGateway.Notification(kind, text, chatIds, emails,
                            ContractNotificationText.subject(contract, kind)));
            if (!chatIds.isEmpty() && delivery.telegram() >= chatIds.size()) {
                Instant now = Instant.now();
                for (PendingContractNotification item : pending) {
                    item.setSentAt(now);
                    pendingRepository.save(item);
                }
                contract.setNotificationSentAt(now);
                contractRepository.save(contract);
            } else {
                log.warn("Contract {} [{}]: Telegram delivered {}/{}, pending notifications kept",
                        contract.getNumber(), kind, delivery.telegram(), chatIds.size());
            }
            log.info("Contract {} [{}]: email channel accepted {}/{} recipients, Telegram {}/{}",
                    contract.getNumber(), kind, delivery.emails(), emails.size(), delivery.telegram(), chatIds.size());
        } catch (Exception ex) {
            // Не логируем тело письма и персональные данные.
            log.warn("Contract notification [{}] failed for {}: {}", kind, contractId, ex.getClass().getSimpleName());
        }
    }

    private List<Tourist> participantsOf(Contract contract) {
        List<String> ids = memberListRepository.findByContractId(contract.getId()).stream()
                .map(MemberList::getTouristId).distinct().toList();
        if (ids.isEmpty() && contract.getBuyerTouristId() != null) {
            ids = List.of(contract.getBuyerTouristId());
        }
        return ids.isEmpty() ? List.of() : touristRepository.findByIdIn(ids);
    }

    private PendingContractNotification ensurePending(Contract contract, Tourist tourist, String kind) {
        return pendingRepository.findByContractIdAndTouristIdAndKind(contract.getId(), tourist.getId(), kind)
                .orElseGet(() -> {
                    PendingContractNotification pending = new PendingContractNotification();
                    pending.setId(UUID.randomUUID().toString());
                    pending.setContractId(contract.getId());
                    pending.setTouristId(tourist.getId());
                    pending.setKind(kind);
                    pending.setCreatedAt(Instant.now());
                    return pendingRepository.save(pending);
                });
    }
}
