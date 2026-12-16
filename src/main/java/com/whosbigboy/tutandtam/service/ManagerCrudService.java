package com.whosbigboy.tutandtam.service;

import com.whosbigboy.tutandtam.dto.ManagerDtos;
import com.whosbigboy.tutandtam.entity.EventEntity;
import com.whosbigboy.tutandtam.entity.GroupEntity;
import com.whosbigboy.tutandtam.entity.GroupProgramItem;
import com.whosbigboy.tutandtam.entity.Guide;
import com.whosbigboy.tutandtam.entity.Tour;
import com.whosbigboy.tutandtam.entity.TourJournal;
import com.whosbigboy.tutandtam.entity.TourProgramItem;
import com.whosbigboy.tutandtam.entity.Tourist;
import com.whosbigboy.tutandtam.entity.TouristsGroup;
import com.whosbigboy.tutandtam.exception.BadRequestException;
import com.whosbigboy.tutandtam.exception.ConflictException;
import com.whosbigboy.tutandtam.exception.NotFoundException;
import com.whosbigboy.tutandtam.repository.EventRepository;
import com.whosbigboy.tutandtam.repository.GroupProgramItemRepository;
import com.whosbigboy.tutandtam.repository.GroupRepository;
import com.whosbigboy.tutandtam.repository.GuideRepository;
import com.whosbigboy.tutandtam.repository.ManagerRepository;
import com.whosbigboy.tutandtam.repository.TourJournalRepository;
import com.whosbigboy.tutandtam.repository.TourProgramItemRepository;
import com.whosbigboy.tutandtam.repository.TourRepository;
import com.whosbigboy.tutandtam.repository.TouristRepository;
import com.whosbigboy.tutandtam.repository.TouristsGroupRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.Duration;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;

/**
 * CRUD менеджера: туристы, туры, группы, участники, мероприятия, журнал.
 * Все списки поддерживают поиск (q), фильтры и сортировку с белым списком полей.
 */
@Service
@Transactional
public class ManagerCrudService {

    private static final int MAX_PAGE_SIZE = 100;
    private static final DateTimeFormatter PROGRAM_TIME =
            DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm", Locale.forLanguageTag("ru"));

    private static final Map<String, String> TOURIST_SORT = Map.of("fio", "fio", "email", "email",
            "createdAt", "createdAt", "id", "id");
    private static final Map<String, String> TOUR_SORT = Map.of("name", "name", "startDate", "startDate",
            "price", "price", "active", "active", "id", "id", "createdAt", "createdAt");
    private static final Map<String, String> GROUP_SORT = Map.of("name", "name",
            "creationDatetime", "creationDatetime", "id", "id");
    private static final Map<String, String> EVENT_SORT = Map.of("name", "name", "datetime", "datetime",
            "id", "id");
    private static final Map<String, String> JOURNAL_SORT = Map.of("startDate", "startDate",
            "status", "status", "id", "id");

    private final TouristRepository touristRepository;
    private final TourRepository tourRepository;
    private final GroupRepository groupRepository;
    private final EventRepository eventRepository;
    private final TourJournalRepository journalRepository;
    private final TouristsGroupRepository memberRepository;
    private final ManagerRepository managerRepository;
    private final GuideRepository guideRepository;
    private final TourProgramItemRepository templateProgramRepository;
    private final GroupProgramItemRepository groupProgramRepository;
    private final TourProgramService programService;
    private final GroupSupport groupSupport;
    private final NotificationGateway notificationGateway;
    private final ApplicationEventPublisher eventPublisher;

    public ManagerCrudService(TouristRepository touristRepository, TourRepository tourRepository,
                              GroupRepository groupRepository, EventRepository eventRepository,
                              TourJournalRepository journalRepository, TouristsGroupRepository memberRepository,
                              ManagerRepository managerRepository, GuideRepository guideRepository,
                              TourProgramItemRepository templateProgramRepository,
                              GroupProgramItemRepository groupProgramRepository,
                              TourProgramService programService, GroupSupport groupSupport,
                              NotificationGateway notificationGateway,
                              ApplicationEventPublisher eventPublisher) {
        this.touristRepository = touristRepository;
        this.tourRepository = tourRepository;
        this.groupRepository = groupRepository;
        this.eventRepository = eventRepository;
        this.journalRepository = journalRepository;
        this.memberRepository = memberRepository;
        this.managerRepository = managerRepository;
        this.guideRepository = guideRepository;
        this.templateProgramRepository = templateProgramRepository;
        this.groupProgramRepository = groupProgramRepository;
        this.programService = programService;
        this.groupSupport = groupSupport;
        this.notificationGateway = notificationGateway;
        this.eventPublisher = eventPublisher;
    }

    // ---------------- Туристы ----------------

    public ManagerDtos.PageResponse<ManagerDtos.TouristResponse> tourists(String q, int page, int size, String sort) {
        return page(touristRepository.search(safe(q), pageRequest(page, size, sort, TOURIST_SORT)),
                this::toTourist, sort);
    }

    public ManagerDtos.TouristResponse tourist(String id) {
        return toTourist(findTourist(id));
    }

    public ManagerDtos.TouristResponse createTourist(ManagerDtos.TouristRequest request) {
        Tourist tourist = new Tourist();
        tourist.setId(UUID.randomUUID().toString());
        apply(request, tourist);
        if (request.createdAt() == null) {
            tourist.setCreatedAt(Instant.now());
        }
        return toTourist(touristRepository.save(tourist));
    }

    public ManagerDtos.TouristResponse updateTourist(String id, ManagerDtos.TouristRequest request) {
        Tourist tourist = findTourist(id);
        apply(request, tourist);
        return toTourist(touristRepository.save(tourist));
    }

    public void deleteTourist(String id) {
        Tourist tourist = findTourist(id);
        if (memberRepository.existsByTouristId(id)) {
            throw new ConflictException("Нельзя удалить туриста, пока он состоит в группе");
        }
        touristRepository.delete(tourist);
    }

    // ---------------- Туры ----------------

    public ManagerDtos.PageResponse<ManagerDtos.TourResponse> tours(String q, Boolean active, int page, int size,
                                                                    String sort) {
        return page(tourRepository.search(safe(q), active, pageRequest(page, size, sort, TOUR_SORT)),
                this::toTour, sort);
    }

    public ManagerDtos.TourResponse tour(String id) {
        return toTour(findTour(id));
    }

    public ManagerDtos.TourResponse createTour(ManagerDtos.TourRequest request) {
        if (request.startDate() != null) {
            FieldRules.startNotPast(request.startDate());
        }
        Tour tour = new Tour();
        tour.setId(UUID.randomUUID().toString());
        apply(request, tour);
        if (tour.getCreatedAt() == null) {
            tour.setCreatedAt(Instant.now());
        }
        return toTour(tourRepository.save(tour));
    }

    public ManagerDtos.TourResponse updateTour(String id, ManagerDtos.TourRequest request) {
        Tour tour = findTour(id);
        String oldName = tour.getName();
        String oldDescription = tour.getDescription();
        Instant oldStart = tour.getStartDate();
        Instant oldFinish = tour.getFinishDate();
        String before = tourSignature(tour);
        apply(request, tour);
        Tour saved = tourRepository.save(tour);
        if (!before.equals(tourSignature(saved))) {
            List<ProgramChange> changes = new ArrayList<>();
            if (!Objects.equals(oldName, saved.getName())) {
                changes.add(ProgramChange.changed("Название тура", oldName, saved.getName()));
            }
            if (!Objects.equals(oldDescription, saved.getDescription())) {
                changes.add(ProgramChange.changed("Описание тура", shortText(oldDescription), shortText(saved.getDescription())));
            }
            if (!Objects.equals(oldStart, saved.getStartDate()) || !Objects.equals(oldFinish, saved.getFinishDate())) {
                changes.add(ProgramChange.changed("Даты тура",
                        formatPeriod(oldStart, oldFinish), formatPeriod(saved.getStartDate(), saved.getFinishDate())));
            }
            publishProgramChange(saved.getId(), changes);
        }
        return toTour(saved);
    }

