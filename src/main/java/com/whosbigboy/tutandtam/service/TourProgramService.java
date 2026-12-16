package com.whosbigboy.tutandtam.service;

import com.whosbigboy.tutandtam.dto.ContractDtos;
import com.whosbigboy.tutandtam.entity.EventEntity;
import com.whosbigboy.tutandtam.entity.GroupEntity;
import com.whosbigboy.tutandtam.entity.GroupProgramItem;
import com.whosbigboy.tutandtam.entity.Guide;
import com.whosbigboy.tutandtam.entity.Tour;
import com.whosbigboy.tutandtam.entity.TourJournal;
import com.whosbigboy.tutandtam.entity.TourProgramItem;
import com.whosbigboy.tutandtam.exception.NotFoundException;
import com.whosbigboy.tutandtam.repository.ContractRepository;
import com.whosbigboy.tutandtam.repository.EventRepository;
import com.whosbigboy.tutandtam.repository.GroupProgramItemRepository;
import com.whosbigboy.tutandtam.repository.GroupRepository;
import com.whosbigboy.tutandtam.repository.GuideRepository;
import com.whosbigboy.tutandtam.repository.TourJournalRepository;
import com.whosbigboy.tutandtam.repository.TourProgramItemRepository;
import com.whosbigboy.tutandtam.repository.TourRepository;
import com.whosbigboy.tutandtam.repository.TouristsGroupRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Программа тура как шаблон и программа конкретной группы:
 * расчёт дат по длительности тура, снимок программы при создании группы,
 * проверка занятости гида, свободные места и ближайшие группы.
 */
@Service
public class TourProgramService {

    public static final String GROUP_OPEN = "OPEN";
    public static final String GROUP_CANCELLED = "CANCELLED";
    public static final int DEFAULT_CAPACITY = 10;
    public static final int MIN_CAPACITY = 2;
    public static final int DEFAULT_DURATION_DAYS = 7;

    private final TourProgramItemRepository templateRepository;
    private final GroupProgramItemRepository groupProgramRepository;
    private final TourJournalRepository journalRepository;
    private final EventRepository eventRepository;
    private final TourRepository tourRepository;
    private final GroupRepository groupRepository;
    private final GuideRepository guideRepository;
    private final TouristsGroupRepository touristsGroupRepository;
    private final ContractRepository contractRepository;

    public TourProgramService(TourProgramItemRepository templateRepository,
                              GroupProgramItemRepository groupProgramRepository,
                              TourJournalRepository journalRepository,
                              EventRepository eventRepository,
                              TourRepository tourRepository,
                              GroupRepository groupRepository,
                              GuideRepository guideRepository,
                              TouristsGroupRepository touristsGroupRepository,
                              ContractRepository contractRepository) {
        this.templateRepository = templateRepository;
        this.groupProgramRepository = groupProgramRepository;
        this.journalRepository = journalRepository;
        this.eventRepository = eventRepository;
        this.tourRepository = tourRepository;
        this.groupRepository = groupRepository;
        this.guideRepository = guideRepository;
        this.touristsGroupRepository = touristsGroupRepository;
        this.contractRepository = contractRepository;
    }

    public int durationDays(Tour tour) {
        if (tour.getDurationDays() != null && tour.getDurationDays() > 0) {
            return tour.getDurationDays();
        }
        ZoneId zone = TourTimezones.zone(tour);
        if (tour.getStartDate() != null && tour.getFinishDate() != null) {
            long days = ChronoUnit.DAYS.between(
                    tour.getStartDate().atZone(zone).toLocalDate(),
                    tour.getFinishDate().atZone(zone).toLocalDate()) + 1;
            return (int) Math.max(1, days);
        }
        return DEFAULT_DURATION_DAYS;
    }

    public LocalTime startLocalTime(Tour tour) {
        if (tour.getStartDate() != null) {
            return tour.getStartDate().atZone(TourTimezones.zone(tour)).toLocalTime()
                    .withSecond(0).withNano(0);
        }
        return LocalTime.of(14, 0);
    }

    public Instant startInstant(Tour tour, LocalDate localStartDate) {
        return ZonedDateTime.of(localStartDate, startLocalTime(tour), TourTimezones.zone(tour))
                .toInstant();
    }

    public Instant finishInstant(Tour tour, Instant start) {
        ZoneId zone = TourTimezones.zone(tour);
        ZonedDateTime zoned = start.atZone(zone);
        return zoned.plusDays(Math.max(0, durationDays(tour) - 1L)).toInstant();
    }

    /** Шаблон программы: из новой таблицы, а для старых/демо-туров — из бортового журнала. */
    public List<TourProgramItem> templateItems(Tour tour) {
        List<TourProgramItem> persisted = templateRepository
                .findByTourIdOrderByDayOffsetAscStartTimeMinutesAscSortOrderAsc(tour.getId());
        if (!persisted.isEmpty()) {
            return persisted;
        }
        return deriveFromJournal(tour);
    }

