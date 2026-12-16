package com.whosbigboy.tutandtam.service;

import com.whosbigboy.tutandtam.dto.ContractDtos;
import com.whosbigboy.tutandtam.dto.ManagerDtos;
import com.whosbigboy.tutandtam.entity.Contract;
import com.whosbigboy.tutandtam.entity.ContractTourist;
import com.whosbigboy.tutandtam.entity.GroupEntity;
import com.whosbigboy.tutandtam.entity.Guide;
import com.whosbigboy.tutandtam.entity.MemberList;
import com.whosbigboy.tutandtam.entity.PendingContractNotification;
import com.whosbigboy.tutandtam.entity.Tour;
import com.whosbigboy.tutandtam.entity.TourProgramItem;
import com.whosbigboy.tutandtam.entity.Tourist;
import com.whosbigboy.tutandtam.entity.TouristsGroup;
import com.whosbigboy.tutandtam.exception.BadRequestException;
import com.whosbigboy.tutandtam.exception.NotFoundException;
import com.whosbigboy.tutandtam.repository.ContractRepository;
import com.whosbigboy.tutandtam.repository.ContractTouristRepository;
import com.whosbigboy.tutandtam.repository.GroupRepository;
import com.whosbigboy.tutandtam.repository.GuideRepository;
import com.whosbigboy.tutandtam.repository.MemberListRepository;
import com.whosbigboy.tutandtam.repository.PendingContractNotificationRepository;
import com.whosbigboy.tutandtam.repository.TouristsGroupRepository;
import com.whosbigboy.tutandtam.repository.TouristRepository;
import com.whosbigboy.tutandtam.repository.TourRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.Period;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Договоры-заявки, выбор группы/своих дат, оплата-заглушка и управление со стороны менеджера.
 * Тур — шаблон (длительность, программа, цена), конкретные даты и вместимость — у группы.
 */
@Service
@Transactional
public class ContractService {

    private static final int MAX_TOURISTS = 8;
    private static final DateTimeFormatter GROUP_DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private final ContractRepository contractRepository;
    private final ContractTouristRepository contractTouristRepository;
    private final TourRepository tourRepository;
    private final GroupRepository groupRepository;
    private final GuideRepository guideRepository;
    private final TouristsGroupRepository touristsGroupRepository;
    private final TouristRepository touristRepository;
    private final MemberListRepository memberListRepository;
    private final PendingContractNotificationRepository pendingNotificationRepository;
    private final PaymentService paymentService;
    private final ApplicationEventPublisher eventPublisher;
    private final TourProgramService programService;

    public ContractService(ContractRepository contractRepository,
                           ContractTouristRepository contractTouristRepository,
                           TourRepository tourRepository,
                           GroupRepository groupRepository,
                           GuideRepository guideRepository,
                           TouristsGroupRepository touristsGroupRepository,
                           TouristRepository touristRepository,
                           MemberListRepository memberListRepository,
                           PendingContractNotificationRepository pendingNotificationRepository,
                           PaymentService paymentService,
                           ApplicationEventPublisher eventPublisher,
                           TourProgramService programService) {
        this.contractRepository = contractRepository;
        this.contractTouristRepository = contractTouristRepository;
        this.tourRepository = tourRepository;
        this.groupRepository = groupRepository;
        this.guideRepository = guideRepository;
        this.touristsGroupRepository = touristsGroupRepository;
        this.touristRepository = touristRepository;
        this.memberListRepository = memberListRepository;
        this.pendingNotificationRepository = pendingNotificationRepository;
        this.paymentService = paymentService;
        this.eventPublisher = eventPublisher;
        this.programService = programService;
    }

    // ---------------- публичный каталог ----------------

    @Transactional(readOnly = true)
    public List<ContractDtos.PublicTourResponse> publicTours() {
        return tourRepository.findByActiveTrue().stream()
                .sorted(Comparator.comparing(Tour::getStartDate, Comparator.nullsLast(Comparator.naturalOrder())))
                .map(this::toPublicTour)
                .toList();
    }

    @Transactional(readOnly = true)
    public ContractDtos.PublicTourResponse publicTour(String id) {
        Tour tour = findActiveTour(id);
        return toPublicTour(tour);
    }