    public void deleteTour(String id) {
        Tour tour = findTour(id);
        if (!groupRepository.findByTourId(id).isEmpty()) {
            throw new ConflictException("Нельзя удалить тур, пока существуют связанные группы");
        }
        if (!journalRepository.findByTourIdOrderByStartDateAsc(id).isEmpty()) {
            throw new ConflictException("Нельзя удалить тур, пока существуют записи журнала");
        }
        if (templateProgramRepository.existsByTourId(id)) {
            throw new ConflictException("Нельзя удалить тур, пока существует его программа");
        }
        tourRepository.delete(tour);
    }

    // ---------------- Группы ----------------

    public ManagerDtos.PageResponse<ManagerDtos.GroupResponse> groups(String q, String tourId, String status,
                                                                      String guideId, Instant dateFrom, Instant dateTo,
                                                                      String seats, int page, int size, String sort) {
        if (page < 0 || size < 1 || size > MAX_PAGE_SIZE) {
            throw new BadRequestException("Параметры page и size некорректны: page >= 0, 1 <= size <= 100");
        }
        String query = safe(q);
        String tour = safe(tourId);
        String st = safe(status).toUpperCase(Locale.ROOT);
        String guide = safe(guideId);
        Instant fromBound = dateFrom != null ? dateFrom : Instant.EPOCH;
        Instant toBound = dateTo != null ? dateTo : Instant.parse("9999-12-31T23:59:59Z");
        List<GroupEntity> all = groupRepository.searchFiltered(query, tour, st, guide, fromBound, toBound);
        if (seats != null && !seats.isBlank()) {
            boolean wantFree = "free".equalsIgnoreCase(seats);
            boolean wantFull = "full".equalsIgnoreCase(seats);
            if (wantFree || wantFull) {
                all = all.stream().filter(g -> wantFree == (programService.freeSeats(g) > 0)).toList();
            }
        }
        String sortSpec = sort == null || sort.isBlank() ? "startDate,asc" : sort;
        String[] parts = sortSpec.split(",");
        String field = switch (parts[0].trim()) {
            case "name" -> "name";
            case "creationDatetime" -> "creationDatetime";
            case "startDate" -> "startDate";
            default -> "startDate";
        };
        boolean desc = parts.length > 1 && "desc".equalsIgnoreCase(parts[1].trim());
        Comparator<GroupEntity> comparator = switch (field) {
            case "name" -> Comparator.comparing(GroupEntity::getName, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER));
            case "creationDatetime" -> Comparator.comparing(GroupEntity::getCreationDatetime, Comparator.nullsLast(Comparator.naturalOrder()));
            default -> Comparator.comparing(GroupEntity::getStartDate, Comparator.nullsLast(Comparator.naturalOrder()));
        };
        if (desc) {
            comparator = comparator.reversed();
        }
        List<GroupEntity> sorted = new ArrayList<>(all);
        sorted.sort(comparator.thenComparing(GroupEntity::getId));
        int total = sorted.size();
        int from = Math.min(total, page * size);
        int to = Math.min(total, from + size);
        List<ManagerDtos.GroupResponse> content = sorted.subList(from, to).stream().map(this::toGroup).toList();
        int totalPages = size == 0 ? 0 : (int) Math.ceil(total / (double) size);
        return new ManagerDtos.PageResponse<>(content, page, size, total, totalPages, field + "," + (desc ? "desc" : "asc"));
    }

    @Deprecated
    public ManagerDtos.PageResponse<ManagerDtos.GroupResponse> groups(String q, String tourId, int page, int size,
                                                                      String sort) {
        return groups(q, tourId, null, null, null, null, null, page, size, sort);
    }

    public ManagerDtos.GroupResponse group(String id) {
        return toGroup(findGroup(id));
    }

    public ManagerDtos.GroupResponse createGroup(ManagerDtos.GroupRequest request) {
        validateGroupLinks(request);
        GroupEntity group = new GroupEntity();
        group.setId(UUID.randomUUID().toString());
        apply(request, group);
        if (request.creationDatetime() == null) {
            group.setCreationDatetime(Instant.now());
        }
        validateGroupGuide(group, null);
        if (group.getTourId() != null && group.getStartDate() != null) {
            programService.validateGroupStart(group, findTour(group.getTourId()));
        }
        GroupEntity saved = groupRepository.save(group);
        if (saved.getTourId() != null && saved.getStartDate() != null) {
            programService.snapshotGroupProgram(saved, findTour(saved.getTourId()));
        }
        return toGroup(saved);
    }

    public ManagerDtos.GroupResponse updateGroup(String id, ManagerDtos.GroupRequest request) {
        validateGroupLinks(request);
        GroupEntity group = findGroup(id);
        Instant oldStart = group.getStartDate();
        apply(request, group);
        validateGroupGuide(group, id);
        if (group.getTourId() != null && group.getStartDate() != null) {
            programService.validateGroupStart(group, findTour(group.getTourId()));
        }
        GroupEntity saved = groupRepository.save(group);
        if (saved.getTourId() != null && saved.getStartDate() != null
                && !Objects.equals(oldStart, saved.getStartDate())) {
            programService.snapshotGroupProgram(saved, findTour(saved.getTourId()));
        }
        return toGroup(saved);
    }

    private void validateGroupGuide(GroupEntity group, String excludeGroupId) {
        if (group.getGuideId() == null || group.getTourId() == null
                || group.getStartDate() == null || group.getFinishDate() == null) {
            return;
        }
        if (TourProgramService.GROUP_CANCELLED.equals(group.getStatus())) {
            return;
        }
        Tour tour = findTour(group.getTourId());
        if (!programService.guideAvailable(group.getGuideId(), tour, group.getStartDate(),
                group.getFinishDate(), excludeGroupId)) {
            throw new BadRequestException("Гид уже занят в эти даты (следующий тур можно начинать только на следующий день после окончания предыдущего)");
        }
    }

    public void deleteGroup(String id) {
        GroupEntity group = findGroup(id);
        if (memberRepository.existsByGroupId(id)) {
            throw new ConflictException("Нельзя удалить группу, пока в ней есть туристы");
        }
        groupProgramRepository.deleteByGroupId(id);
        groupRepository.delete(group);
    }

    public List<ManagerDtos.GuideOption> guides() {
        return guideRepository.findAll(Sort.by("fio")).stream()
                .map(guide -> new ManagerDtos.GuideOption(guide.getId(), guide.getFio(), guide.getEmail(),
                        guide.getSocialId()))
                .toList();
    }

    // ---------------- Программа тура (шаблон) ----------------

    public List<ManagerDtos.TemplateProgramResponse> templateProgram(String tourId) {
        Tour tour = findTour(tourId);
        return programService.ensureTemplateItems(tour).stream()
                .map(this::toTemplateProgram)
                .toList();
    }

    public ManagerDtos.TemplateProgramResponse createTemplateProgramItem(String tourId,
                                                                          ManagerDtos.TemplateProgramRequest request) {
        Tour tour = findTour(tourId);
        int day = requireTemplateDay(tour, request.dayOffset());
        int start = requireMinutes(request.startTimeMinutes(), "Время начала");
        EventEntity event = request.eventId() == null || request.eventId().isBlank()
                ? null : findEvent(request.eventId());
        String name = event != null ? event.getName()
                : FieldRules.title(request.eventName() == null ? "Мероприятие" : request.eventName(), "Название мероприятия");
        int type = event != null ? (event.getType() == null ? 0 : event.getType())
                : (request.type() == null ? 0 : request.type());
        String description = event != null ? event.getDescription()
                : trimTo(request.eventName() == null ? null : request.eventName(), 500);
        int duration = resolveDuration(request, event);
        validateInterval(start, duration);
        validateTemplateCollision(tour, null, day, start, duration);
        TourProgramItem item = new TourProgramItem();
        item.setId(UUID.randomUUID().toString());
        item.setTourId(tourId);
        item.setDayOffset(day);
        item.setStartTimeMinutes(start);
        item.setEventId(event != null ? event.getId() : null);
        item.setEventName(name);
        item.setEventDescription(description);
        item.setDuration(duration);
        item.setType(type);
        item.setSortOrder(0);
        return toTemplateProgram(templateProgramRepository.save(item));
    }

    public ManagerDtos.TemplateProgramResponse updateTemplateProgramItem(String tourId, String itemId,
                                                                          ManagerDtos.TemplateProgramRequest request) {
        Tour tour = findTour(tourId);
        int day = requireTemplateDay(tour, request.dayOffset());
        int start = requireMinutes(request.startTimeMinutes(), "Время начала");
        TourProgramItem item = templateProgramRepository.findById(itemId)
                .orElseThrow(() -> new NotFoundException("Пункт программы не найден"));
        if (!tourId.equals(item.getTourId())) {
            throw new BadRequestException("Пункт программы не относится к указанному туру");
        }
        EventEntity event = request.eventId() == null || request.eventId().isBlank()
                ? null : findEvent(request.eventId());
        int duration = resolveDuration(request, event != null ? event : null);
        if (request.duration() == null && request.finishTimeMinutes() == null && event == null) {
            duration = item.getDuration() == null ? 60 : item.getDuration();
        }
        validateInterval(start, duration);

        List<TourProgramItem> items = new ArrayList<>(
                templateProgramRepository.findByTourIdOrderByDayOffsetAscStartTimeMinutesAscSortOrderAsc(tourId));
        if (items.isEmpty()) {
            items.addAll(programService.ensureTemplateItems(tour));
        }
        TourProgramItem current = items.stream().filter(it -> itemId.equals(it.getId())).findFirst().orElse(item);
        int oldStartAbs = oldAbs(current);
        int oldEndAbs = oldStartAbs + (current.getDuration() == null ? 60 : current.getDuration());
        int newStartAbs = day * 1440 + start;
        int newEndAbs = newStartAbs + duration;
        int newDayEnd = day * 1440 + 1439;
        if (newEndAbs > newDayEnd) {
            throw new BadRequestException("Мероприятие не должно выходить за пределы дня (до 23:59)");
        }
        if (event != null) {
            current.setEventId(event.getId());
            current.setEventName(event.getName());
            current.setEventDescription(event.getDescription());
            current.setType(event.getType() == null ? 0 : event.getType());
        } else if (request.eventName() != null && !request.eventName().isBlank()) {
            current.setEventName(FieldRules.title(request.eventName(), "Название мероприятия"));
        }
        if (event == null && request.type() != null) {
            current.setType(request.type());
        }
        current.setEventDescription(current.getEventDescription() == null ? null
                : trimTo(current.getEventDescription(), 500));

        int delta = 0;
        if (day == (current.getDayOffset() == null ? 0 : current.getDayOffset())) {
            delta = Math.max(0, Math.max(newStartAbs - oldStartAbs, newEndAbs - oldEndAbs));
        }
        current.setDayOffset(day);
        current.setStartTimeMinutes(start);
        current.setDuration(duration);
        List<TourProgramItem> shifted = new ArrayList<>();
        if (delta > 0) {
            for (TourProgramItem other : items) {
                if (itemId.equals(other.getId())) {
                    continue;
                }
                int oStart = oldAbs(other);
                if (oStart > oldStartAbs) {
                    int shiftedStart = oldAbs(other) + delta;
                    int oDuration = other.getDuration() == null ? 60 : other.getDuration();
                    int shiftedEnd = shiftedStart + oDuration;
                    int oDay = other.getDayOffset() == null ? 0 : other.getDayOffset();
                    if (shiftedEnd > oDay * 1440 + 1439) {
                        throw new BadRequestException("Сдвиг выводит мероприятие «" + other.getEventName()
                                + "» за пределы дня (до 23:59) — измените время вручную");
                    }
                    other.setStartTimeMinutes(shiftedStart - oDay * 1440);
                    shifted.add(other);
                }
            }
        }
        // Проверяем отсутствие наложений во всём шаблоне (без сохранения при ошибке).
        List<TourProgramItem> finalItems = new ArrayList<>();
        for (TourProgramItem it : items) {
            finalItems.add(itemId.equals(it.getId()) ? current : it);
        }
        validateNoTemplateOverlaps(finalItems);
        templateProgramRepository.saveAll(shifted);
        return toTemplateProgram(templateProgramRepository.save(current));
    }

    public void deleteTemplateProgramItem(String tourId, String itemId) {
        findTour(tourId);
        TourProgramItem item = templateProgramRepository.findById(itemId)
                .orElseThrow(() -> new NotFoundException("Пункт программы не найден"));
        if (!tourId.equals(item.getTourId())) {
            throw new BadRequestException("Пункт программы не относится к указанному туру");
        }
        templateProgramRepository.delete(item);
    }

    private int requireTemplateDay(Tour tour, Integer dayOffset) {
        int duration = programService.durationDays(tour);
        if (dayOffset == null || dayOffset < 0 || dayOffset >= duration) {
            throw new BadRequestException("День программы должен быть от 1 до " + duration);
        }
        return dayOffset;
    }

    private int requireMinutes(Integer value, String field) {
        if (value == null || value < 0 || value > 1439) {
            throw new BadRequestException(field + ": укажите время в формате ЧЧ:ММ");
        }
        return value;
    }

    private int resolveDuration(ManagerDtos.TemplateProgramRequest request, EventEntity event) {
        if (request.finishTimeMinutes() != null) {
            int start = request.startTimeMinutes() == null ? 0 : request.startTimeMinutes();
            int duration = request.finishTimeMinutes() - start;
            if (duration < 1) {
                throw new BadRequestException("Время окончания не может быть раньше времени начала");
            }
            return duration;
        }
        if (request.duration() != null) {
            return FieldRules.boundedInt(request.duration(), 1, FieldRules.EVENT_DURATION_MAX, "Длительность");
        }
        if (event != null && event.getDuration() != null) {
            return event.getDuration();
        }
        return 60;
    }

    private void validateInterval(int start, int duration) {
        if (duration < 1 || duration > FieldRules.EVENT_DURATION_MAX) {
            throw new BadRequestException("Длительность: от 1 до " + FieldRules.EVENT_DURATION_MAX + " минут");
        }
        if (start + duration > 1439) {
            throw new BadRequestException("Мероприятие не должно выходить за пределы дня (до 23:59)");
        }
    }

    private int oldAbs(TourProgramItem item) {
        int day = item.getDayOffset() == null ? 0 : item.getDayOffset();
        int start = item.getStartTimeMinutes() == null ? 0 : item.getStartTimeMinutes();
        return day * 1440 + start;
    }

    private void validateTemplateCollision(Tour tour, String excludeId, int day, int start, int duration) {
        int end = start + duration;
        for (TourProgramItem other : programService.templateItems(tour)) {
            if (excludeId != null && excludeId.equals(other.getId())) {
                continue;
            }
            if ((other.getDayOffset() == null ? 0 : other.getDayOffset()) != day) {
                continue;
            }
            int oStart = other.getStartTimeMinutes() == null ? 0 : other.getStartTimeMinutes();
            int oEnd = oStart + (other.getDuration() == null ? 60 : other.getDuration());
            if (start < oEnd && oStart < end) {
                throw new BadRequestException("Мероприятие пересекается с «" + other.getEventName() + "» в этот день");
            }
        }
    }

    private void validateNoTemplateOverlaps(List<TourProgramItem> items) {
        List<TourProgramItem> sorted = items.stream()
                .sorted(Comparator.comparingInt(this::oldAbs)).toList();
        for (int i = 0; i < sorted.size(); i++) {
            TourProgramItem current = sorted.get(i);
            int start = oldAbs(current);
            int end = start + (current.getDuration() == null ? 60 : current.getDuration());
            int day = current.getDayOffset() == null ? 0 : current.getDayOffset();
            if (end > day * 1440 + 1439) {
                throw new BadRequestException("Мероприятие «" + current.getEventName()
                        + "» выходит за пределы дня (до 23:59)");
            }
            if (i > 0) {
                TourProgramItem prev = sorted.get(i - 1);
                int prevEnd = oldAbs(prev) + (prev.getDuration() == null ? 60 : prev.getDuration());
                if (start < prevEnd) {
                    throw new BadRequestException("Мероприятие «" + current.getEventName()
                            + "» пересекается с «" + prev.getEventName() + "»");
                }
            }
        }
    }

    private String trimTo(String value, int max) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.length() <= max ? trimmed : trimmed.substring(0, max);
    }

    private ManagerDtos.TemplateProgramResponse toTemplateProgram(TourProgramItem item) {
        int minutes = item.getStartTimeMinutes() == null ? 0 : item.getStartTimeMinutes();
        int duration = item.getDuration() == null ? 60 : item.getDuration();
        int finish = Math.min(1439, minutes + duration);
        return new ManagerDtos.TemplateProgramResponse(
                item.getId(), item.getTourId(), item.getDayOffset(), minutes,
                String.format("%02d:%02d", minutes / 60, minutes % 60),
                item.getEventName(), duration, item.getType(),
                JournalStatus.eventTypeLabel(item.getType() == null ? 0 : item.getType()),
                item.getEventId(), item.getEventDescription(), finish,
                String.format("%02d:%02d", finish / 60, finish % 60));
    }

    // ---------------- Программа конкретной группы ----------------

    public List<ManagerDtos.GroupProgramResponse> groupProgram(String groupId) {
        findGroup(groupId);
        return groupProgramRepository.findByGroupIdOrderByStartDateAsc(groupId).stream()
                .map(this::toGroupProgram)
                .toList();
    }

    public List<ManagerDtos.GroupProgramEntry> groupProgramEntries(String tourId, String groupId) {
        return buildGroupProgramEntries(tourId, groupId);
    }

    private List<ManagerDtos.GroupProgramEntry> buildGroupProgramEntries(String tourId, String groupId) {
        String tourFilter = safe(tourId);
        String groupFilter = safe(groupId);
        List<GroupProgramItem> all = groupProgramRepository.findAll();
        List<ManagerDtos.GroupProgramEntry> result = new ArrayList<>();
        Instant now = Instant.now();
        for (GroupProgramItem item : all) {
            GroupEntity group = groupRepository.findById(item.getGroupId()).orElse(null);
            if (group == null) {
                continue;
            }
            if (!tourFilter.isEmpty() && !tourFilter.equals(group.getTourId())) {
                continue;
            }
            if (!groupFilter.isEmpty() && !groupFilter.equals(group.getId())) {
                continue;
            }
            Tour tour = group.getTourId() == null ? null : tourRepository.findById(group.getTourId()).orElse(null);
            JournalStatus status = JournalStatus.resolveGroup(item, now);
            result.add(new ManagerDtos.GroupProgramEntry(
                    item.getId(), item.getGroupId(), group.getName(),
                    group.getTourId(), tour != null ? tour.getName() : null,
                    item.getEventId(), item.getEventName(), item.getEventDescription(),
                    item.getStartDate(), item.getFinishDate(), item.getDuration(), item.getType(),
                    JournalStatus.eventTypeLabel(item.getType() == null ? 0 : item.getType()),
                    item.getDayOffset(), status.code(), status.label(), status.color(),
                    Boolean.TRUE.equals(item.getManualStatus()), item.getReminderSent()));
        }
        result.sort(Comparator.comparing(ManagerDtos.GroupProgramEntry::startDate,
                Comparator.nullsLast(Comparator.naturalOrder())));
        // Сначала ближайшие будущие (по возрастанию старта), затем прошедшие (от ближайших к текущему).
        List<ManagerDtos.GroupProgramEntry> upcoming = new ArrayList<>();
        List<ManagerDtos.GroupProgramEntry> past = new ArrayList<>();
        for (ManagerDtos.GroupProgramEntry e : result) {
            boolean isPast = e.finishDate() != null && e.finishDate().isBefore(now);
            if (isPast) {
                past.add(e);
            } else {
                upcoming.add(e);
            }
        }
        upcoming.sort(Comparator.comparing(ManagerDtos.GroupProgramEntry::startDate,
                Comparator.nullsLast(Comparator.naturalOrder())));
        past.sort(Comparator.comparing(ManagerDtos.GroupProgramEntry::finishDate,
                Comparator.nullsLast(Comparator.reverseOrder())));
        List<ManagerDtos.GroupProgramEntry> ordered = new ArrayList<>(upcoming);
        ordered.addAll(past);
        return ordered;
    }

    public ManagerDtos.PageResponse<ManagerDtos.GroupProgramEntry> groupProgramJournal(
            String tourId, String groupId, Integer status, Instant dateFrom, Instant dateTo, int page, int size) {
        if (page < 0 || size < 1 || size > MAX_PAGE_SIZE) {
            throw new BadRequestException("Параметры page и size некорректны: page >= 0, 1 <= size <= 100");
        }
        if (dateFrom != null && dateTo != null && !dateFrom.isBefore(dateTo)) {
            throw new BadRequestException("Первая дата должна быть раньше второй");
        }
        List<ManagerDtos.GroupProgramEntry> ordered = buildGroupProgramEntries(tourId, groupId);
        if (status != null) {
            ordered = ordered.stream().filter(e -> status.equals(e.status())).toList();
        }
        if (dateFrom != null || dateTo != null) {
            ordered = ordered.stream().filter(e -> {
                Instant start = e.startDate();
                return (dateFrom == null || !start.isBefore(dateFrom))
                        && (dateTo == null || !start.isAfter(dateTo));
            }).toList();
        }
        int total = ordered.size();
        int from = Math.min(total, page * size);
        int to = Math.min(total, from + size);
        int totalPages = (int) Math.ceil(total / (double) size);
        return new ManagerDtos.PageResponse<>(ordered.subList(from, to), page, size, total, totalPages,
                "eventDate,custom");
    }

    public ManagerDtos.GroupProgramEntry updateGroupProgramItemAndReturn(String groupId, String itemId,
                                                                         ManagerDtos.GroupProgramUpdateRequest request) {
        ManagerDtos.GroupProgramResponse updated = updateGroupProgramItem(groupId, itemId, request);
        GroupEntity group = findGroup(groupId);
        Tour tour = group.getTourId() == null ? null : tourRepository.findById(group.getTourId()).orElse(null);
        GroupProgramItem item = groupProgramRepository.findById(updated.id())
                .orElseThrow(() -> new NotFoundException("Пункт программы группы не найден"));
        JournalStatus status = JournalStatus.resolveGroup(item, Instant.now());
        return new ManagerDtos.GroupProgramEntry(item.getId(), item.getGroupId(), group.getName(),
                group.getTourId(), tour != null ? tour.getName() : null,
                item.getEventId(), item.getEventName(), item.getEventDescription(),
                item.getStartDate(), item.getFinishDate(), item.getDuration(), item.getType(),
                JournalStatus.eventTypeLabel(item.getType() == null ? 0 : item.getType()),
                item.getDayOffset(), status.code(), status.label(), status.color(),
                Boolean.TRUE.equals(item.getManualStatus()), item.getReminderSent());
    }

    public ManagerDtos.GroupProgramResponse updateGroupProgramItem(String groupId, String itemId,
                                                                    ManagerDtos.GroupProgramUpdateRequest request) {
        GroupEntity group = findGroup(groupId);
        if (group.getTourId() == null) {
            throw new BadRequestException("К группе не привязан тур");
        }
        Tour tour = findTour(group.getTourId());
        ZoneId zone = TourTimezones.zone(tour);
        GroupProgramItem item = groupProgramRepository.findById(itemId)
                .orElseThrow(() -> new NotFoundException("Пункт программы группы не найден"));
        if (!groupId.equals(item.getGroupId())) {
            throw new BadRequestException("Пункт программы не относится к указанной группе");
        }
        List<GroupProgramItem> items = new ArrayList<>(
                groupProgramRepository.findByGroupIdOrderByStartDateAsc(groupId));
        int index = -1;
        for (int i = 0; i < items.size(); i++) {
            if (itemId.equals(items.get(i).getId())) {
                index = i;
                break;
            }
        }
        if (index < 0) {
            throw new NotFoundException("Пункт программы группы не найден");
        }
        Instant oldStart = item.getStartDate();
        Instant oldFinish = item.getFinishDate();
        Instant newStart = request.startDate();
        Instant newFinish;
        if (request.finishDate() != null) {
            newFinish = request.finishDate();
        } else if (request.duration() != null) {
            newFinish = newStart.plus(Duration.ofMinutes(request.duration()));
        } else {
            int oldDuration = item.getDuration() == null ? 60 : item.getDuration();
            newFinish = newStart.plus(Duration.ofMinutes(oldDuration));
        }
        if (newFinish.isBefore(newStart)) {
            throw new BadRequestException("Дата окончания не может быть раньше даты начала");
        }
        LocalDate oldDate = oldStart.atZone(zone).toLocalDate();
        if (!newStart.atZone(zone).toLocalDate().equals(oldDate)) {
            throw new BadRequestException("День мероприятия в группе менять нельзя — измените только время");
        }
        if (!newFinish.atZone(zone).toLocalDate().equals(oldDate)) {
            throw new BadRequestException("Мероприятие не должно выходить за пределы дня (до 23:59)");
        }
        LocalTime newFinishLocal = newFinish.atZone(zone).toLocalTime();
        if (newFinishLocal.getHour() == 0 && newFinishLocal.getMinute() == 0) {
            throw new BadRequestException("Мероприятие не должно выходить за пределы дня (до 23:59)");
        }
        if (index == 0) {
            if (newStart.isBefore(oldStart)) {
                throw new BadRequestException("Первое мероприятие программы группы нельзя начинать раньше");
            }
            if (group.getStartDate() != null && newStart.isBefore(group.getStartDate())) {
                throw new BadRequestException("Первое мероприятие не может начинаться раньше старта группы");
            }
        } else {
            GroupProgramItem prev = items.get(index - 1);
            if (prev.getFinishDate() != null && newStart.isBefore(prev.getFinishDate())) {
                throw new BadRequestException("Мероприятие не может начинаться, пока предыдущее не завершено");
            }
        }

        Duration shiftBy = Duration.ZERO;
        if (newStart.isAfter(oldStart)) {
            shiftBy = Duration.between(oldStart, newStart);
        }
        if (newFinish.isAfter(oldFinish)) {
            Duration d = Duration.between(oldFinish, newFinish);
            if (d.compareTo(shiftBy) > 0) {
                shiftBy = d;
            }
        }
        List<GroupProgramItem> shifted = new ArrayList<>();
        for (int i = index + 1; i < items.size(); i++) {
            GroupProgramItem next = items.get(i);
            if (shiftBy.isZero()) {
                continue;
            }
            Instant shiftedStart = next.getStartDate().plus(shiftBy);
            Instant shiftedFinish = next.getFinishDate().plus(shiftBy);
            LocalDate nextDate = next.getStartDate().atZone(zone).toLocalDate();
            if (!shiftedStart.atZone(zone).toLocalDate().equals(nextDate)
                    || !shiftedFinish.atZone(zone).toLocalDate().equals(nextDate)) {
                throw new BadRequestException("Сдвиг последующих мероприятий выходит за пределы дня — измените время вручную");
            }
            next.setStartDate(shiftedStart);
            next.setFinishDate(shiftedFinish);
            shifted.add(next);
        }
        // Проверка наложений по всей программе после сдвига.
        Map<String, Instant[]> intervals = new LinkedHashMap<>();
        for (GroupProgramItem it : items) {
            if (itemId.equals(it.getId())) {
                intervals.put(it.getId(), new Instant[]{newStart, newFinish});
            } else {
                intervals.put(it.getId(), new Instant[]{it.getStartDate(), it.getFinishDate()});
            }
        }
        List<Map.Entry<String, Instant[]>> sorted = new ArrayList<>(intervals.entrySet());
        sorted.sort(Comparator.comparing(e -> e.getValue()[0]));
        for (int i = 1; i < sorted.size(); i++) {
            Instant prevEnd = sorted.get(i - 1).getValue()[1];
            Instant curStart = sorted.get(i).getValue()[0];
            if (curStart.isBefore(prevEnd)) {
                throw new BadRequestException("Изменение приводит к наложению мероприятий программы");
            }
        }
        if (group.getStartDate() != null && newStart.isBefore(group.getStartDate()) && index == 0) {
            throw new BadRequestException("Первое мероприятие не может начинаться раньше старта группы");
        }

        item.setStartDate(newStart);
        item.setFinishDate(newFinish);
        item.setDuration((int) Math.max(1, Duration.between(newStart, newFinish).toMinutes()));
        if (request.eventName() != null && !request.eventName().isBlank()
                && !request.eventName().equals(item.getEventName())) {
            throw new BadRequestException("Название мероприятия меняется в шаблоне тура и справочнике");
        }
        if (request.autoStatus() != null && request.autoStatus()) {
            item.setManualStatus(false);
            item.setStatus(JournalStatus.resolveGroup(item, Instant.now()).code());
        } else if (request.status() != null) {
            item.setStatus(request.status());
            item.setManualStatus(true);
        } else if (item.getManualStatus() == null) {
            item.setManualStatus(false);
        }
        item.setReminderSent(false);
        groupProgramRepository.saveAll(shifted);
        GroupProgramItem saved = groupProgramRepository.save(item);
        // Окончание программы группы = окончание последнего мероприятия.
        List<GroupProgramItem> after = groupProgramRepository.findByGroupIdOrderByStartDateAsc(groupId);
        if (!after.isEmpty() && group.getStartDate() != null) {
            Instant programEnd = after.get(after.size() - 1).getFinishDate();
            if (programEnd != null && !programEnd.equals(group.getFinishDate())) {
                group.setFinishDate(programEnd);
                groupRepository.save(group);
            }
        }
        notifyGroupProgramChange(group, "Изменено мероприятие программы: «" + saved.getEventName() + "»");
        return toGroupProgram(saved);
    }

    private ManagerDtos.GroupProgramResponse toGroupProgram(GroupProgramItem item) {
        JournalStatus status = JournalStatus.resolveGroup(item, Instant.now());
        return new ManagerDtos.GroupProgramResponse(
                item.getId(), item.getGroupId(), item.getEventName(),
                item.getStartDate(), item.getFinishDate(), item.getDuration(), item.getType(),
                JournalStatus.eventTypeLabel(item.getType() == null ? 0 : item.getType()),
                status.code(), status.label(), item.getReminderSent(),
                item.getEventId(), item.getEventDescription(), item.getDayOffset(),
                Boolean.TRUE.equals(item.getManualStatus()));
    }

    private void notifyGroupProgramChange(GroupEntity group, String message) {
        try {
            java.util.LinkedHashSet<String> chats = new java.util.LinkedHashSet<>(groupSupport.chatIdsOf(group));
            if (group.getGuideId() != null) {
                guideRepository.findById(group.getGuideId())
                        .map(Guide::getSocialId)
                        .filter(social -> social != null && !social.isBlank())
                        .ifPresent(chats::add);
            }
            List<String> emails = groupSupport.emailsOf(group);
            if (chats.isEmpty() && emails.isEmpty()) {
                return;
            }
            String text = message + ". Группа: " + group.getName();
            notificationGateway.send(new NotificationGateway.Notification(
                    "GROUP_PROGRAM_CHANGED", text, List.copyOf(chats), emails,
                    "Изменение программы группы «" + group.getName() + "»"));
        } catch (Exception ex) {
            org.slf4j.LoggerFactory.getLogger(ManagerCrudService.class)
                    .warn("Group program notification failed: {}", ex.getClass().getSimpleName());
        }
    }

    // ---------------- Мероприятия ----------------

    public ManagerDtos.PageResponse<ManagerDtos.EventResponse> events(String q, Instant from, Instant to,
                                                                      Integer type, Integer durationFrom, Integer durationTo,
                                                                      int page, int size, String sort) {
        // PostgreSQL не умеет сравнивать нетипизированный NULL с timestamp, поэтому границы всегда заданы
        Instant lowerBound = from != null ? from : Instant.EPOCH;
        Instant upperBound = to != null ? to : Instant.parse("9999-12-31T23:59:59Z");
        if (type != null && (type < 0 || type > 4)) {
            throw new BadRequestException("Некорректный тип мероприятия: допустимо от 0 до 4");
        }
        if (durationFrom != null && (durationFrom < 1 || durationFrom > 1440)) {
            throw new BadRequestException("Длительность «от» должна быть от 1 до 1440 минут");
        }
        if (durationTo != null && (durationTo < 1 || durationTo > 1440)) {
            throw new BadRequestException("Длительность «до» должна быть от 1 до 1440 минут");
        }
        if (durationFrom != null && durationTo != null && durationFrom > durationTo) {
            throw new BadRequestException("Длительность «от» не может быть больше длительности «до»");
        }
        int typeFilter = type == null ? -1 : type;
        int durationMin = durationFrom == null ? 0 : durationFrom;
        int durationMax = durationTo == null ? 1440 : durationTo;
        return page(eventRepository.search(safe(q), lowerBound, upperBound, typeFilter, durationMin, durationMax,
                        pageRequest(page, size, sort, EVENT_SORT)),
                this::toEvent, sort);
    }

    public ManagerDtos.EventResponse event(String id) {
        return toEvent(findEvent(id));
    }

    public ManagerDtos.EventResponse createEvent(ManagerDtos.EventRequest request) {
        EventEntity event = new EventEntity();
        event.setId(UUID.randomUUID().toString());
        apply(request, event);
        return toEvent(eventRepository.save(event));
    }

    public ManagerDtos.EventResponse updateEvent(String id, ManagerDtos.EventRequest request) {
        EventEntity event = findEvent(id);
        String oldName = event.getName();
        Integer oldDuration = event.getDuration();
        Integer oldType = event.getType();
        apply(request, event);
        EventEntity saved = eventRepository.save(event);

        if (!Objects.equals(oldName, saved.getName()) || !Objects.equals(oldDuration, saved.getDuration())
                || !Objects.equals(oldType, saved.getType())) {
            List<ProgramChange> changes = new ArrayList<>();
            if (!Objects.equals(oldName, saved.getName())) {
                changes.add(ProgramChange.changed("Название мероприятия", oldName, saved.getName()));
            }
            if (!Objects.equals(oldDuration, saved.getDuration())) {
                changes.add(ProgramChange.changed("Длительность мероприятия",
                        formatDuration(oldDuration), formatDuration(saved.getDuration())));
            }
            if (!Objects.equals(oldType, saved.getType())) {
                changes.add(ProgramChange.changed("Тип мероприятия",
                        JournalStatus.eventTypeLabel(oldType), JournalStatus.eventTypeLabel(saved.getType())));
            }
            Map<String, List<ProgramChange>> byTour = new LinkedHashMap<>();
            for (TourJournal journal : journalRepository.findByEventId(saved.getId())) {
                byTour.putIfAbsent(journal.getTourId(), changes);
            }
            byTour.forEach(this::publishProgramChange);
        }
        return toEvent(saved);
    }

    public void deleteEvent(String id) {
        EventEntity event = findEvent(id);
        if (journalRepository.existsByEventId(id) || templateProgramRepository.existsByEventId(id)) {
            throw new ConflictException("Нельзя удалить мероприятие, пока оно используется в программе тура");
        }
        eventRepository.delete(event);
    }

    // ---------------- Журнал ----------------

    public ManagerDtos.PageResponse<ManagerDtos.JournalResponse> journals(String tourId, Integer status, int page,
                                                                          int size, String sort) {
        return page(journalRepository.search(safe(tourId), status, pageRequest(page, size, sort, JOURNAL_SORT)),
                this::toJournal, sort);
    }

    public ManagerDtos.JournalResponse createJournal(ManagerDtos.JournalRequest request) {
        validateJournal(request, null);
        TourJournal journal = new TourJournal();
        journal.setId(UUID.randomUUID().toString());
        apply(request, journal);
        TourJournal saved = journalRepository.save(journal);
        EventEntity event = eventRepository.findById(saved.getEventId()).orElse(null);
        publishProgramChange(saved.getTourId(), List.of(ProgramChange.added(
                "Добавлено мероприятие" + eventSuffix(event),
                formatDateTime(saved.getStartDate()))));
        return toJournal(saved);
    }

    public ManagerDtos.JournalResponse updateJournal(String id, ManagerDtos.JournalRequest request) {
        TourJournal journal = journalRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Запись журнала не найдена"));
        validateJournal(request, id);
        Instant oldStart = journal.getStartDate();
        Instant oldFinish = journal.getFinishDate();
        Integer oldStatus = journal.getStatus();
        String oldEventId = journal.getEventId();
        apply(request, journal);
        journal.setReminderSent(false);
        TourJournal saved = journalRepository.save(journal);

        List<ProgramChange> changes = new ArrayList<>();
        EventEntity oldEvent = eventRepository.findById(oldEventId).orElse(null);
        EventEntity newEvent = eventRepository.findById(saved.getEventId()).orElse(null);
        if (!Objects.equals(oldEventId, saved.getEventId())) {
            changes.add(ProgramChange.changed("Мероприятие",
                    oldEvent != null ? oldEvent.getName() : oldEventId,
                    newEvent != null ? newEvent.getName() : saved.getEventId()));
        }
        if (!Objects.equals(oldStart, saved.getStartDate())) {
            changes.add(ProgramChange.changed("Время начала" + eventSuffix(newEvent),
                    formatDateTime(oldStart), formatDateTime(saved.getStartDate())));
        }
        if (!Objects.equals(oldFinish, saved.getFinishDate())) {
            changes.add(ProgramChange.changed("Время окончания" + eventSuffix(newEvent),
                    formatDateTime(oldFinish), formatDateTime(saved.getFinishDate())));
        }
        if (!Objects.equals(oldStatus, saved.getStatus())) {
            changes.add(ProgramChange.changed("Статус" + eventSuffix(newEvent),
                    JournalStatus.fromCode(oldStatus).label(), JournalStatus.fromCode(saved.getStatus()).label()));
        }
        publishProgramChange(saved.getTourId(), changes);
        return toJournal(saved);
    }

    public void deleteJournal(String id) {
        TourJournal journal = journalRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Запись журнала не найдена"));
        EventEntity event = eventRepository.findById(journal.getEventId()).orElse(null);
        String tourId = journal.getTourId();
        String when = formatDateTime(journal.getStartDate());
        journalRepository.delete(journal);
        publishProgramChange(tourId, List.of(ProgramChange.removed(
                "Удалено мероприятие" + eventSuffix(event) + ", начало", when)));
    }

    // ---------------- Участники группы ----------------

    public ManagerDtos.GroupMemberResponse addMember(String groupId, ManagerDtos.GroupMemberRequest request) {
        findGroup(groupId);
        findTourist(request.touristId());
        if (memberRepository.existsByGroupIdAndTouristId(groupId, request.touristId())) {
            throw new ConflictException("Турист уже состоит в этой группе");
        }
        TouristsGroup member = new TouristsGroup();
        member.setId(UUID.randomUUID().toString());
        member.setGroupId(groupId);
        member.setTouristId(request.touristId());
        member.setNumberOfParticipants(FieldRules.boundedInt(request.numberOfParticipants(),
                FieldRules.CAPACITY_MIN, FieldRules.CAPACITY_MAX, "Количество туристов"));
        return toMember(memberRepository.save(member));
    }

    public ManagerDtos.PageResponse<ManagerDtos.GroupMemberResponse> members(String groupId, int page, int size) {
        findGroup(groupId);
        Page<TouristsGroup> result = memberRepository.findByGroupId(groupId,
                PageRequest.of(page, size, Sort.by("id").ascending()));
        return page(result, this::toMember, "id,asc");
    }

    public ManagerDtos.GroupMemberResponse updateMember(String groupId, String memberId,
                                                         ManagerDtos.GroupMemberRequest request) {
        findGroup(groupId);
        findTourist(request.touristId());
        TouristsGroup member = memberRepository.findById(memberId)
                .orElseThrow(() -> new NotFoundException("Участник группы не найден"));
        if (!groupId.equals(member.getGroupId())) {
            throw new BadRequestException("Участник не относится к указанной группе");
        }
        member.setTouristId(request.touristId());
        member.setNumberOfParticipants(FieldRules.boundedInt(request.numberOfParticipants(),
                FieldRules.CAPACITY_MIN, FieldRules.CAPACITY_MAX, "Количество туристов"));
        return toMember(memberRepository.save(member));
    }

    public void deleteMember(String groupId, String memberId) {
        TouristsGroup member = memberRepository.findById(memberId)
                .orElseThrow(() -> new NotFoundException("Участник группы не найден"));
        if (!groupId.equals(member.getGroupId())) {
            throw new BadRequestException("Участник не относится к указанной группе");
        }
        memberRepository.delete(member);
    }

    // ---------------- Внутреннее ----------------

    private void validateGroupLinks(ManagerDtos.GroupRequest request) {
        if (request.tourId() != null) {
            findTour(request.tourId());
        }
        if (request.managerId() != null) {
            managerRepository.findById(request.managerId())
                    .orElseThrow(() -> new NotFoundException("Менеджер не найден"));
        }
        if (request.guideId() != null) {
            guideRepository.findById(request.guideId())
                    .orElseThrow(() -> new NotFoundException("Гид не найден"));
        }
    }

    private void validateJournal(ManagerDtos.JournalRequest request, String journalId) {
        findTour(request.tourId());
        findEvent(request.eventId());
        if (request.finishDate() != null && request.finishDate().isBefore(request.startDate())) {
            throw new BadRequestException("Дата окончания не может быть раньше даты начала");
        }
        // Одно и то же мероприятие можно использовать много раз, но не дважды в одно время.
        if (journalRepository.existsByTourIdAndEventIdAndStartDate(
                request.tourId(), request.eventId(), request.startDate())) {
            boolean own = journalId != null && journalRepository.findById(journalId)
                    .map(item -> request.eventId().equals(item.getEventId())
                            && request.tourId().equals(item.getTourId())
                            && Objects.equals(request.startDate(), item.getStartDate()))
                    .orElse(false);
            if (!own) {
                throw new ConflictException("Это мероприятие уже добавлено в тур на это время");
            }
        }
    }

    private void publishProgramChange(String tourId, List<ProgramChange> changes) {
        if (changes != null && !changes.isEmpty()) {
            eventPublisher.publishEvent(new ProgramChangeEvent(tourId, List.copyOf(changes)));
        }
    }

    private String eventSuffix(EventEntity event) {
        return event == null ? "" : " «" + event.getName() + "»";
    }

    private String formatDateTime(Instant value) {
        return value == null ? "—" : value.atZone(ZoneId.systemDefault()).format(PROGRAM_TIME);
    }

    private String formatPeriod(Instant start, Instant finish) {
        return formatDateTime(start) + " — " + formatDateTime(finish);
    }

    private String formatDuration(Integer minutes) {
        if (minutes == null) {
            return "—";
        }
        return minutes >= 60 ? minutes / 60 + " ч " + minutes % 60 + " мин" : minutes + " мин";
    }

    private String shortText(String value) {
        if (value == null || value.isBlank()) {
            return "—";
        }
        String trimmed = value.trim();
        return trimmed.length() <= 80 ? trimmed : trimmed.substring(0, 77) + "…";
    }

    private String tourSignature(Tour tour) {
        return Objects.toString(tour.getName(), "") + "|" + Objects.toString(tour.getDescription(), "") + "|"
                + Objects.toString(tour.getStartDate(), "") + "|" + Objects.toString(tour.getFinishDate(), "")
                + "|" + Objects.toString(tour.getDirection(), "") + "|" + Objects.toString(tour.getPrice(), "")
                + "|" + Objects.toString(tour.getActive(), "");
    }

    private Tourist findTourist(String id) {
        return touristRepository.findById(id).orElseThrow(() -> new NotFoundException("Турист не найден"));
    }

    private Tour findTour(String id) {
        return tourRepository.findById(id).orElseThrow(() -> new NotFoundException("Тур не найден"));
    }

    private GroupEntity findGroup(String id) {
        return groupRepository.findById(id).orElseThrow(() -> new NotFoundException("Группа не найдена"));
    }

    private EventEntity findEvent(String id) {
        return eventRepository.findById(id).orElseThrow(() -> new NotFoundException("Мероприятие не найдено"));
    }

    private String safe(String value) {
        return value == null ? "" : value.trim();
    }

    private <E, D> ManagerDtos.PageResponse<D> page(Page<E> result, Function<E, D> mapper, String sort) {
        return new ManagerDtos.PageResponse<>(result.getContent().stream().map(mapper).toList(),
                result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages(),
                sort == null || sort.isBlank() ? "id,asc" : sort);
    }

    private PageRequest pageRequest(int page, int size, String sort, Map<String, String> allowed) {
        if (page < 0 || size < 1 || size > MAX_PAGE_SIZE) {
            throw new BadRequestException("Параметры page и size некорректны: page >= 0, 1 <= size <= 100");
        }
        String[] parts = (sort == null || sort.isBlank() ? "id,asc" : sort).split(",");
        String field = allowed.getOrDefault(parts[0].trim(), "id");
        Sort.Direction direction = parts.length > 1 && "desc".equalsIgnoreCase(parts[1].trim())
                ? Sort.Direction.DESC : Sort.Direction.ASC;
        return PageRequest.of(page, size, Sort.by(direction, field));
    }

    private void apply(ManagerDtos.TouristRequest request, Tourist value) {
        value.setFio(FieldRules.personName(request.fio(), "ФИО"));
        value.setBirthdate(FieldRules.optionalPastDate(request.birthdate(), "Дата рождения"));
        value.setPhoneNumber(FieldRules.optionalPhone(request.phoneNumber()));
        value.setEmail(FieldRules.optionalEmail(request.email()));
        value.setCreatedAt(request.createdAt());
        value.setTgUsername(TelegramUsernames.optional(request.tgUsername()));
        if (request.medicalType() != null && !MedicalType.isValid(request.medicalType())) {
            throw new BadRequestException("Уровень здоровья: от 0 до 3");
        }
        value.setMedicalType(request.medicalType());
    }

    private void apply(ManagerDtos.TourRequest request, Tour value) {
        value.setName(FieldRules.title(request.name(), "Название тура"));
        value.setDescription(request.description() == null ? null : request.description().trim());
        value.setActive(request.active());
        value.setDirection(request.direction() == null || request.direction().isBlank() ? null
                : FieldRules.title(request.direction(), "Направление"));
        if (request.country() != null) {
            String country = request.country().trim();
            value.setCountry(country.isEmpty() ? null : FieldRules.title(country, "Страна"));
        } else if (value.getCountry() == null || value.getCountry().isBlank()) {
            value.setCountry("Россия");
        }
        if (request.timezone() != null) {
            if (!TourTimezones.isValid(request.timezone())) {
                throw new BadRequestException("Часовой пояс: укажите IANA-зону, например Europe/Samara");
            }
            value.setTimezone(TourTimezones.normalize(request.timezone()));
        } else if (value.getTimezone() == null || value.getTimezone().isBlank()) {
            value.setTimezone(TourTimezones.DEFAULT);
        }
        if (request.imageUrl() != null) {
            String image = request.imageUrl().trim();
            if (image.isEmpty()) {
                value.setImageUrl(null);
            } else if (image.length() > 500 || !(image.startsWith("http://") || image.startsWith("https://"))) {
                throw new BadRequestException("Ссылка на фото должна начинаться с http:// или https://");
            } else {
                value.setImageUrl(image);
            }
        }
        value.setPrice(FieldRules.price(request.price()));
        if (request.durationDays() != null) {
            value.setDurationDays(FieldRules.boundedInt(request.durationDays(), 1, 60, "Длительность тура"));
        } else if (request.startDate() != null && request.finishDate() != null) {
            long days = java.time.temporal.ChronoUnit.DAYS.between(
                    request.startDate().atZone(TourTimezones.zone(value.getTimezone())).toLocalDate(),
                    request.finishDate().atZone(TourTimezones.zone(value.getTimezone())).toLocalDate()) + 1;
            value.setDurationDays((int) Math.max(1, days));
        } else if (value.getDurationDays() == null) {
            value.setDurationDays(7);
        }
        if (request.startDate() != null || request.finishDate() != null) {
            FieldRules.tripPeriod(request.startDate(), request.finishDate(), true,
                    TourTimezones.zone(value.getTimezone()));
            value.setStartDate(request.startDate());
            value.setFinishDate(request.finishDate());
        }
        if (request.capacity() != null) {
            value.setCapacity(FieldRules.boundedInt(request.capacity(), FieldRules.CAPACITY_MIN,
                    FieldRules.CAPACITY_MAX, "Количество туристов"));
        } else if (value.getCapacity() == null) {
            value.setCapacity(10);
        }
    }

    private void apply(ManagerDtos.GroupRequest request, GroupEntity value) {
        value.setName(FieldRules.title(request.name(), "Название группы"));
        value.setCreationDatetime(request.creationDatetime());
        value.setManagerId(request.managerId());
        value.setGuideId(request.guideId());
        value.setTourId(request.tourId());
        value.setStartDate(request.startDate());
        value.setFinishDate(request.finishDate());
        if (request.capacity() != null) {
            value.setCapacity(request.capacity());
        } else if (value.getCapacity() == null) {
            value.setCapacity(TourProgramService.DEFAULT_CAPACITY);
        }
        value.setStatus(request.status() == null || request.status().isBlank()
                ? (value.getStatus() == null ? TourProgramService.GROUP_OPEN : value.getStatus())
                : request.status().trim().toUpperCase(Locale.ROOT));
        if (value.getStatus() == null) {
            value.setStatus(TourProgramService.GROUP_OPEN);
        }
    }

    private void apply(ManagerDtos.EventRequest request, EventEntity value) {
        value.setName(FieldRules.title(request.name(), "Название мероприятия"));
        value.setDatetime(request.datetime());
        String description = request.description() == null ? null : request.description().trim();
        if (description != null && description.length() > 500) {
            throw new BadRequestException("Описание мероприятия: не более 500 символов");
        }
        value.setDescription(description == null || description.isEmpty() ? null : description);
        value.setDuration(FieldRules.boundedInt(request.duration(), 1, FieldRules.EVENT_DURATION_MAX,
                "Длительность"));
        if (request.type() < 0 || request.type() > 4) {
            throw new BadRequestException("Тип мероприятия: от 0 до 4");
        }
        value.setType(request.type());
    }

    private void apply(ManagerDtos.JournalRequest request, TourJournal value) {
        value.setTourId(request.tourId());
        value.setEventId(request.eventId());
        value.setStatus(request.status());
        FieldRules.journalPeriod(request.startDate(), request.finishDate());
        value.setStartDate(request.startDate());
        value.setFinishDate(request.finishDate());
        if (value.getReminderSent() == null) {
            value.setReminderSent(false);
        }
    }

    private ManagerDtos.TouristResponse toTourist(Tourist value) {
        return new ManagerDtos.TouristResponse(value.getId(), value.getFio(), value.getBirthdate(),
                value.getPhoneNumber(), value.getEmail(), value.getCreatedAt(), value.getTgUsername(),
                value.getMedicalType());
    }

    private ManagerDtos.TourResponse toTour(Tour value) {
        long groups = groupRepository.findByTourId(value.getId()).size();
        long events = programService.templateItems(value).size();
        return new ManagerDtos.TourResponse(value.getId(), value.getName(), value.getDescription(),
                value.getActive(), value.getDirection(), value.getCountry(),
                TourTimezones.zone(value).getId(), value.getImageUrl(),
                value.getPrice(), value.getStartDate(),
                value.getFinishDate(), value.getCapacity(), programService.durationDays(value), groups, events,
                value.getCreatedAt());
    }

    private ManagerDtos.GroupResponse toGroup(GroupEntity value) {
        Tour tour = value.getTourId() == null ? null : tourRepository.findById(value.getTourId()).orElse(null);
        Guide guide = value.getGuideId() == null ? null : guideRepository.findById(value.getGuideId()).orElse(null);
        int participants = programService.participants(value);
        return new ManagerDtos.GroupResponse(value.getId(), value.getName(), value.getCreationDatetime(),
                value.getManagerId(), value.getGuideId(), guide != null ? guide.getFio() : null,
                value.getTourId(), tour != null ? tour.getName() : null, participants,
                value.getStartDate(), value.getFinishDate(),
                value.getCapacity() == null ? TourProgramService.DEFAULT_CAPACITY : value.getCapacity(),
                value.getStatus() == null ? TourProgramService.GROUP_OPEN : value.getStatus(),
                programService.freeSeats(value));
    }

    private ManagerDtos.EventResponse toEvent(EventEntity value) {
        return new ManagerDtos.EventResponse(value.getId(), value.getName(), value.getDatetime(),
                value.getDuration(), value.getType(), JournalStatus.eventTypeLabel(value.getType()),
                value.getDescription());
    }

    private ManagerDtos.JournalResponse toJournal(TourJournal value) {
        Tour tour = tourRepository.findById(value.getTourId()).orElse(null);
        EventEntity event = eventRepository.findById(value.getEventId()).orElse(null);
        JournalStatus status = JournalStatus.resolve(value, Instant.now());
        return new ManagerDtos.JournalResponse(value.getId(), value.getTourId(),
                tour != null ? tour.getName() : null, value.getEventId(),
                event != null ? event.getName() : null, value.getStartDate(),
                status.code(), status.label(), status.color(), value.getStartDate(), value.getFinishDate(),
                value.getReminderSent());
    }

    private ManagerDtos.GroupMemberResponse toMember(TouristsGroup value) {
        Tourist tourist = touristRepository.findById(value.getTouristId()).orElse(null);
        return new ManagerDtos.GroupMemberResponse(value.getId(), value.getTouristId(),
                tourist != null ? tourist.getFio() : null, value.getGroupId(), value.getNumberOfParticipants());
    }
}