    @Transactional
    public List<TourProgramItem> ensureTemplateItems(Tour tour) {
        if (templateRepository.existsByTourId(tour.getId())) {
            return templateRepository
                    .findByTourIdOrderByDayOffsetAscStartTimeMinutesAscSortOrderAsc(tour.getId());
        }
        List<TourProgramItem> derived = deriveFromJournal(tour);
        for (TourProgramItem item : derived) {
            if (item.getId() == null) {
                item.setId(UUID.randomUUID().toString());
            }
        }
        return templateRepository.saveAll(derived);
    }

    private List<TourProgramItem> deriveFromJournal(Tour tour) {
        ZoneId zone = TourTimezones.zone(tour);
        List<TourJournal> journal = journalRepository.findByTourIdOrderByStartDateAsc(tour.getId());
        if (journal.isEmpty()) {
            return List.of();
        }
        LocalDate base = tour.getStartDate() != null
                ? tour.getStartDate().atZone(zone).toLocalDate()
                : journal.get(0).getStartDate().atZone(zone).toLocalDate();
        int duration = durationDays(tour);
        List<TourProgramItem> result = new ArrayList<>();
        int order = 0;
        for (TourJournal row : journal) {
            EventEntity event = eventRepository.findById(row.getEventId()).orElse(null);
            ZonedDateTime local = row.getStartDate().atZone(zone);
            int day = (int) Math.max(0, Math.min(duration - 1L,
                    ChronoUnit.DAYS.between(base, local.toLocalDate())));
            TourProgramItem item = new TourProgramItem();
            item.setTourId(tour.getId());
            item.setDayOffset(day);
            item.setStartTimeMinutes(local.getHour() * 60 + local.getMinute());
            item.setEventName(event != null ? event.getName() : "Мероприятие");
            item.setDuration(event != null && event.getDuration() != null ? event.getDuration() : 60);
            item.setType(event != null && event.getType() != null ? event.getType() : 0);
            item.setSortOrder(order++);
            result.add(item);
        }
        result.sort(Comparator.comparing(TourProgramItem::getDayOffset)
                .thenComparing(TourProgramItem::getStartTimeMinutes)
                .thenComparing(TourProgramItem::getSortOrder));
        return result;
    }

    /** Создаёт снимок программы для группы; последующие изменения шаблона её не затрагивают. */
    @Transactional
    public void snapshotGroupProgram(GroupEntity group, Tour tour) {
        if (group.getStartDate() == null) {
            return;
        }
        groupProgramRepository.deleteByGroupId(group.getId());
        ZoneId zone = TourTimezones.zone(tour);
        LocalDate groupStart = group.getStartDate().atZone(zone).toLocalDate();
        int duration = durationDays(tour);
        List<GroupProgramItem> created = new ArrayList<>();
        for (TourProgramItem template : templateItems(tour)) {
            int day = Math.max(0, Math.min(duration - 1, template.getDayOffset() == null ? 0 : template.getDayOffset()));
            int minutes = Math.max(0, Math.min(1439, template.getStartTimeMinutes() == null ? 0 : template.getStartTimeMinutes()));
            LocalTime time = LocalTime.of(minutes / 60, minutes % 60);
            Instant start = ZonedDateTime.of(groupStart.plusDays(day), time, zone).toInstant();
            int eventDuration = template.getDuration() == null ? 60 : Math.max(1, template.getDuration());
            GroupProgramItem item = new GroupProgramItem();
            item.setId(UUID.randomUUID().toString());
            item.setGroupId(group.getId());
            item.setDayOffset(day);
            item.setEventId(template.getEventId());
            item.setEventName(template.getEventName());
            item.setEventDescription(template.getEventDescription());
            item.setStartDate(start);
            item.setFinishDate(start.plus(Duration.ofMinutes(eventDuration)));
            item.setDuration(eventDuration);
            item.setType(template.getType() == null ? 0 : template.getType());
            item.setStatus(0);
            item.setManualStatus(false);
            item.setReminderSent(false);
            created.add(item);
        }
        groupProgramRepository.saveAll(created);
    }

    public List<GroupProgramItem> groupProgram(String groupId) {
        return groupProgramRepository.findByGroupIdOrderByStartDateAsc(groupId);
    }