    @Transactional(readOnly = true)
    public List<ContractDtos.PublicGroupResponse> nearestGroups(String tourId, int limit) {
        Tour tour = findTour(tourId);
        return programService.nearestGroups(tour, limit <= 0 ? 3 : Math.min(limit, 10), Instant.now());
    }

    @Transactional(readOnly = true)
    public List<ContractDtos.PublicGuideResponse> publicGuides(String tourId, LocalDate startDate) {
        Tour tour = findTour(tourId);
        Instant start = programService.startInstant(tour, startDate);
        Instant finish = programService.finishInstant(tour, start);
        return guideRepository.findAll().stream()
                .sorted(Comparator.comparing(Guide::getFio, Comparator.nullsLast(String::compareToIgnoreCase)))
                .map(guide -> new ContractDtos.PublicGuideResponse(
                        guide.getId(), guide.getFio(),
                        !programService.guideAvailable(guide.getId(), tour, start, finish, null)))
                .toList();
    }

    @Transactional(readOnly = true)
    public int freeSeats(String tourId) {
        Tour tour = findTour(tourId);
        return legacyFreeSeats(tour);
    }

    // ---------------- создание и оплата ----------------

    /** Создание договора менеджером для существующего туриста и тура. */
    public ContractDtos.ContractResponse createByManager(ContractDtos.CreateManagerContractRequest request) {
        Tour tour = findActiveTour(request.tourId());
        if (tour.getPrice() == null) {
            throw new BadRequestException("У тура не указана цена");
        }
        Tourist tourist = touristRepository.findById(request.touristId())
                .orElseThrow(() -> new NotFoundException("Турист не найден"));
        String username = TelegramUsernames.normalize(tourist.getTgUsername());

        Contract contract = new Contract();
        contract.setId(UUID.randomUUID().toString());
        contract.setNumber(nextContractNumber());
        contract.setTourId(tour.getId());
        contract.setTouristsCount(1);
        contract.setCustomerTgUsername(username.isEmpty() ? null : username);
        contract.setCustomerEmail(tourist.getEmail() == null || tourist.getEmail().isBlank()
                ? null : tourist.getEmail().trim());
        contract.setBuyerTouristId(tourist.getId());
        contract.setTotalPrice(tour.getPrice().setScale(2, RoundingMode.HALF_UP));
        contract.setStatus(ContractStatus.CREATED.name());
        contract.setCreatedAt(Instant.now());
        contractRepository.save(contract);

        ContractTourist contractTourist = new ContractTourist();
        contractTourist.setId(UUID.randomUUID().toString());
        contractTourist.setContractId(contract.getId());
        contractTourist.setFullName(tourist.getFio());
        contractTourist.setPosition(1);
        contractTouristRepository.save(contractTourist);

        MemberList member = new MemberList();
        member.setId(UUID.randomUUID().toString());
        member.setContractId(contract.getId());
        member.setTouristId(tourist.getId());
        memberListRepository.save(member);

        return toResponse(contract, tour);
    }

