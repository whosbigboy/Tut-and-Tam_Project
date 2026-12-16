package com.whosbigboy.tutandtam.service;

import com.whosbigboy.tutandtam.entity.Contract;
import com.whosbigboy.tutandtam.entity.GroupEntity;
import com.whosbigboy.tutandtam.entity.MemberList;
import com.whosbigboy.tutandtam.entity.Tour;
import com.whosbigboy.tutandtam.entity.Tourist;
import com.whosbigboy.tutandtam.repository.ContractRepository;
import com.whosbigboy.tutandtam.repository.GroupRepository;
import com.whosbigboy.tutandtam.repository.MemberListRepository;
import com.whosbigboy.tutandtam.repository.TourRepository;
import com.whosbigboy.tutandtam.repository.TouristRepository;
import com.whosbigboy.tutandtam.repository.TouristsGroupRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Автоотмена групп, не набравших минимум 2 человека за 3 дня до старта.
 * Уведомление покупателям уходит в Telegram (если чат известен) и на email.
 */
@Component
public class GroupLifecycleScheduler {

    private static final Logger log = LoggerFactory.getLogger(GroupLifecycleScheduler.class);
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private final GroupRepository groupRepository;
    private final TouristsGroupRepository touristsGroupRepository;
    private final ContractRepository contractRepository;
    private final MemberListRepository memberListRepository;
    private final TouristRepository touristRepository;
    private final TourRepository tourRepository;
    private final NotificationGateway gateway;

    public GroupLifecycleScheduler(GroupRepository groupRepository,
                                   TouristsGroupRepository touristsGroupRepository,
                                   ContractRepository contractRepository,
                                   MemberListRepository memberListRepository,
                                   TouristRepository touristRepository,
                                   TourRepository tourRepository,
                                   NotificationGateway gateway) {
        this.groupRepository = groupRepository;
        this.touristsGroupRepository = touristsGroupRepository;
        this.contractRepository = contractRepository;
        this.memberListRepository = memberListRepository;
        this.touristRepository = touristRepository;
        this.tourRepository = tourRepository;
        this.gateway = gateway;
    }

    @Scheduled(fixedDelayString = "${app.groups.interval-ms:300000}", initialDelayString = "30000")
    @Transactional
    public void cancelUnderfilledGroups() {
        Instant now = Instant.now();
        Instant threshold = now.plus(Duration.ofDays(3));
        List<GroupEntity> candidates = groupRepository.findOpenStartingBefore(threshold);
        for (GroupEntity group : candidates) {
            if (group.getStartDate() == null) {
                continue;
            }
            long participants = touristsGroupRepository.sumParticipantsByGroup(group.getId());
            if (participants >= 2) {
                continue;
            }
            Instant deadline = group.getStartDate().minus(Duration.ofDays(3));
            if (now.isBefore(deadline)) {
                continue;
            }
            cancelGroup(group);
        }
    }

    private void cancelGroup(GroupEntity group) {
        group.setStatus(TourProgramService.GROUP_CANCELLED);
        groupRepository.save(group);
        Tour tour = group.getTourId() == null ? null
                : tourRepository.findById(group.getTourId()).orElse(null);
        String tourName = tour == null ? "Тур" : tour.getName();
        String start = group.getStartDate().atZone(tour == null ? java.time.ZoneId.of("Europe/Samara")
                : TourTimezones.zone(tour)).format(DATE);
        String subject = "Тур «" + tourName + "» отменён";
        String text = "К сожалению, группа на " + start + " отменена: за 3 дня до старта "
                + "не набралось минимальное количество участников (2 человека). "
                + "Договор переведён в статус «Отменён». Вы можете выбрать другие даты или другую группу.";
        for (Contract contract : contractRepository.findByGroupId(group.getId())) {
            if (ContractStatus.CANCELLED.name().equals(contract.getStatus())) {
                continue;
            }
            contract.setStatus(ContractStatus.CANCELLED.name());
            contractRepository.save(contract);
            notifyContract(contract, text, subject);
        }
        log.info("Group {} auto-cancelled: fewer than 2 participants 3 days before start", group.getId());
    }

    private void notifyContract(Contract contract, String text, String subject) {
        Set<String> chats = new LinkedHashSet<>();
        Set<String> emails = new LinkedHashSet<>();
        List<MemberList> members = memberListRepository.findByContractId(contract.getId());
        for (MemberList member : members) {
            Tourist tourist = touristRepository.findById(member.getTouristId()).orElse(null);
            if (tourist == null) {
                continue;
            }
            if (tourist.getTgId() != null) {
                chats.add(String.valueOf(tourist.getTgId()));
            }
            if (tourist.getEmail() != null && !tourist.getEmail().isBlank()) {
                emails.add(tourist.getEmail().trim());
            }
        }
        if (contract.getCustomerEmail() != null && !contract.getCustomerEmail().isBlank()) {
            emails.add(contract.getCustomerEmail().trim());
        }
        if (chats.isEmpty() && emails.isEmpty()) {
            return;
        }
        try {
            gateway.send(new NotificationGateway.Notification(
                    "GROUP_CANCELLED", text, List.copyOf(chats), List.copyOf(emails), subject));
        } catch (Exception ex) {
            log.warn("Group cancellation notification failed: {}", ex.getClass().getSimpleName());
        }
    }
}