    /** Старт группы — жёсткая граница для первого мероприятия программы. */
    public void validateGroupStart(GroupEntity group, Tour tour) {
        if (group.getStartDate() == null || tour == null) {
            return;
        }
        List<TourProgramItem> items = templateItems(tour);
        if (items.isEmpty()) {
            return;
        }
        TourProgramItem first = items.get(0);
        int day = Math.max(0, Math.min(durationDays(tour) - 1, first.getDayOffset() == null ? 0 : first.getDayOffset()));
        int minutes = Math.max(0, Math.min(1439, first.getStartTimeMinutes() == null ? 0 : first.getStartTimeMinutes()));
        ZoneId zone = TourTimezones.zone(tour);
        LocalDate groupStartDate = group.getStartDate().atZone(zone).toLocalDate();
        LocalTime time = LocalTime.of(minutes / 60, minutes % 60);
        Instant firstStart = ZonedDateTime.of(groupStartDate.plusDays(day), time, zone).toInstant();
        if (firstStart.isBefore(group.getStartDate())) {
            throw new com.whosbigboy.tutandtam.exception.BadRequestException(
                    "Время старта группы не может быть позже начала первого мероприятия ("
                            + time + " в день " + (day + 1) + ")");
        }
    }

    public int participants(GroupEntity group) {
        return (int) touristsGroupRepository.sumParticipantsByGroup(group.getId());
    }

    public int freeSeats(GroupEntity group) {
        int capacity = group.getCapacity() == null ? DEFAULT_CAPACITY : group.getCapacity();
        long reserved = contractRepository.sumPendingTouristsByGroup(group.getId());
        return (int) Math.max(0, capacity - participants(group) - reserved);
    }

    public ContractDtos.PublicGroupResponse toPublicGroup(GroupEntity group) {
        String guideName = group.getGuideId() == null ? null
                : guideRepository.findById(group.getGuideId()).map(Guide::getFio).orElse(null);
        return new ContractDtos.PublicGroupResponse(
                group.getId(), group.getName(), group.getStartDate(), group.getFinishDate(),
                group.getCapacity() == null ? DEFAULT_CAPACITY : group.getCapacity(),
                freeSeats(group), participants(group), group.getGuideId(), guideName);
    }

    public List<ContractDtos.PublicGroupResponse> nearestGroups(Tour tour, int limit, Instant now) {
        return groupRepository.findUpcomingOpenByTour(tour.getId(), now).stream()
                .map(this::toPublicGroup)
                .filter(group -> group.freeSeats() != null && group.freeSeats() > 0)
                .limit(Math.max(1, limit))
                .toList();
    }

    public List<GroupEntity> upcomingGroups(Tour tour, Instant now) {
        return groupRepository.findUpcomingOpenByTour(tour.getId(), now);
    }

    /**
     * Правило гида: новый тур может начинаться только на следующий календарный день
     * после окончания предыдущего (или позже). Сравниваем локальные даты туров.
     */
    public boolean guideAvailable(String guideId, Tour tour, Instant start, Instant finish, String excludeGroupId) {
        if (guideId == null || start == null || finish == null) {
            return true;
        }
        ZoneId newZone = TourTimezones.zone(tour);
        LocalDate newStart = start.atZone(newZone).toLocalDate();
        LocalDate newFinish = finish.atZone(newZone).toLocalDate();
        for (GroupEntity existing : groupRepository.findByGuideIdAndStatusNot(guideId, GROUP_CANCELLED)) {
            if (excludeGroupId != null && excludeGroupId.equals(existing.getId())) {
                continue;
            }
            if (existing.getStartDate() == null || existing.getFinishDate() == null) {
                continue;
            }
            ZoneId existingZone = existing.getTourId() == null ? newZone
                    : tourRepository.findById(existing.getTourId()).map(TourTimezones::zone).orElse(newZone);
            LocalDate oldStart = existing.getStartDate().atZone(existingZone).toLocalDate();
            LocalDate oldFinish = existing.getFinishDate().atZone(existingZone).toLocalDate();
            boolean overlap = !newStart.isAfter(oldFinish) && !oldStart.isAfter(newFinish);
            if (overlap) {
                return false;
            }
        }
        return true;
    }

    public boolean guideAvailableForGroup(String guideId, Tour tour, Instant start, Instant finish, String excludeGroupId) {
        return guideAvailable(guideId, tour, start, finish, excludeGroupId);
    }

    public List<Guide> freeGuides(Tour tour, Instant start, Instant finish, String excludeGuideId) {
        return guideRepository.findAll().stream()
                .filter(guide -> excludeGuideId == null || !excludeGuideId.equals(guide.getId()))
                .filter(guide -> guideAvailable(guide.getId(), tour, start, finish, null))
                .sorted(Comparator.comparing(Guide::getFio, Comparator.nullsLast(String::compareToIgnoreCase)))
                .toList();
    }

    public Optional<Guide> pickRandomFreeGuide(Tour tour, Instant start, Instant finish) {
        List<Guide> free = freeGuides(tour, start, finish, null);
        if (free.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(free.get(ThreadLocalRandom.current().nextInt(free.size())));
    }

    public Guide requireGuide(String id) {
        return guideRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Гид не найден"));
    }

    public Tour requireTour(String id) {
        return tourRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Тур не найден"));
    }
}