    public ContractDtos.ContractResponse create(ContractDtos.CreateContractRequest request) {
        Tour tour = findActiveTour(request.tourId());
        int count = request.touristsCount() == null ? 0 : request.touristsCount();
        if (count < 1 || count > MAX_TOURISTS) {
            throw new BadRequestException("Количество туристов должно быть от 1 до " + MAX_TOURISTS);
        }
        if (tour.getPrice() == null) {
            throw new BadRequestException("У тура не указана цена");
        }

        GroupEntity selectedGroup = null;
        Instant requestedStart = null;
        String requestedGuideId = null;
        Instant ageDate = tour.getStartDate();

        if (request.groupId() != null && !request.groupId().isBlank()) {
            selectedGroup = groupRepository.findById(request.groupId())
                    .orElseThrow(() -> new NotFoundException("Группа не найдена"));
            if (!tour.getId().equals(selectedGroup.getTourId())) {
                throw new BadRequestException("Группа относится к другому туру");
            }
            if (!TourProgramService.GROUP_OPEN.equals(selectedGroup.getStatus())) {
                throw new BadRequestException("Эта группа больше не набирается");
            }
            if (selectedGroup.getStartDate() == null || !selectedGroup.getStartDate().isAfter(Instant.now())) {
                throw new BadRequestException("Группа уже стартовала");
            }
            int free = programService.freeSeats(selectedGroup);
            if (count > free) {
                throw new BadRequestException("В выбранной группе свободных мест осталось: " + free);
            }
            ageDate = selectedGroup.getStartDate();
        } else if (request.groupStartDate() != null) {
            requestedStart = programService.startInstant(tour, request.groupStartDate());
            Instant finish = programService.finishInstant(tour, requestedStart);
            if (!requestedStart.isAfter(Instant.now())) {
                throw new BadRequestException("Дата начала тура уже прошла — выберите будущую дату");
            }
            if (count > TourProgramService.DEFAULT_CAPACITY) {
                throw new BadRequestException("В группе может быть не больше "
                        + TourProgramService.DEFAULT_CAPACITY + " человек");
            }
            if (request.guideId() != null && !request.guideId().isBlank()) {
                requestedGuideId = request.guideId().trim();
                programService.requireGuide(requestedGuideId);
                if (!programService.guideAvailable(requestedGuideId, tour, requestedStart, finish, null)) {
                    throw new BadRequestException("Выбранный гид занят на эти даты");
                }
            }
            if (count == 1) {
                long daysBefore = ChronoUnit.DAYS.between(Instant.now(), requestedStart);
                if (daysBefore < 3) {
                    throw new BadRequestException(
                            "До старта меньше 3 дней: группа из одного человека не успеет набраться. "
                                    + "Выберите существующую группу или другую дату.");
                }
                if (!Boolean.TRUE.equals(request.soloConfirmed())) {
                    String message = "В группе должно быть минимум 2 человека. "
                            + "Выберите существующую группу со свободными местами или подтвердите создание "
                            + "группы для одного: если за 3 дня до старта никто не присоединится, тур будет отменён.";
                    throw new BadRequestException(message, Map.of("groupStartDate", message));
                }
            }
            ageDate = requestedStart;
        } else {
            // Совместимость со старыми клиентами и тестами: бронирование без явной группы.
            int free = legacyFreeSeats(tour);
            if (count > free) {
                throw new BadRequestException("Свободных мест осталось: " + free);
            }
        }

        List<ValidatedTourist> questionnaires = validateQuestionnaires(request.tourists(), count, tour, ageDate);
        String primaryUsername = questionnaires.stream()
                .map(ValidatedTourist::tgUsername).filter(java.util.Objects::nonNull).findFirst()
                .orElseThrow(() -> new BadRequestException(
                        "Укажите Telegram username хотя бы у одного туриста",
                        Map.of("tourists", "Укажите Telegram username хотя бы у одного туриста")));
        String primaryEmail = questionnaires.stream()
                .map(ValidatedTourist::email).filter(java.util.Objects::nonNull).findFirst().orElse(null);

        List<Tourist> participants = new ArrayList<>();
        for (ValidatedTourist questionnaire : questionnaires) {
            participants.add(findOrCreateTourist(questionnaire));
        }
        Tourist buyer = participants.get(0);
        for (int i = 0; i < questionnaires.size(); i++) {
            if (questionnaires.get(i).tgUsername() != null) {
                buyer = participants.get(i);
                break;
            }
        }

        Contract contract = new Contract();
        contract.setId(UUID.randomUUID().toString());
        contract.setNumber(nextContractNumber());
        contract.setTourId(tour.getId());
        contract.setGroupId(selectedGroup == null ? null : selectedGroup.getId());
        contract.setRequestedStartDate(requestedStart);
        contract.setRequestedGuideId(requestedGuideId);
        contract.setTouristsCount(count);
        contract.setCustomerTgUsername(primaryUsername);
        contract.setCustomerEmail(primaryEmail);
        contract.setBuyerTouristId(buyer.getId());
        contract.setTotalPrice(tour.getPrice().multiply(BigDecimal.valueOf(count))
                .setScale(2, RoundingMode.HALF_UP));
        contract.setStatus(ContractStatus.CREATED.name());
        contract.setCreatedAt(Instant.now());
        contractRepository.save(contract);

        for (int i = 0; i < questionnaires.size(); i++) {
            ValidatedTourist questionnaire = questionnaires.get(i);
            Tourist tourist = participants.get(i);
            ContractTourist contractTourist = new ContractTourist();
            contractTourist.setId(UUID.randomUUID().toString());
            contractTourist.setContractId(contract.getId());
            contractTourist.setFullName(questionnaire.fio());
            contractTourist.setPosition(i + 1);
            contractTouristRepository.save(contractTourist);

            MemberList member = new MemberList();
            member.setId(UUID.randomUUID().toString());
            member.setContractId(contract.getId());
            member.setTouristId(tourist.getId());
            memberListRepository.save(member);

            if (questionnaire.tgUsername() != null) {
                PendingContractNotification pending = new PendingContractNotification();
                pending.setId(UUID.randomUUID().toString());
                pending.setContractId(contract.getId());
                pending.setTouristId(tourist.getId());
                pending.setKind("CONTRACT_CREATED");
                pending.setCreatedAt(Instant.now());
                pendingNotificationRepository.save(pending);
            }
        }

        eventPublisher.publishEvent(new ContractCreatedEvent(contract.getId()));
        return toResponse(contract, tour);
    }

    @Transactional(readOnly = true)
    public ContractDtos.ContractResponse get(String id) {
        Contract contract = findContract(id);
        return toResponse(contract, findTour(contract.getTourId()));
    }

    /** Payment stub is immediate; synchronized + transaction protects guide/seat assignment from races. */
    public synchronized ContractDtos.ContractResponse pay(String id) {
        Contract contract = findContract(id);
        ContractStatus status = ContractStatus.from(contract.getStatus());
        if (status == ContractStatus.PAID) {
            return toResponse(contract, findTour(contract.getTourId()));
        }
        if (status == ContractStatus.CANCELLED) {
            throw new BadRequestException("Отменённый договор нельзя оплатить");
        }
        Tour tour = findTour(contract.getTourId());
        GroupEntity group = contract.getGroupId() == null ? null
                : groupRepository.findById(contract.getGroupId()).orElse(null);

        // Свои даты: группа и гид появляются только после оплаты.
        if (group == null && contract.getRequestedStartDate() != null) {
            Instant start = contract.getRequestedStartDate();
            if (!start.isAfter(Instant.now())) {
                throw new BadRequestException("Дата старта уже прошла, оформите новую заявку");
            }
            Instant finish = programService.finishInstant(tour, start);
            int count = contract.getTouristsCount() == null ? 1 : contract.getTouristsCount();
            if (count > TourProgramService.DEFAULT_CAPACITY) {
                throw new BadRequestException("В группе может быть не больше "
                        + TourProgramService.DEFAULT_CAPACITY + " человек");
            }
            Guide guide;
            if (contract.getRequestedGuideId() != null) {
                guide = programService.requireGuide(contract.getRequestedGuideId());
                if (!programService.guideAvailable(guide.getId(), tour, start, finish, null)) {
                    throw new BadRequestException("Выбранный гид уже занят на эти даты — выберите другого гида или дату");
                }
            } else {
                guide = programService.pickRandomFreeGuide(tour, start, finish)
                        .orElseThrow(() -> new BadRequestException(
                                "На эти даты нет свободных гидов — выберите другую дату или существующую группу"));
            }
            group = new GroupEntity();
            group.setId(UUID.randomUUID().toString());
            LocalDate startLocal = start.atZone(TourTimezones.zone(tour)).toLocalDate();
            group.setName("Группа «" + tour.getName() + "» · " + startLocal.format(GROUP_DATE));
            group.setTourId(tour.getId());
            group.setGuideId(guide.getId());
            group.setStartDate(start);
            group.setFinishDate(finish);
            group.setCapacity(TourProgramService.DEFAULT_CAPACITY);
            group.setStatus(TourProgramService.GROUP_OPEN);
            group.setCreationDatetime(Instant.now());
            groupRepository.save(group);
            programService.snapshotGroupProgram(group, tour);
            contract.setGroupId(group.getId());
            contractRepository.save(contract);
        }

        if (group != null) {
            if (!TourProgramService.GROUP_OPEN.equals(group.getStatus())) {
                throw new BadRequestException("Группа отменена — оформите заявку на другие даты");
            }
            if (group.getStartDate() != null && !group.getStartDate().isAfter(Instant.now())) {
                throw new BadRequestException("Группа уже стартовала");
            }
            int count = contract.getTouristsCount() == null ? 1 : contract.getTouristsCount();
            int capacity = group.getCapacity() == null ? TourProgramService.DEFAULT_CAPACITY : group.getCapacity();
            if (programService.participants(group) + count > capacity) {
                throw new BadRequestException("В группе недостаточно свободных мест");
            }
        }

        contract.setStatus(ContractStatus.PENDING_PAYMENT.name());
        contractRepository.save(contract);

        PaymentResult result = paymentService.pay(contract);
        if (!result.success()) {
            contract.setStatus(status.name());
            contractRepository.save(contract);
            throw new BadRequestException(result.message());
        }
        contract.setStatus(ContractStatus.PAID.name());
        contract.setPaidAt(Instant.now());
        contractRepository.save(contract);

        if (group != null) {
            addContractTouristsToGroup(contract, group);
        }
        // Уведомление уйдёт после коммита и не сможет сломать оплату.
        eventPublisher.publishEvent(new ContractPaidEvent(contract.getId()));
        return toResponse(contract, tour);
    }

    private void addContractTouristsToGroup(Contract contract, GroupEntity group) {
        List<MemberList> members = memberListRepository.findByContractId(contract.getId());
        for (MemberList member : members) {
            if (!touristsGroupRepository.existsByGroupIdAndTouristId(group.getId(), member.getTouristId())) {
                TouristsGroup membership = new TouristsGroup();
                membership.setId(UUID.randomUUID().toString());
                membership.setGroupId(group.getId());
                membership.setTouristId(member.getTouristId());
                membership.setNumberOfParticipants(1);
                touristsGroupRepository.save(membership);
            }
        }
    }

    /** Повторная отправка уведомления менеджером. */
    public void resendNotification(String id) {
        Contract contract = findContract(id);
        if (!ContractStatus.PAID.name().equals(contract.getStatus())) {
            throw new BadRequestException("Уведомление отправляется только по оплаченному договору");
        }
        eventPublisher.publishEvent(new ContractPaidEvent(contract.getId()));
    }

    // ---------------- менеджер ----------------

    @Transactional(readOnly = true)
    public ManagerDtos.PageResponse<ContractDtos.ContractResponse> contracts(String status, int page, int size) {
        return contracts(status, null, null, null, "createdAt,desc", page, size);
    }

    public ManagerDtos.PageResponse<ContractDtos.ContractResponse> contracts(String status, String tourId,
                                                                               Instant dateFrom, Instant dateTo,
                                                                               String sort, int page, int size) {
        if (dateFrom != null && dateTo != null && dateFrom.isAfter(dateTo)) {
            throw new BadRequestException("Дата начала не может быть позже даты окончания");
        }
        String normalizedSort = sort == null || sort.isBlank() ? "createdAt,desc" : sort.trim();
        String property;
        Sort.Direction direction;
        switch (normalizedSort) {
            case "createdAt,desc" -> { property = "createdAt"; direction = Sort.Direction.DESC; }
            case "createdAt,asc" -> { property = "createdAt"; direction = Sort.Direction.ASC; }
            case "number,asc" -> { property = "number"; direction = Sort.Direction.ASC; }
            case "number,desc" -> { property = "number"; direction = Sort.Direction.DESC; }
            default -> throw new BadRequestException(
                    "Некорректная сортировка договоров: доступны createdAt,desc, createdAt,asc, number,asc и number,desc");
        }
        PageRequest pageable = PageRequest.of(page, size, Sort.by(direction, property));
        String normalizedStatus = status == null || status.isBlank() ? "" : ContractStatus.from(status).name();
        Instant from = dateFrom != null ? dateFrom : Instant.EPOCH;
        Instant to = dateTo != null ? dateTo : Instant.parse("9999-12-31T23:59:59Z");
        Page<Contract> result = contractRepository.searchManager(normalizedStatus,
                tourId == null ? "" : tourId, from, to, pageable);
        return new ManagerDtos.PageResponse<>(
                result.getContent().stream().map(contract -> toResponse(contract, findTourOrNull(contract.getTourId()))).toList(),
                result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages(), normalizedSort);
    }

    public ContractDtos.ContractResponse updateStatus(String id, String statusValue) {
        Contract contract = findContract(id);
        ContractStatus status;
        try {
            status = ContractStatus.from(statusValue);
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException(ex.getMessage());
        }
        contract.setStatus(status.name());
        if (status == ContractStatus.PAID && contract.getPaidAt() == null) {
            contract.setPaidAt(Instant.now());
            eventPublisher.publishEvent(new ContractPaidEvent(contract.getId()));
        }
        contractRepository.save(contract);
        return toResponse(contract, findTour(contract.getTourId()));
    }

    public void delete(String id) {
        Contract contract = findContract(id);
        pendingNotificationRepository.deleteByContractId(id);
        memberListRepository.deleteAll(memberListRepository.findByContractId(id));
        contractTouristRepository.deleteAll(contractTouristRepository.findByContractIdOrderByPositionAsc(id));
        contractRepository.delete(contract);
    }

    // ---------------- внутреннее ----------------

    private synchronized String nextContractNumber() {
        int year = LocalDate.now(ZoneId.of(TourTimezones.DEFAULT)).getYear();
        for (int i = 0; i < 100; i++) {
            String candidate = ContractNumbers.generate(year);
            if (!contractRepository.existsByNumber(candidate)) {
                return candidate;
            }
        }
        throw new BadRequestException("Не удалось сгенерировать номер договора");
    }

    private record ValidatedTourist(
            String fio,
            String phone,
            Instant birthdate,
            int medicalType,
            String email,
            String tgUsername,
            int ageAtTourStart
    ) {
    }

    private Tourist findOrCreateTourist(ValidatedTourist form) {
        Tourist tourist = touristRepository
                .findFirstByFioIgnoreCaseAndBirthdateAndPhoneNumber(form.fio(), form.birthdate(), form.phone())
                .orElseGet(() -> {
                    Tourist created = new Tourist();
                    created.setId(UUID.randomUUID().toString());
                    created.setFio(form.fio());
                    created.setBirthdate(form.birthdate());
                    created.setPhoneNumber(form.phone());
                    created.setCreatedAt(Instant.now());
                    return created;
                });
        tourist.setMedicalType(form.medicalType());
        if (form.email() != null) {
            tourist.setEmail(form.email());
        }
        if (form.tgUsername() != null) {
            tourist.setTgUsername(form.tgUsername());
        }
        if (tourist.getCreatedAt() == null) {
            tourist.setCreatedAt(Instant.now());
        }
        return touristRepository.save(tourist);
    }

    private List<ValidatedTourist> validateQuestionnaires(List<ContractDtos.TouristRequest> raw,
                                                          int count, Tour tour, Instant startDate) {
        if (raw == null || raw.size() != count) {
            throw new BadRequestException("Количество анкет должно совпадать с количеством туристов",
                    Map.of("tourists", "Количество анкет должно совпадать с количеством туристов"));
        }
        Map<String, String> errors = new LinkedHashMap<>();
        List<ValidatedTourist> result = new ArrayList<>();
        ZoneId zone = TourTimezones.zone(tour);
        LocalDate today = LocalDate.now(zone);
        LocalDate tourStart = startDate == null ? null : startDate.atZone(zone).toLocalDate();
        if (tourStart == null) {
            errors.put("tourists", "У тура не указана дата начала");
        }
        for (int i = 0; i < raw.size(); i++) {
            int number = i + 1;
            String prefix = "tourists[" + i + "].";
            ContractDtos.TouristRequest form = raw.get(i);
            String fio = null;
            String phone = null;
            Instant birthdate = null;
            String email = null;
            String tgUsername = null;
            Integer medicalType = form.medicalType();
            int ageAtStart = -1;

            try {
                fio = FieldRules.personName(form.fio(), "ФИО");
            } catch (BadRequestException ex) {
                errors.put(prefix + "fio", "Турист " + number + ": " + ex.getMessage());
            }
            try {
                phone = FieldRules.requiredPhone(form.phone());
            } catch (BadRequestException ex) {
                errors.put(prefix + "phone", "Турист " + number + ": " + ex.getMessage());
            }
            if (form.birthdate() == null) {
                errors.put(prefix + "birthdate", "Турист " + number + ": укажите дату рождения");
            } else {
                LocalDate birth = form.birthdate();
                if (birth.isAfter(today)) {
                    errors.put(prefix + "birthdate", "Турист " + number + ": дата рождения не может быть в будущем");
                } else if (birth.isBefore(today.minusYears(120))) {
                    errors.put(prefix + "birthdate", "Турист " + number + ": возраст не может превышать 120 лет");
                } else {
                    birthdate = birth.atStartOfDay(zone).toInstant();
                    if (tourStart != null) {
                        ageAtStart = Period.between(birth, tourStart).getYears();
                    }
                }
            }
            if (!MedicalType.isValid(medicalType)) {
                errors.put(prefix + "medicalType", "Турист " + number + ": выберите уровень здоровья");
            }
            try {
                email = FieldRules.optionalEmail(form.email());
            } catch (BadRequestException ex) {
                errors.put(prefix + "email", "Турист " + number + ": " + ex.getMessage());
            }
            try {
                tgUsername = TelegramUsernames.optional(form.tgUsername());
            } catch (BadRequestException ex) {
                errors.put(prefix + "tgUsername", "Турист " + number + ": " + ex.getMessage());
            }
            if (fio != null && phone != null && birthdate != null && MedicalType.isValid(medicalType)
                    && !errors.containsKey(prefix + "email") && !errors.containsKey(prefix + "tgUsername")) {
                result.add(new ValidatedTourist(fio, phone, birthdate, medicalType, email, tgUsername, ageAtStart));
            }
        }
        if (!errors.isEmpty()) {
            throw new BadRequestException(errors.values().iterator().next(), errors);
        }
        boolean hasUsername = result.stream().anyMatch(item -> item.tgUsername() != null);
        if (!hasUsername) {
            String message = "Укажите Telegram username хотя бы у одного туриста";
            throw new BadRequestException(message, Map.of("tourists", message));
        }
        boolean hasAdult = result.stream().anyMatch(item -> item.ageAtTourStart() >= 18);
        if (!hasAdult) {
            String message = "В договоре должен быть хотя бы один совершеннолетний турист "
                    + "(возраст на дату начала тура)";
            throw new BadRequestException(message, Map.of("tourists", message));
        }
        return result;
    }

    private Contract findContract(String id) {
        return contractRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Договор не найден"));
    }

    private Tour findTour(String id) {
        return tourRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Тур не найден"));
    }

    private Tour findTourOrNull(String id) {
        return id == null ? null : tourRepository.findById(id).orElse(null);
    }

    private Tour findActiveTour(String id) {
        Tour tour = findTour(id);
        if (!Boolean.TRUE.equals(tour.getActive())) {
            throw new BadRequestException("Тур недоступен для бронирования");
        }
        return tour;
    }

    private int legacyFreeSeats(Tour tour) {
        int capacity = tour.getCapacity() == null ? 0 : tour.getCapacity();
        long groupSeats = touristsGroupRepository.sumParticipantsByTour(tour.getId());
        long bookingSeats = contractRepository.sumActiveTourists(tour.getId());
        return (int) Math.max(0, capacity - groupSeats - bookingSeats);
    }

    private ContractDtos.PublicTourResponse toPublicTour(Tour tour) {
        List<ContractDtos.ProgramItem> program = programService.templateItems(tour).stream()
                .map(this::toProgramItem)
                .toList();
        ZoneId zone = TourTimezones.zone(tour);
        long duration = programService.durationDays(tour);
        List<ContractDtos.PublicGroupResponse> upcoming = programService.nearestGroups(tour, 100, Instant.now());
        int freeSeats = upcoming.stream().mapToInt(item -> item.freeSeats() == null ? 0 : item.freeSeats()).sum();
        if (upcoming.isEmpty() && tour.getCapacity() != null) {
            freeSeats = legacyFreeSeats(tour);
        }
        return new ContractDtos.PublicTourResponse(
                tour.getId(), tour.getName(), tour.getDescription(), tour.getDirection(),
                tour.getCountry() == null || tour.getCountry().isBlank() ? "Россия" : tour.getCountry(),
                zone.getId(), tour.getPrice(),
                tour.getStartDate(), tour.getFinishDate(), tour.getCapacity(), freeSeats, duration,
                imageFor(tour), List.of("Проживание по программе", "Трансфер", "Сопровождение гида"),
                program);
    }

    private ContractDtos.ProgramItem toProgramItem(TourProgramItem item) {
        int minutes = item.getStartTimeMinutes() == null ? 0 : item.getStartTimeMinutes();
        String localTime = String.format("%02d:%02d", minutes / 60, minutes % 60);
        return new ContractDtos.ProgramItem(
                item.getEventName(),
                null,
                item.getDuration(),
                JournalStatus.eventTypeLabel(item.getType() == null ? 0 : item.getType()),
                item.getDayOffset(),
                localTime);
    }

    private String imageFor(Tour tour) {
        if (tour.getImageUrl() != null && !tour.getImageUrl().isBlank()) {
            return tour.getImageUrl();
        }
        String direction = tour.getDirection() == null ? "" : tour.getDirection().toLowerCase(Locale.ROOT);
        if (direction.contains("алтай")) {
            return "https://images.unsplash.com/photo-1464822759023-fed622ff2c3b?auto=format&fit=crop&w=1200&q=70";
        }
        if (direction.contains("дагестан")) {
            return "https://images.unsplash.com/photo-1500534314209-a25ddb2bd429?auto=format&fit=crop&w=1200&q=70";
        }
        if (direction.contains("карел")) {
            return "https://images.unsplash.com/photo-1470770841072-f978cf4d019e?auto=format&fit=crop&w=1200&q=70";
        }
        return "https://images.unsplash.com/photo-1500530855697-b586d89ba3ee?auto=format&fit=crop&w=1200&q=70";
    }

    private ContractDtos.ContractResponse toResponse(Contract contract, Tour tour) {
        List<ContractDtos.ContractTouristDto> tourists = contractTouristRepository
                .findByContractIdOrderByPositionAsc(contract.getId()).stream()
                .map(item -> new ContractDtos.ContractTouristDto(item.getFullName(), item.getPosition()))
                .toList();
        GroupEntity group = contract.getGroupId() == null ? null
                : groupRepository.findById(contract.getGroupId()).orElse(null);
        Guide guide = group != null && group.getGuideId() != null
                ? guideRepository.findById(group.getGuideId()).orElse(null) : null;
        Instant start = tour != null ? tour.getStartDate() : null;
        Instant finish = tour != null ? tour.getFinishDate() : null;
        if (contract.getRequestedStartDate() != null) {
            start = contract.getRequestedStartDate();
            if (tour != null) {
                finish = programService.finishInstant(tour, start);
            }
        }
        if (group != null) {
            start = group.getStartDate();
            finish = group.getFinishDate();
        }
        return new ContractDtos.ContractResponse(
                contract.getId(), contract.getNumber(), contract.getTourId(),
                tour != null ? tour.getName() : null, tour != null ? tour.getDirection() : null,
                start, finish,
                contract.getTouristsCount(), contract.getCustomerTgUsername(), contract.getCustomerEmail(),
                contract.getTotalPrice(), contract.getStatus(), ContractStatus.labelOf(contract.getStatus()),
                contract.getCreatedAt(), contract.getPaidAt(), contract.getNotificationSentAt(), tourists,
                contract.getGroupId(),
                group != null ? group.getName() : null,
                group != null ? group.getGuideId() : null,
                guide != null ? guide.getFio() : null);
    }
}
