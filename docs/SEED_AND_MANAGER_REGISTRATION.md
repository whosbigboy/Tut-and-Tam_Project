# Изменённые файлы: seed-данные и регистрация менеджера

Полные версии файлов на момент сдачи. Проект: `Tut-and-Tam_Server`.


---

## Задача 1 — тестовые данные

`src/main/java/com/whosbigboy/tutandtam/config/DemoDataSeeder.java`

```java
package com.whosbigboy.tutandtam.config;

import com.whosbigboy.tutandtam.entity.Contract;
import com.whosbigboy.tutandtam.entity.EventEntity;
import com.whosbigboy.tutandtam.entity.Feedback;
import com.whosbigboy.tutandtam.entity.GroupEntity;
import com.whosbigboy.tutandtam.entity.Guide;
import com.whosbigboy.tutandtam.entity.Manager;
import com.whosbigboy.tutandtam.entity.MemberList;
import com.whosbigboy.tutandtam.entity.Tour;
import com.whosbigboy.tutandtam.entity.TourJournal;
import com.whosbigboy.tutandtam.entity.Tourist;
import com.whosbigboy.tutandtam.entity.TouristsGroup;
import com.whosbigboy.tutandtam.repository.ContractRepository;
import com.whosbigboy.tutandtam.repository.EventRepository;
import com.whosbigboy.tutandtam.repository.FeedbackRepository;
import com.whosbigboy.tutandtam.repository.GroupRepository;
import com.whosbigboy.tutandtam.repository.GuideRepository;
import com.whosbigboy.tutandtam.repository.ManagerRepository;
import com.whosbigboy.tutandtam.repository.MemberListRepository;
import com.whosbigboy.tutandtam.repository.TourJournalRepository;
import com.whosbigboy.tutandtam.repository.TourRepository;
import com.whosbigboy.tutandtam.repository.TouristRepository;
import com.whosbigboy.tutandtam.repository.TouristsGroupRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;

/**
 * Демонстрационные данные, привязанные к контрольной дате 16.12.2026.
 *
 * <p>Сид идемпотентен: все записи имеют фиксированные UUID и обновляются через save,
 * поэтому повторный запуск не создаёт дубликаты. Пользовательские записи с другими
 * UUID не затрагиваются. Пароли демо-аккаунтов хэшируются BCryptPasswordEncoder.</p>
 *
 * <p>Сценарии:</p>
 * <ul>
 *   <li>«Карелия» — завершённый тур (01–06.12.2026) с отзывами;</li>
 *   <li>«Алтай» — активный тур (09–20.12.2026) с пройденными, просроченным и
 *       предстоящими мероприятиями;</li>
 *   <li>«Дагестан» — будущий тур (05–11.01.2027);</li>
 *   <li>«Сбор группы» — событие через 45 минут от запуска для проверки напоминаний.</li>
 * </ul>
 */
@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true", matchIfMissing = true)
public class DemoDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    /** Контрольная дата тестовых данных. */
    private static final LocalDate DEMO_DATE = LocalDate.of(2026, 12, 16);
    private static final ZoneId ZONE = ZoneId.of("Europe/Moscow");

    private final ManagerRepository managerRepository;
    private final GuideRepository guideRepository;
    private final TourRepository tourRepository;
    private final EventRepository eventRepository;
    private final TourJournalRepository journalRepository;
    private final GroupRepository groupRepository;
    private final TouristRepository touristRepository;
    private final TouristsGroupRepository membersRepository;
    private final ContractRepository contractRepository;
    private final MemberListRepository memberListRepository;
    private final FeedbackRepository feedbackRepository;
    private final PasswordEncoder passwordEncoder;

    public DemoDataSeeder(ManagerRepository managerRepository, GuideRepository guideRepository,
                          TourRepository tourRepository, EventRepository eventRepository,
                          TourJournalRepository journalRepository, GroupRepository groupRepository,
                          TouristRepository touristRepository, TouristsGroupRepository membersRepository,
                          ContractRepository contractRepository, MemberListRepository memberListRepository,
                          FeedbackRepository feedbackRepository, PasswordEncoder passwordEncoder) {
        this.managerRepository = managerRepository;
        this.guideRepository = guideRepository;
        this.tourRepository = tourRepository;
        this.eventRepository = eventRepository;
        this.journalRepository = journalRepository;
        this.groupRepository = groupRepository;
        this.touristRepository = touristRepository;
        this.membersRepository = membersRepository;
        this.contractRepository = contractRepository;
        this.memberListRepository = memberListRepository;
        this.feedbackRepository = feedbackRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        Manager manager = ensureManager("00000000-0000-0000-0000-000000000001", "Анна Морозова",
                "manager@tutandtam.ru", "manager123", "90000000001");
        Guide guide = ensureGuide("00000000-0000-0000-0000-000000000011", "Игорь Ветров",
                "guide@tutandtam.ru", "guide123", "90000000002");

        Tour karelia = tour("00000000-0000-0000-0000-000000000102", "Карелия: шхеры и водопады",
                "Ладожские шхеры, водопад Кивач и рускеальские мраморы.",
                "Карелия", new BigDecimal("54000.00"),
                at(-15, 8, 0), at(-10, 20, 0), 10, false);
        Tour altai = tour("00000000-0000-0000-0000-000000000101", "Алтай: тропа к Белухе",
                "Одиннадцать дней в горах Алтая: перевалы, кедровые леса и ночёвки у костра.",
                "Горный Алтай", new BigDecimal("78000.00"),
                at(-7, 9, 0), at(4, 19, 0), 10, true);
        Tour dagestan = tour("00000000-0000-0000-0000-000000000103", "Дагестан: дорога орлов",
                "Сулакский каньон, древний Дербент и солёное озеро Баскунчак.",
                "Дагестан", new BigDecimal("62000.00"),
                at(20, 8, 0), at(26, 20, 0), 10, true);

        EventEntity transfer = event("00000000-0000-0000-0000-000000000201", "Трансфер из аэропорта",
                at(-7, 10, 0), 90, 0);
        EventEntity camp = event("00000000-0000-0000-0000-000000000202", "Завтрак в лагере",
                at(-6, 8, 0), 60, 2);
        EventEntity trek = event("00000000-0000-0000-0000-000000000203", "Треккинг к водопаду",
                at(-6, 10, 30), 240, 4);
        EventEntity dinner = event("00000000-0000-0000-0000-000000000204", "Ужин у костра",
                at(-4, 19, 0), 120, 2);
        EventEntity summit = event("00000000-0000-0000-0000-000000000205", "Восхождение на смотровую",
                at(1, 7, 30), 300, 4);
        EventEntity bath = event("00000000-0000-0000-0000-000000000206", "Баня и отдых",
                at(2, 17, 0), 150, 3);
        EventEntity kivach = event("00000000-0000-0000-0000-000000000207", "Водопад Кивач",
                at(-13, 11, 0), 180, 1);
        EventEntity canyon = event("00000000-0000-0000-0000-000000000208", "Сулакский каньон",
                at(21, 9, 30), 300, 1);
        // Единственное событие, привязанное к моменту запуска: нужно для проверки напоминаний.
        Instant soon = Instant.now().plus(45, ChronoUnit.MINUTES).truncatedTo(ChronoUnit.MINUTES);
        EventEntity pickup = event("00000000-0000-0000-0000-000000000209", "Сбор группы у трансфера",
                soon, 45, 0);

        journal("00000000-0000-0000-0000-000000000601", altai, transfer, 1, transfer.getDatetime());
        journal("00000000-0000-0000-0000-000000000602", altai, camp, 2, camp.getDatetime());
        journal("00000000-0000-0000-0000-000000000603", altai, trek, 1, trek.getDatetime());
        journal("00000000-0000-0000-0000-000000000604", altai, dinner, 0, dinner.getDatetime());
        journal("00000000-0000-0000-0000-000000000605", altai, summit, 0, summit.getDatetime());
        journal("00000000-0000-0000-0000-000000000606", altai, bath, 0, bath.getDatetime());
        journal("00000000-0000-0000-0000-000000000607", karelia, kivach, 1, kivach.getDatetime());
        journal("00000000-0000-0000-0000-000000000608", dagestan, canyon, 0, canyon.getDatetime());
        journal("00000000-0000-0000-0000-000000000609", altai, pickup, 0, pickup.getDatetime());

        Tourist maria = tourist("00000000-0000-0000-0000-000000000401", "Иванова Мария Сергеевна",
                "m.ivanova@example.com", "9001112233", date(1988, 5, 14), at(-150, 12, 0));
        Tourist alexey = tourist("00000000-0000-0000-0000-000000000402", "Петров Алексей Иванович",
                "a.petrov@example.com", "9002223344", date(1979, 9, 3), at(-120, 12, 0));
        Tourist olga = tourist("00000000-0000-0000-0000-000000000403", "Сидорова Ольга Павловна",
                "o.sidorova@example.com", "9003334455", date(1992, 2, 27), at(-90, 12, 0));
        Tourist dmitry = tourist("00000000-0000-0000-0000-000000000404", "Кузнецов Дмитрий Олегович",
                "d.kuznetsov@example.com", "9004445566", date(1985, 11, 19), at(-30, 12, 0));

        Contract first = contract("00000000-0000-0000-0000-000000000501", "CN-2026-001", 1, maria, alexey, olga);
        Contract second = contract("00000000-0000-0000-0000-000000000502", "CN-2026-002", 4, dmitry);

        GroupEntity cedar = group("00000000-0000-0000-0000-000000000301", "Группа «Кедр»", altai, guide, manager,
                at(-14, 12, 0));
        GroupEntity wave = group("00000000-0000-0000-0000-000000000302", "Группа «Волна»", karelia, guide, manager,
                at(-26, 12, 0));
        GroupEntity eagle = group("00000000-0000-0000-0000-000000000303", "Группа «Орёл»", dagestan, guide, manager,
                at(-6, 12, 0));

        member("00000000-0000-0000-0000-000000000901", cedar, maria, 2);
        member("00000000-0000-0000-0000-000000000902", cedar, alexey, 1);
        member("00000000-0000-0000-0000-000000000906", cedar, dmitry, 1);
        member("00000000-0000-0000-0000-000000000907", cedar, olga, 1);
        member("00000000-0000-0000-0000-000000000903", wave, maria, 2);
        member("00000000-0000-0000-0000-000000000904", wave, olga, 1);
        member("00000000-0000-0000-0000-000000000905", eagle, dmitry, 1);

        feedback("00000000-0000-0000-0000-000000000701", karelia, maria, 5,
                "Отличная поездка: шхеры прекрасны, гид внимательный.", at(-9, 18, 0));
        feedback("00000000-0000-0000-0000-000000000702", karelia, alexey, 4,
                "Насыщенная программа и уютные стоянки. Хотелось бы больше времени на Киваче.", at(-8, 12, 0));

        log.info("Demo data ready for {}: tours {}, events {}, journal {}, groups {}, tourists {}, feedback {}. "
                        + "Near-term event 00000000-0000-0000-0000-000000000209 starts at {}",
                DEMO_DATE, tourRepository.count(), eventRepository.count(), journalRepository.count(),
                groupRepository.count(), touristRepository.count(), feedbackRepository.count(), soon);
    }

    private Manager ensureManager(String id, String fio, String email, String password, String phone) {
        return managerRepository.findById(id).orElseGet(() -> {
            Manager manager = new Manager();
            manager.setId(id);
            manager.setFio(fio);
            manager.setEmail(email);
            manager.setPasswordHash(passwordEncoder.encode(password));
            manager.setPhoneNumber(phone);
            return managerRepository.save(manager);
        });
    }

    private Guide ensureGuide(String id, String fio, String email, String password, String phone) {
        return guideRepository.findById(id).orElseGet(() -> {
            Guide guide = new Guide();
            guide.setId(id);
            guide.setFio(fio);
            guide.setEmail(email);
            guide.setPasswordHash(passwordEncoder.encode(password));
            guide.setPhoneNumber(phone);
            return guideRepository.save(guide);
        });
    }

    private Tour tour(String id, String name, String description, String direction, BigDecimal price,
                      Instant start, Instant finish, int capacity, boolean active) {
        Tour tour = tourRepository.findById(id).orElseGet(Tour::new);
        tour.setId(id);
        tour.setName(name);
        tour.setDescription(description);
        tour.setDirection(direction);
        tour.setPrice(price);
        tour.setStartDate(start);
        tour.setFinishDate(finish);
        tour.setCapacity(capacity);
        tour.setActive(active);
        return tourRepository.save(tour);
    }

    private EventEntity event(String id, String name, Instant when, int duration, int type) {
        EventEntity event = eventRepository.findById(id).orElseGet(EventEntity::new);
        event.setId(id);
        event.setName(name);
        event.setDatetime(when);
        event.setDuration(duration);
        event.setType(type);
        return eventRepository.save(event);
    }

    private void journal(String id, Tour tour, EventEntity event, int status, Instant startDate) {
        journal(id, tour, event, status, startDate, startDate.plus(Duration.ofMinutes(event.getDuration())));
    }

    private void journal(String id, Tour tour, EventEntity event, int status, Instant startDate, Instant finishDate) {
        TourJournal journal = journalRepository.findById(id).orElseGet(TourJournal::new);
        journal.setId(id);
        journal.setTourId(tour.getId());
        journal.setEventId(event.getId());
        journal.setStatus(status);
        journal.setStartDate(startDate);
        journal.setFinishDate(finishDate);
        journal.setReminderSent(false);
        journalRepository.save(journal);
    }

    private Tourist tourist(String id, String fio, String email, String phone, Instant birthdate, Instant createdAt) {
        Tourist tourist = touristRepository.findById(id).orElseGet(Tourist::new);
        tourist.setId(id);
        tourist.setFio(fio);
        tourist.setEmail(email);
        tourist.setPhoneNumber(phone);
        tourist.setBirthdate(birthdate);
        tourist.setCreatedAt(createdAt);
        tourist.setMedicalType(0);
        // social_id привязывается ботом — не перезаписываем существующее значение.
        return touristRepository.save(tourist);
    }

    private Contract contract(String id, String number, int firstMemberNumber, Tourist... tourists) {
        Contract contract = contractRepository.findById(id).orElseGet(Contract::new);
        contract.setId(id);
        contract.setNumHash(number);
        contractRepository.save(contract);
        int index = 0;
        for (Tourist tourist : tourists) {
            String memberId = String.format("00000000-0000-0000-0000-0000000008%02d", firstMemberNumber + index++);
            MemberList member = memberListRepository.findById(memberId).orElseGet(MemberList::new);
            member.setId(memberId);
            member.setContractId(id);
            member.setTouristId(tourist.getId());
            memberListRepository.save(member);
        }
        return contract;
    }

    private GroupEntity group(String id, String name, Tour tour, Guide guide, Manager manager, Instant created) {
        GroupEntity group = groupRepository.findById(id).orElseGet(GroupEntity::new);
        group.setId(id);
        group.setName(name);
        group.setTourId(tour.getId());
        group.setGuideId(guide.getId());
        group.setManagerId(manager.getId());
        group.setCreationDatetime(created);
        return groupRepository.save(group);
    }

    private void member(String id, GroupEntity group, Tourist tourist, int participants) {
        TouristsGroup member = membersRepository.findById(id).orElseGet(TouristsGroup::new);
        member.setId(id);
        member.setGroupId(group.getId());
        member.setTouristId(tourist.getId());
        member.setNumberOfParticipants(participants);
        membersRepository.save(member);
    }

    private void feedback(String id, Tour tour, Tourist tourist, int rating, String text, Instant submittedAt) {
        Feedback feedback = feedbackRepository.findById(id).orElseGet(Feedback::new);
        feedback.setId(id);
        feedback.setTourId(tour.getId());
        feedback.setTouristId(tourist.getId());
        feedback.setRating(rating);
        feedback.setText(text);
        feedback.setSubmittedAt(submittedAt);
        feedbackRepository.save(feedback);
    }

    private static Instant at(int dayOffset, int hour, int minute) {
        return DEMO_DATE.plusDays(dayOffset).atTime(hour, minute).atZone(ZONE).toInstant();
    }

    private static Instant date(int year, int month, int day) {
        return LocalDate.of(year, month, day).atStartOfDay(ZONE).toInstant();
    }
}
```


---

## Задача 2 — DTO регистрации

`src/main/java/com/whosbigboy/tutandtam/dto/AuthDtos.java`

```java
package com.whosbigboy.tutandtam.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public final class AuthDtos {
    private AuthDtos() {
    }

    public record ContractAuthRequest(
            @NotBlank @Size(max = 100) String contractNumber
    ) {
    }

    public record ContractAuthResponse(
            boolean found,
            List<TouristIdentity> members
    ) {
    }

    public record TouristIdentity(
            String touristId,
            String fio
    ) {
    }

    public record LoginRequest(
            @NotBlank @Email @Size(max = 100) String email,
            @NotBlank @Size(max = 100) String password
    ) {
    }

    /** Ответ входа. При ошибке authenticated=false, остальные поля null, HTTP 200 не маскирует отказ. */
    public record LoginResponse(
            boolean authenticated,
            String userId,
            String fio,
            String role,
            String token
    ) {
    }

    public record TouristLoginRequest(
            @NotBlank @Size(max = 100) String contractNumber,
            @NotBlank @Size(max = 36) String touristId
    ) {
    }

    public record SupportRequest(
            @NotBlank @Size(max = 1000) String message
    ) {
    }

    public record FeedbackRequest(
            @NotBlank @Size(max = 36) String tourId,
            @NotNull Integer rating,
            @NotBlank @Size(max = 255) String text
    ) {
    }

    /** Привязка аккаунта соцсети (telegram chat id) к туристу или гиду. */
    public record SocialIdRequest(
            @NotBlank @Size(max = 100) String socialId
    ) {
    }

    /** Самостоятельная регистрация менеджера из Telegram-бота. */
    public record ManagerRegisterRequest(
            @NotBlank(message = "Укажите ФИО")
            @Size(max = 100, message = "ФИО не должно быть длиннее 100 символов") String fio,
            @NotBlank(message = "Укажите email")
            @Email(message = "Некорректный email")
            @Size(max = 100, message = "Email не должен быть длиннее 100 символов") String email
    ) {
    }

    /** Пароль возвращается один раз; в БД хранится только BCrypt-хэш. */
    public record ManagerRegisterResponse(
            boolean success,
            String message,
            String password
    ) {
    }
}
```


---

## Задача 2 — сервис регистрации

`src/main/java/com/whosbigboy/tutandtam/service/AuthService.java`

```java
package com.whosbigboy.tutandtam.service;

import com.whosbigboy.tutandtam.dto.AuthDtos;
import com.whosbigboy.tutandtam.entity.Contract;
import com.whosbigboy.tutandtam.entity.Guide;
import com.whosbigboy.tutandtam.entity.Manager;
import com.whosbigboy.tutandtam.entity.MemberList;
import com.whosbigboy.tutandtam.entity.Tourist;
import com.whosbigboy.tutandtam.exception.BadRequestException;
import com.whosbigboy.tutandtam.exception.ConflictException;
import com.whosbigboy.tutandtam.repository.ContractRepository;
import com.whosbigboy.tutandtam.repository.GuideRepository;
import com.whosbigboy.tutandtam.repository.ManagerRepository;
import com.whosbigboy.tutandtam.repository.MemberListRepository;
import com.whosbigboy.tutandtam.repository.TourRepository;
import com.whosbigboy.tutandtam.repository.TouristRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class AuthService {

    private final ContractRepository contractRepository;
    private final MemberListRepository memberListRepository;
    private final TouristRepository touristRepository;
    private final GuideRepository guideRepository;
    private final ManagerRepository managerRepository;
    private final PasswordEncoder passwordEncoder;
    private final TourRepository tourRepository;
    private final JwtService jwtService;

    public AuthService(ContractRepository contractRepository,
                       MemberListRepository memberListRepository,
                       TouristRepository touristRepository,
                       GuideRepository guideRepository,
                       ManagerRepository managerRepository,
                       PasswordEncoder passwordEncoder,
                       TourRepository tourRepository,
                       JwtService jwtService) {
        this.contractRepository = contractRepository;
        this.memberListRepository = memberListRepository;
        this.touristRepository = touristRepository;
        this.guideRepository = guideRepository;
        this.managerRepository = managerRepository;
        this.passwordEncoder = passwordEncoder;
        this.tourRepository = tourRepository;
        this.jwtService = jwtService;
    }

    public AuthDtos.ContractAuthResponse checkContract(String contractNumber) {
        return contractRepository.findByNumHash(contractNumber.trim())
                .map(this::buildContractResponse)
                .orElseGet(() -> new AuthDtos.ContractAuthResponse(false, Collections.emptyList()));
    }

    public AuthDtos.LoginResponse authenticateGuide(String email, String password) {
        return guideRepository.findByEmail(email.trim().toLowerCase())
                .filter(guide -> passwordEncoder.matches(password, guide.getPasswordHash()))
                .map(guide -> new AuthDtos.LoginResponse(true, guide.getId(), guide.getFio(), "GUIDE",
                        jwtService.issue(guide.getId(), "GUIDE")))
                .orElseGet(() -> new AuthDtos.LoginResponse(false, null, null, null, null));
    }

    public AuthDtos.LoginResponse authenticateManager(String email, String password) {
        return managerRepository.findByEmail(email.trim().toLowerCase())
                .filter(manager -> passwordEncoder.matches(password, manager.getPasswordHash()))
                .map(manager -> new AuthDtos.LoginResponse(true, manager.getId(), manager.getFio(), "MANAGER",
                        jwtService.issue(manager.getId(), "MANAGER")))
                .orElseGet(() -> new AuthDtos.LoginResponse(false, null, null, null, null));
    }

    public AuthDtos.LoginResponse authenticateTourist(AuthDtos.TouristLoginRequest request) {
        Contract contract = contractRepository.findByNumHash(request.contractNumber().trim())
                .orElseThrow(() -> new BadRequestException("Контракт не найден"));
        boolean member = memberListRepository.findByContractId(contract.getId()).stream()
                .anyMatch(item -> request.touristId().equals(item.getTouristId()));
        if (!member) {
            throw new BadRequestException("Турист не входит в контракт");
        }
        Tourist tourist = touristRepository.findById(request.touristId())
                .orElseThrow(() -> new BadRequestException("Турист не найден"));
        return new AuthDtos.LoginResponse(true, tourist.getId(), tourist.getFio(), "TOURIST",
                jwtService.issue(tourist.getId(), "TOURIST"));
    }

    /**
     * Регистрация менеджера: уникальный email, случайный пароль, BCrypt-хэш.
     * Пароль возвращается вызывающей стороне один раз и нигде не логируется.
     */
    public AuthDtos.ManagerRegisterResponse registerManager(String fio, String email) {
        String name = fio == null ? "" : fio.trim().replaceAll("\\s+", " ");
        if (name.isEmpty()) {
            throw new BadRequestException("Укажите ФИО");
        }
        if (name.length() > 100) {
            throw new BadRequestException("ФИО не должно быть длиннее 100 символов");
        }
        String login = email == null ? "" : email.trim().toLowerCase();
        if (managerRepository.findByEmail(login).isPresent()) {
            throw new ConflictException("Менеджер с такой почтой уже зарегистрирован");
        }
        String password = PasswordGenerator.generate();
        Manager manager = new Manager();
        manager.setId(java.util.UUID.randomUUID().toString());
        manager.setFio(name);
        manager.setEmail(login);
        manager.setPasswordHash(passwordEncoder.encode(password));
        // Телефон при регистрации не запрашивается — поле в схеме nullable.
        manager.setPhoneNumber(null);
        managerRepository.save(manager);
        return new AuthDtos.ManagerRegisterResponse(true,
                "Менеджер зарегистрирован. Пароль показан один раз — сохраните его и смените после входа.",
                password);
    }

    /** Публичный каталог активных туров для бота («Посмотреть туры»). */
    public List<Map<String, Object>> listPublicTours() {
        List<Map<String, Object>> result = new ArrayList<>();
        for (var tour : tourRepository.findByActiveTrue()) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("tourId", tour.getId());
            item.put("name", tour.getName());
            item.put("description", tour.getDescription());
            item.put("direction", tour.getDirection());
            item.put("price", tour.getPrice());
            item.put("startDate", tour.getStartDate());
            item.put("finishDate", tour.getFinishDate());
            result.add(item);
        }
        return result;
    }

    private AuthDtos.ContractAuthResponse buildContractResponse(Contract contract) {
        List<String> ids = memberListRepository.findByContractId(contract.getId()).stream()
                .map(MemberList::getTouristId)
                .distinct()
                .limit(8)
                .toList();
        Map<String, Tourist> touristsById = touristRepository.findByIdIn(ids).stream()
                .collect(Collectors.toMap(Tourist::getId, Function.identity()));
        List<AuthDtos.TouristIdentity> identities = ids.stream()
                .map(touristsById::get)
                .filter(java.util.Objects::nonNull)
                .map(tourist -> new AuthDtos.TouristIdentity(tourist.getId(), tourist.getFio()))
                .toList();
        return new AuthDtos.ContractAuthResponse(true, identities);
    }
}
```


---

## Задача 2 — генератор паролей

`src/main/java/com/whosbigboy/tutandtam/service/PasswordGenerator.java`

```java
package com.whosbigboy.tutandtam.service;

import java.security.SecureRandom;

/**
 * Криптостойкая генерация паролей для самостоятельной регистрации менеджера.
 * Пароль не логируется и не сохраняется в открытом виде.
 */
public final class PasswordGenerator {

    private static final int DEFAULT_LENGTH = 16;
    private static final char[] ALPHABET =
            "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789!@#$%^&*".toCharArray();
    private static final SecureRandom RANDOM = new SecureRandom();

    private PasswordGenerator() {
    }

    public static String generate() {
        return generate(DEFAULT_LENGTH);
    }

    public static String generate(int length) {
        if (length < 12) {
            throw new IllegalArgumentException("Пароль должен быть не короче 12 символов");
        }
        StringBuilder result = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            result.append(ALPHABET[RANDOM.nextInt(ALPHABET.length)]);
        }
        return result.toString();
    }
}
```


---

## Задача 2 — публичный endpoint

`src/main/java/com/whosbigboy/tutandtam/controller/ManagerRegistrationController.java`

```java
package com.whosbigboy.tutandtam.controller;

import com.whosbigboy.tutandtam.dto.AuthDtos;
import com.whosbigboy.tutandtam.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Публичная регистрация менеджера. Вызывается Telegram-ботом; пароль генерируется
 * на сервере и возвращается ровно один раз.
 */
@RestController
@RequestMapping("/api/managers")
@Tag(name = "Регистрация менеджера", description = "Самостоятельное создание аккаунта менеджера из бота")
public class ManagerRegistrationController {

    private final AuthService authService;

    public ManagerRegistrationController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    @Operation(
            summary = "Зарегистрировать менеджера",
            description = "Проверяет уникальность email, генерирует криптостойкий пароль (16 символов), "
                    + "сохраняет BCrypt-хэш и возвращает пароль один раз. Телефон не требуется.",
            responses = {
                    @ApiResponse(responseCode = "201", description = "Менеджер зарегистрирован",
                            content = @Content(schema = @Schema(implementation = AuthDtos.ManagerRegisterResponse.class))),
                    @ApiResponse(responseCode = "400", description = "Некорректные ФИО или email"),
                    @ApiResponse(responseCode = "409", description = "Менеджер с такой почтой уже зарегистрирован")
            }
    )
    public ResponseEntity<AuthDtos.ManagerRegisterResponse> register(
            @Valid @RequestBody AuthDtos.ManagerRegisterRequest request) {
        AuthDtos.ManagerRegisterResponse response = authService.registerManager(request.fio(), request.email());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}
```


---

## Задача 2 — SecurityConfig

`src/main/java/com/whosbigboy/tutandtam/config/SecurityConfig.java`

```java
package com.whosbigboy.tutandtam.config;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfigurationSource;

import java.time.Instant;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final CorsConfigurationSource corsConfigurationSource;
    private final Environment environment;

    public SecurityConfig(JwtAuthenticationFilter jwtAuthenticationFilter,
                          CorsConfigurationSource corsConfigurationSource,
                          Environment environment) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
        this.corsConfigurationSource = corsConfigurationSource;
        this.environment = environment;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http.csrf(csrf -> csrf.disable())
                .cors(cors -> cors.configurationSource(corsConfigurationSource))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(handling -> handling
                        .authenticationEntryPoint((request, response, ex) ->
                                writeError(response, HttpStatus.UNAUTHORIZED, "Требуется аутентификация",
                                        request.getRequestURI()))
                        .accessDeniedHandler((request, response, ex) ->
                                writeError(response, HttpStatus.FORBIDDEN, "Недостаточно прав",
                                        request.getRequestURI())))
                .authorizeHttpRequests(authorize -> {
                    authorize.requestMatchers("/api/auth/**", "/api/managers/register", "/swagger-ui.html", "/swagger-ui/**",
                            "/api-docs/**", "/actuator/health", "/actuator/health/**").permitAll();
                    if (environment.acceptsProfiles(Profiles.of("dev"))) {
                        authorize.requestMatchers("/h2-console/**").permitAll();
                    } else {
                        authorize.requestMatchers("/h2-console/**").denyAll();
                    }
                    authorize.anyRequest().authenticated();
                });
        if (environment.acceptsProfiles(Profiles.of("dev"))) {
            http.headers(headers -> headers.frameOptions(frame -> frame.sameOrigin()));
        }
        http.addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    private void writeError(HttpServletResponse response, HttpStatus status, String message, String path)
            throws java.io.IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        String body = "{\"timestamp\":\"" + Instant.now() + "\",\"status\":" + status.value()
                + ",\"error\":\"" + escape(status.getReasonPhrase()) + "\",\"message\":\"" + escape(message)
                + "\",\"path\":\"" + escape(path) + "\",\"fieldErrors\":null}";
        response.getWriter().write(body);
    }

    private String escape(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", " ");
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
```


---

## Тесты backend

`src/test/java/com/whosbigboy/tutandtam/ApiIntegrationTest.java`

```java
package com.whosbigboy.tutandtam;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Сквозные проверки API на H2: роли, валидация, отчёты, туристский доступ.
 * Демо-данные создаются сидером (CN-2026-001, manager@tutandtam.ru/manager123).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApiIntegrationTest {

    private static final String MANAGER_EMAIL = "manager@tutandtam.ru";
    private static final String MANAGER_PASSWORD = "manager123";
    private static final String GUIDE_EMAIL = "guide@tutandtam.ru";
    private static final String GUIDE_PASSWORD = "guide123";
    private static final String CONTRACT = "CN-2026-001";
    private static final String ALTAI_TOUR = "00000000-0000-0000-0000-000000000101";

    @Autowired
    private MockMvc mvc;

    private String token(String path, String email, String password) throws Exception {
        String body = mvc.perform(post(path)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.token");
    }

    private String managerToken() throws Exception {
        return token("/api/auth/manager/login", MANAGER_EMAIL, MANAGER_PASSWORD);
    }

    private String touristToken() throws Exception {
        String contract = mvc.perform(post("/api/auth/tourist/contract-check")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"contractNumber\":\"" + CONTRACT + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.found").value(true))
                .andReturn().getResponse().getContentAsString();
        String touristId = JsonPath.read(contract, "$.members[0].touristId");
        String login = mvc.perform(post("/api/auth/tourist/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"contractNumber\":\"" + CONTRACT + "\",\"touristId\":\"" + touristId + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(login, "$.token");
    }

    @Test
    void publicEndpointsWorkWithoutToken() throws Exception {
        mvc.perform(get("/api/auth/tours"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].tourId").exists());
        mvc.perform(get("/actuator/health"))
                .andExpect(status().isOk());
    }

    @Test
    void anonymousRequestGets401() throws Exception {
        mvc.perform(get("/api/manager/dashboard"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("Требуется аутентификация"));
    }

    @Test
    void managerSeesDashboardAfterLogin() throws Exception {
        String token = managerToken();
        mvc.perform(get("/api/manager/dashboard").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activeTours").isNumber())
                .andExpect(jsonPath("$.groups").isArray())
                .andExpect(jsonPath("$.upcomingEvents").isArray());
    }

    @Test
    void guideCannotReachManagerApi() throws Exception {
        String token = token("/api/auth/guide/login", GUIDE_EMAIL, GUIDE_PASSWORD);
        mvc.perform(get("/api/manager/dashboard").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void managerCannotUseTouristApi() throws Exception {
        String token = managerToken();
        mvc.perform(get("/api/tourists/me/tour").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    void touristSeesOwnTourAndGroup() throws Exception {
        String token = touristToken();
        mvc.perform(get("/api/tourists/me/tour").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tourName").value("Алтай: тропа к Белухе"))
                .andExpect(jsonPath("$.events").isArray());
        mvc.perform(get("/api/tourists/me/group").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.members").isArray())
                .andExpect(jsonPath("$.participants").value(4));
    }

    @Test
    void guideSeesOwnGroupAndTour() throws Exception {
        String token = token("/api/auth/guide/login", GUIDE_EMAIL, GUIDE_PASSWORD);
        mvc.perform(get("/api/guides/me/tour").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tourName").exists());
    }

    @Test
    void contractCheckRejectsUnknownContract() throws Exception {
        mvc.perform(post("/api/auth/tourist/contract-check")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"contractNumber\":\"CN-0000\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.found").value(false))
                .andExpect(jsonPath("$.members").isEmpty());
    }

    @Test
    void touristLoginRequiresTouristFromContract() throws Exception {
        mvc.perform(post("/api/auth/tourist/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"contractNumber\":\"" + CONTRACT + "\",\"touristId\":\"unknown-id\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void invalidPaginationIsRejected() throws Exception {
        mvc.perform(get("/api/manager/tours?page=-1").header("Authorization", "Bearer " + managerToken()))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/manager/tours?size=500").header("Authorization", "Bearer " + managerToken()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void validationErrorsContainFieldNames() throws Exception {
        mvc.perform(post("/api/manager/tours")
                        .header("Authorization", "Bearer " + managerToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\",\"active\":true}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.name").exists());
    }

    @Test
    void deletingTouristWithGroupIsConflict() throws Exception {
        mvc.perform(delete("/api/manager/tourists/00000000-0000-0000-0000-000000000401")
                        .header("Authorization", "Bearer " + managerToken()))
                .andExpect(status().isConflict());
    }

    @Test
    void timelineReturnsColorStatuses() throws Exception {
        mvc.perform(get("/api/manager/tours/" + ALTAI_TOUR + "/timeline")
                        .header("Authorization", "Bearer " + managerToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.points[0].colorStatus").exists())
                .andExpect(jsonPath("$.points[0].statusLabel").exists());
    }

    @Test
    void managerCanRenameSelf() throws Exception {
        String token = managerToken();
        String body = mvc.perform(get("/api/manager/profile").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(MANAGER_EMAIL))
                .andReturn().getResponse().getContentAsString();
        String original = JsonPath.read(body, "$.fio");

        mvc.perform(patch("/api/manager/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fio\":\"  Анна Тестова  \"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fio").value("Анна Тестова"));

        mvc.perform(patch("/api/manager/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fio\":\"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.fio").exists());

        String guideToken = token("/api/auth/guide/login", GUIDE_EMAIL, GUIDE_PASSWORD);
        mvc.perform(patch("/api/manager/profile")
                        .header("Authorization", "Bearer " + guideToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fio\":\"Гид\"}"))
                .andExpect(status().isForbidden());

        mvc.perform(patch("/api/manager/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fio\":\"" + original + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fio").value(original));
    }

    @Test
    void eventsListWorksWithoutDateFilters() throws Exception {
        mvc.perform(get("/api/manager/events")
                        .header("Authorization", "Bearer " + managerToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.totalElements").exists());
    }

    @Test
    void tourReportIsXlsx() throws Exception {
        byte[] report = mvc.perform(get("/api/manager/reports/tour/" + ALTAI_TOUR)
                        .header("Authorization", "Bearer " + managerToken()))
                .andExpect(status().isOk())
                .andExpect(content().contentType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(report).startsWith((byte) 'P', (byte) 'K');
        assertThat(report.length).isGreaterThan(1000);
    }

    @Test
    void periodReportValidatesDates() throws Exception {
        mvc.perform(get("/api/manager/reports/period?from=2027-02-01&to=2027-01-01&tourIds=" + ALTAI_TOUR)
                        .header("Authorization", "Bearer " + managerToken()))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/manager/reports/period?from=2026-01-01&to=2027-01-01")
                        .header("Authorization", "Bearer " + managerToken()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void supportTicketFlowWorks() throws Exception {
        String token = touristToken();
        mvc.perform(post("/api/tourists/me/support")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"Нужна помощь с трансфером\"}"))
                .andExpect(status().isAccepted());
        mvc.perform(get("/api/manager/support-tickets").header("Authorization", "Bearer " + managerToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].message").exists());
    }

    @Test
    void feedbackRequiresFinishedTour() throws Exception {
        String token = touristToken();
        mvc.perform(post("/api/tourists/me/feedback")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tourId\":\"" + ALTAI_TOUR + "\",\"rating\":5,\"text\":\"Отлично\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Оставить отзыв можно только после завершения тура"));
    }

    @Test
    void expiredOrBrokenTokenIsRejected() throws Exception {
        mvc.perform(get("/api/manager/dashboard").header("Authorization", "Bearer not-a-jwt"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void managerCanRegisterAndLoginWithGeneratedPassword() throws Exception {
        String email = "new.manager." + java.util.UUID.randomUUID().toString().substring(0, 8) + "@example.com";
        String body = mvc.perform(post("/api/managers/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fio\":\"  Павел  Смирнов \",\"email\":\"" + email.toUpperCase() + "\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.password").isNotEmpty())
                .andReturn().getResponse().getContentAsString();
        String password = JsonPath.read(body, "$.password");
        assertThat(password).hasSizeGreaterThanOrEqualTo(12);
        assertThat(password).doesNotContain(" ");

        mvc.perform(post("/api/auth/manager/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authenticated").value(true))
                .andExpect(jsonPath("$.role").value("MANAGER"));

        mvc.perform(post("/api/managers/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fio\":\"Павел Смирнов\",\"email\":\"" + email + "\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Менеджер с такой почтой уже зарегистрирован"));
    }

    @Test
    void managerRegistrationValidatesFields() throws Exception {
        mvc.perform(post("/api/managers/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fio\":\"   \",\"email\":\"not-an-email\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.fio").exists())
                .andExpect(jsonPath("$.fieldErrors.email").exists());
    }
}
```


---

## Бот — меню

`telegram-bot/app/keyboards.py`

```python
"""Клавиатуры бота."""
from __future__ import annotations

from aiogram.types import InlineKeyboardButton, InlineKeyboardMarkup
from aiogram.utils.keyboard import InlineKeyboardBuilder


def start_menu() -> InlineKeyboardMarkup:
    builder = InlineKeyboardBuilder()
    builder.button(text="🔑 Авторизация", callback_data="auth")
    builder.button(text="🗺 Посмотреть туры", callback_data="tours")
    builder.button(text="🧑‍💼 Хочу стать менеджером", callback_data="register")
    builder.adjust(1)
    return builder.as_markup()


def role_menu() -> InlineKeyboardMarkup:
    builder = InlineKeyboardBuilder()
    builder.button(text="Я турист", callback_data="auth:tourist")
    builder.button(text="Я гид", callback_data="auth:guide")
    builder.button(text="← Назад", callback_data="start")
    builder.adjust(1)
    return builder.as_markup()


def members_menu(members: list[dict]) -> InlineKeyboardMarkup:
    builder = InlineKeyboardBuilder()
    for member in members[:8]:
        builder.button(text=str(member.get("fio"))[:50], callback_data=f"tourist:{member.get('touristId')}")
    builder.button(text="← Назад", callback_data="auth")
    builder.adjust(1)
    return builder.as_markup()


def tourist_menu() -> InlineKeyboardMarkup:
    builder = InlineKeyboardBuilder()
    builder.button(text="👥 Моя группа", callback_data="m:group")
    builder.button(text="🧭 Мой тур", callback_data="m:tour")
    builder.button(text="📞 Связь с гидом", callback_data="m:guide")
    builder.button(text="🆘 Связь с менеджером", callback_data="m:support")
    builder.button(text="⭐ Обратная связь", callback_data="m:feedback")
    builder.button(text="🚪 Выйти", callback_data="m:logout")
    builder.adjust(2, 2, 1, 1)
    return builder.as_markup()


def guide_menu() -> InlineKeyboardMarkup:
    builder = InlineKeyboardBuilder()
    builder.button(text="👥 Моя группа", callback_data="m:group")
    builder.button(text="🧭 Мой тур", callback_data="m:tour")
    builder.button(text="📣 Массовая рассылка", callback_data="m:broadcast")
    builder.button(text="🚪 Выйти", callback_data="m:logout")
    builder.adjust(2, 1, 1)
    return builder.as_markup()


def back_to_menu() -> InlineKeyboardMarkup:
    return InlineKeyboardMarkup(inline_keyboard=[[InlineKeyboardButton(text="← В меню", callback_data="menu")]])
```


---

## Бот — сценарий регистрации

`telegram-bot/app/handlers.py`

```python
"""Хендлеры бота: авторизация, меню туриста и гида, поддержка, отзывы, рассылка."""
from __future__ import annotations

import logging
import re

from aiogram import F, Router
from aiogram.filters import Command, CommandStart
from aiogram.fsm.context import FSMContext
from aiogram.fsm.state import State, StatesGroup
from aiogram.types import CallbackQuery, Message

from . import texts
from .api_client import BackendClient, BackendError
from .keyboards import (
    back_to_menu,
    guide_menu,
    members_menu,
    role_menu,
    start_menu,
    tourist_menu,
)
from .session import Session, SessionStore

log = logging.getLogger(__name__)
router = Router()


class Auth(StatesGroup):
    contract = State()
    guide_email = State()
    guide_password = State()


class Support(StatesGroup):
    message = State()


class Feedback(StatesGroup):
    rating = State()
    text = State()


class Broadcast(StatesGroup):
    message = State()


class Registration(StatesGroup):
    fio = State()
    email = State()


EMAIL_RE = re.compile(r"^[^@\s]+@[^@\s]+\.[^@\s]{2,}$")


def menu_for(role: str):
    return guide_menu() if role == "GUIDE" else tourist_menu()


# ---------------- старт ----------------

@router.message(CommandStart())
async def start(message: Message, state: FSMContext, sessions: SessionStore) -> None:
    await state.clear()
    session = sessions.get(message.chat.id)
    text = texts.welcome(message.from_user.full_name if message.from_user else "")
    if session:
        text += f"\n\nВы вошли как <b>{session.fio}</b>."
        await message.answer(text, reply_markup=menu_for(session.role))
    else:
        await message.answer(text, reply_markup=start_menu())


@router.message(Command("help"))
async def help_command(message: Message) -> None:
    await message.answer(
        "Доступные команды:\n"
        "/start — главное меню\n"
        "/logout — выйти из аккаунта\n\n"
        "Если тур уже начался, откройте «Мой тур» — там программа и статусы мероприятий."
    )


@router.message(Command("logout"))
async def logout_command(message: Message, sessions: SessionStore, state: FSMContext) -> None:
    sessions.clear(message.chat.id)
    await state.clear()
    await message.answer("Вы вышли из аккаунта.", reply_markup=start_menu())


@router.callback_query(F.data == "start")
async def back_to_start(callback: CallbackQuery, state: FSMContext, sessions: SessionStore) -> None:
    await callback.answer()
    await state.clear()
    session = sessions.get(callback.message.chat.id)
    if session and callback.message:
        await callback.message.edit_text(
            texts.welcome(session.fio) + f"\n\nВы вошли как <b>{session.fio}</b>.",
            reply_markup=menu_for(session.role),
        )
    elif callback.message:
        await callback.message.edit_text(texts.welcome(), reply_markup=start_menu())


# ---------------- регистрация менеджера ----------------

@router.callback_query(F.data == "register")
async def register_start(callback: CallbackQuery, state: FSMContext) -> None:
    await callback.answer()
    await state.clear()
    await state.set_state(Registration.fio)
    await callback.message.edit_text(
        "Регистрация менеджера.\n\nВведите ФИО (до 100 символов).",
        reply_markup=back_to_menu(),
    )


@router.message(Registration.fio)
async def register_fio(message: Message, state: FSMContext) -> None:
    fio = (message.text or "").strip()
    if not fio or len(fio) > 100:
        await message.answer("ФИО не должно быть пустым и длиннее 100 символов. Введите ещё раз.")
        return
    await state.update_data(fio=fio)
    await state.set_state(Registration.email)
    await message.answer("Введите email для входа в веб-кабинет.")


@router.message(Registration.email)
async def register_email(message: Message, state: FSMContext, client: BackendClient) -> None:
    email = (message.text or "").strip().lower()
    if len(email) > 100 or not EMAIL_RE.match(email):
        await message.answer("Похоже, это не почта. Пришлите адрес вида name@example.ru.")
        return
    data = await state.get_data()
    fio = str(data.get("fio") or "").strip()
    if not fio:
        await state.set_state(Registration.fio)
        await message.answer("Введите ФИО (до 100 символов).")
        return
    try:
        result = await client.register_manager(fio, email)
    except BackendError as error:
        await message.answer(error.message)
        return
    password = result.get("password") if isinstance(result, dict) else None
    if not result.get("success") or not password:
        await message.answer("Не удалось завершить регистрацию. Попробуйте позже.")
        return
    await state.clear()
    # Пароль отправляется один раз и не сохраняется ботом.
    await message.answer(texts.registration_success(email, str(password)), reply_markup=start_menu())


# ---------------- туры без авторизации ----------------

@router.callback_query(F.data == "tours")
async def public_tours(callback: CallbackQuery, client: BackendClient) -> None:
    await callback.answer()
    try:
        tours = await client.public_tours()
    except BackendError as error:
        await callback.message.answer(f"Не удалось получить туры: {error.message}")
        return
    if not tours:
        await callback.message.answer("Сейчас нет активных туров. Загляните позже.")
        return
    cards = [texts.tour_card(tour, index) for index, tour in enumerate(tours[:10], start=1)]
    await callback.message.answer("\n\n".join(cards), reply_markup=start_menu(), disable_web_page_preview=True)


# ---------------- авторизация ----------------

@router.callback_query(F.data == "auth")
async def auth(callback: CallbackQuery, state: FSMContext) -> None:
    await callback.answer()
    await state.clear()
    await callback.message.edit_text("Кто вы в поездке?", reply_markup=role_menu())


@router.callback_query(F.data == "auth:tourist")
async def auth_tourist(callback: CallbackQuery, state: FSMContext) -> None:
    await callback.answer()
    await state.set_state(Auth.contract)
    await state.update_data(contract=None)
    await callback.message.edit_text(
        "Пришлите номер договора (как в путевке), например <code>CN-2026-001</code>."
    )


@router.callback_query(F.data == "auth:guide")
async def auth_guide(callback: CallbackQuery, state: FSMContext) -> None:
    await callback.answer()
    await state.set_state(Auth.guide_email)
    await callback.message.edit_text("Пришлите вашу рабочую почту.")


@router.message(Auth.contract)
async def contract_number(message: Message, state: FSMContext, client: BackendClient) -> None:
    contract = (message.text or "").strip()
    if len(contract) < 3:
        await message.answer("Номер договора слишком короткий. Попробуйте ещё раз.")
        return
    try:
        result = await client.contract_check(contract)
    except BackendError as error:
        await message.answer(f"Ошибка проверки договора: {error.message}")
        return
    if not result.get("found") or not result.get("members"):
        await message.answer(
            "Такого договора не нашлось. Проверьте номер на путевке и пришлите снова.",
        )
        return
    await state.update_data(contract=contract)
    await message.answer(
        "Договор найден. Выберите, под чьим именем войти:",
        reply_markup=members_menu(result["members"]),
    )


@router.callback_query(F.data.startswith("tourist:"))
async def tourist_login(callback: CallbackQuery, state: FSMContext, client: BackendClient, sessions: SessionStore) -> None:
    await callback.answer()
    tourist_id = callback.data.split(":", 1)[1]
    data = await state.get_data()
    contract = data.get("contract")
    if not contract:
        await callback.message.answer("Сначала пришлите номер договора: /start → Авторизация.")
        return
    try:
        result = await client.tourist_login(contract, tourist_id)
    except BackendError as error:
        await callback.message.answer(f"Не удалось войти: {error.message}")
        return
    if not result.get("authenticated") or not result.get("token"):
        await callback.message.answer("Не удалось войти по этому договору.")
        return

    session = Session(result["token"], result.get("role", "TOURIST"), result.get("userId", ""), result.get("fio", ""))
    sessions.set(callback.message.chat.id, session)
    await state.clear()
    try:
        await client.link_social(session.token, callback.message.chat.id)
    except BackendError as error:
        log.warning("Не удалось привязать chat id: %s", error.message)

    await callback.message.edit_text(
        f"Готово! Вы вошли как <b>{session.fio}</b>. Вот что можно сделать:",
        reply_markup=tourist_menu(),
    )


@router.message(Auth.guide_email)
async def guide_email(message: Message, state: FSMContext) -> None:
    email = (message.text or "").strip()
    if "@" not in email:
        await message.answer("Похоже, это не почта. Пришлите адрес вида name@example.ru.")
        return
    await state.update_data(email=email)
    await state.set_state(Auth.guide_password)
    await message.answer("Теперь пришлите пароль. Сообщение с паролем лучше удалить после входа.")


@router.message(Auth.guide_password)
async def guide_password(message: Message, state: FSMContext, client: BackendClient, sessions: SessionStore) -> None:
    data = await state.get_data()
    email = data.get("email", "")
    password = (message.text or "").strip()
    if not password:
        await message.answer("Пароль пустой. Пришлите пароль ещё раз.")
        return
    try:
        result = await client.guide_login(email, password)
    except BackendError as error:
        await message.answer(f"Не удалось войти: {error.message}")
        return
    if not result.get("authenticated") or not result.get("token"):
        await message.answer("Такого гида нет или пароль неверный. Попробуйте снова: /start → Авторизация.")
        await state.clear()
        return

    session = Session(result["token"], "GUIDE", result.get("userId", ""), result.get("fio", ""))
    sessions.set(message.chat.id, session)
    await state.clear()
    try:
        await message.delete()
    except Exception:  # noqa: BLE001 — удаление не критично
        pass
    try:
        await client.link_social_guide(session.token, message.chat.id)
    except BackendError as error:
        log.warning("Не удалось привязать chat id гида: %s", error.message)

    await message.answer(
        f"Здравствуйте, <b>{session.fio}</b>! Вы вошли как гид.",
        reply_markup=guide_menu(),
    )


# ---------------- меню ----------------

@router.callback_query(F.data == "menu")
async def menu(callback: CallbackQuery, sessions: SessionStore) -> None:
    await callback.answer()
    session = sessions.get(callback.message.chat.id)
    if not session:
        await callback.message.edit_text(texts.welcome(), reply_markup=start_menu())
        return
    await callback.message.edit_text(
        f"<b>{session.fio}</b>\nВыберите раздел:",
        reply_markup=menu_for(session.role),
    )


@router.callback_query(F.data == "m:logout")
async def logout(callback: CallbackQuery, sessions: SessionStore, state: FSMContext) -> None:
    await callback.answer()
    sessions.clear(callback.message.chat.id)
    await state.clear()
    await callback.message.edit_text("Вы вышли из аккаунта.\n\n" + texts.welcome(), reply_markup=start_menu())


@router.callback_query(F.data == "m:group")
async def my_group(callback: CallbackQuery, sessions: SessionStore, client: BackendClient) -> None:
    await callback.answer()
    session = sessions.get(callback.message.chat.id)
    if not session:
        await callback.message.answer("Сначала войдите: /start → Авторизация.")
        return
    try:
        group = await client.guide_group(session.token) if session.role == "GUIDE" else await client.my_group(session.token)
    except BackendError as error:
        await callback.message.answer(f"Не удалось загрузить группу: {error.message}", reply_markup=back_to_menu())
        return
    await callback.message.answer(texts.group_card(group), reply_markup=back_to_menu())


@router.callback_query(F.data == "m:tour")
async def my_tour(callback: CallbackQuery, sessions: SessionStore, client: BackendClient) -> None:
    await callback.answer()
    session = sessions.get(callback.message.chat.id)
    if not session:
        await callback.message.answer("Сначала войдите: /start → Авторизация.")
        return
    try:
        tour = await client.guide_tour(session.token) if session.role == "GUIDE" else await client.my_tour(session.token)
    except BackendError as error:
        await callback.message.answer(f"Не удалось загрузить тур: {error.message}", reply_markup=back_to_menu())
        return
    await callback.message.answer(texts.tour_card_details(tour), reply_markup=back_to_menu())


@router.callback_query(F.data == "m:guide")
async def guide_contact(callback: CallbackQuery, sessions: SessionStore, client: BackendClient) -> None:
    await callback.answer()
    session = sessions.get(callback.message.chat.id)
    if not session:
        await callback.message.answer("Сначала войдите: /start → Авторизация.")
        return
    try:
        contact = await client.guide_contact(session.token)
    except BackendError as error:
        await callback.message.answer(f"Гид недоступен: {error.message}", reply_markup=back_to_menu())
        return
    await callback.message.answer(texts.guide_contact(contact), reply_markup=back_to_menu())


@router.callback_query(F.data == "m:support")
async def support_start(callback: CallbackQuery, state: FSMContext, sessions: SessionStore) -> None:
    await callback.answer()
    if not sessions.get(callback.message.chat.id):
        await callback.message.answer("Сначала войдите: /start → Авторизация.")
        return
    await state.set_state(Support.message)
    await callback.message.answer(
        "Опишите проблему одним сообщением — передадим менеджеру поддержки."
    )


@router.message(Support.message)
async def support_message(message: Message, state: FSMContext, client: BackendClient, sessions: SessionStore) -> None:
    session = sessions.get(message.chat.id)
    if not session:
        await state.clear()
        await message.answer("Сессия истекла, войдите заново: /start → Авторизация.")
        return
    text = (message.text or "").strip()
    if len(text) < 3:
        await message.answer("Слишком коротко. Опишите проблему подробнее.")
        return
    try:
        await client.send_support(session.token, text)
    except BackendError as error:
        await message.answer(f"Не удалось отправить: {error.message}", reply_markup=back_to_menu())
        return
    await state.clear()
    await message.answer(
        "Передал ваше обращение менеджеру — он свяжется с вами. Спасибо!",
        reply_markup=menu_for(session.role),
    )


@router.callback_query(F.data == "m:feedback")
async def feedback_start(callback: CallbackQuery, state: FSMContext, sessions: SessionStore, client: BackendClient) -> None:
    await callback.answer()
    session = sessions.get(callback.message.chat.id)
    if not session:
        await callback.message.answer("Сначала войдите: /start → Авторизация.")
        return
    try:
        tour = await client.my_tour(session.token)
    except BackendError as error:
        await callback.message.answer(f"Не удалось загрузить тур: {error.message}", reply_markup=back_to_menu())
        return
    await state.update_data(tour_id=tour.get("tourId"), tour_name=tour.get("tourName"))
    await state.set_state(Feedback.rating)
    await callback.message.answer(
        f"Оцените тур «{tour.get('tourName')}» от 1 до 5.\n"
        "Отзыв можно оставить только после завершения поездки."
    )


@router.message(Feedback.rating)
async def feedback_rating(message: Message, state: FSMContext) -> None:
    raw = (message.text or "").strip()
    if not raw.isdigit() or not 1 <= int(raw) <= 5:
        await message.answer("Оценка должна быть числом от 1 до 5. Напишите, например, 4.")
        return
    await state.update_data(rating=int(raw))
    await state.set_state(Feedback.text)
    await message.answer("Спасибо! Теперь напишите пару слов о поездке.")


@router.message(Feedback.text)
async def feedback_text(message: Message, state: FSMContext, client: BackendClient, sessions: SessionStore) -> None:
    session = sessions.get(message.chat.id)
    data = await state.get_data()
    text = (message.text or "").strip()
    if not session:
        await state.clear()
        await message.answer("Сессия истекла, войдите заново: /start → Авторизация.")
        return
    if len(text) < 2:
        await message.answer("Напишите хотя бы несколько слов.")
        return
    try:
        await client.send_feedback(session.token, str(data.get("tour_id")), int(data.get("rating", 5)), text[:255])
    except BackendError as error:
        await message.answer(f"Не удалось сохранить отзыв: {error.message}", reply_markup=back_to_menu())
        await state.clear()
        return
    await state.clear()
    await message.answer("Отзыв сохранён, спасибо! Он поможет нам сделать туры лучше.", reply_markup=menu_for(session.role))


@router.callback_query(F.data == "m:broadcast")
async def broadcast_start(callback: CallbackQuery, state: FSMContext, sessions: SessionStore) -> None:
    await callback.answer()
    session = sessions.get(callback.message.chat.id)
    if not session or session.role != "GUIDE":
        await callback.message.answer("Рассылка доступна только гиду.")
        return
    await state.set_state(Broadcast.message)
    await callback.message.answer("Напишите сообщение для всей группы — отправлю после вашего подтверждения.")


@router.message(Broadcast.message)
async def broadcast_message(message: Message, state: FSMContext, client: BackendClient, sessions: SessionStore) -> None:
    session = sessions.get(message.chat.id)
    if not session:
        await state.clear()
        await message.answer("Сессия истекла, войдите заново: /start → Авторизация.")
        return
    text = (message.text or "").strip()
    if len(text) < 2:
        await message.answer("Сообщение пустое. Напишите текст рассылки.")
        return
    try:
        result = await client.broadcast(session.token, text)
    except BackendError as error:
        await message.answer(f"Рассылка не отправлена: {error.message}", reply_markup=back_to_menu())
        await state.clear()
        return
    await state.clear()
    await message.answer(
        f"Отправлено {result.get('recipients', 0)} участникам группы.",
        reply_markup=guide_menu(),
    )


@router.message()
async def fallback(message: Message, sessions: SessionStore) -> None:
    session = sessions.get(message.chat.id)
    if session:
        await message.answer("Не понял. Воспользуйтесь меню ниже.", reply_markup=menu_for(session.role))
    else:
        await message.answer("Не понял. Начните с /start.", reply_markup=start_menu())
```


---

## Бот — HTTP-клиент

`telegram-bot/app/api_client.py`

```python
"""HTTP-клиент к серверу «Тут-И-Там».

Вынесен отдельно от хендлеров, чтобы бот можно было тестировать без Telegram.
"""
from __future__ import annotations

from typing import Any, Optional

import httpx


class BackendError(Exception):
    """Ошибка API с человекочитаемым сообщением."""

    def __init__(self, message: str, status: int = 0) -> None:
        super().__init__(message)
        self.message = message
        self.status = status


class BackendClient:
    def __init__(self, base_url: str, timeout: float = 15.0, transport: Optional[httpx.AsyncBaseTransport] = None):
        self._client = httpx.AsyncClient(base_url=base_url.rstrip("/"), timeout=timeout, transport=transport)

    async def close(self) -> None:
        await self._client.aclose()

    # ---------- низкий уровень ----------

    async def _request(
        self,
        method: str,
        path: str,
        *,
        token: Optional[str] = None,
        json: Optional[dict[str, Any]] = None,
    ) -> Any:
        headers = {}
        if token:
            headers["Authorization"] = f"Bearer {token}"
        try:
            response = await self._client.request(method, path, headers=headers, json=json)
        except httpx.HTTPError as exc:  # сеть/таймаут
            raise BackendError("Сервер недоступен, попробуйте позже", 0) from exc

        if response.status_code == 204:
            return None
        try:
            payload = response.json()
        except ValueError:
            payload = None
        if response.status_code >= 400:
            message = "Не удалось выполнить действие"
            if isinstance(payload, dict) and payload.get("message"):
                message = payload["message"]
            raise BackendError(message, response.status_code)
        return payload

    # ---------- авторизация ----------

    async def public_tours(self) -> list[dict[str, Any]]:
        return await self._request("GET", "/api/auth/tours") or []

    async def contract_check(self, contract_number: str) -> dict[str, Any]:
        return await self._request(
            "POST", "/api/auth/tourist/contract-check", json={"contractNumber": contract_number}
        )

    async def tourist_login(self, contract_number: str, tourist_id: str) -> dict[str, Any]:
        return await self._request(
            "POST",
            "/api/auth/tourist/login",
            json={"contractNumber": contract_number, "touristId": tourist_id},
        )

    async def guide_login(self, email: str, password: str) -> dict[str, Any]:
        return await self._request("POST", "/api/auth/guide/login", json={"email": email, "password": password})

    async def register_manager(self, fio: str, email: str) -> dict[str, Any]:
        """Публичная регистрация менеджера; сервер возвращает пароль один раз."""
        return await self._request("POST", "/api/managers/register", json={"fio": fio, "email": email})

    # ---------- общее ----------

    async def link_social(self, token: str, chat_id: int) -> None:
        await self._request("POST", "/api/tourists/me/social-id", token=token, json={"socialId": str(chat_id)})

    async def link_social_guide(self, token: str, chat_id: int) -> None:
        await self._request("POST", "/api/guides/me/social-id", token=token, json={"socialId": str(chat_id)})

    # ---------- турист ----------

    async def my_group(self, token: str) -> dict[str, Any]:
        return await self._request("GET", "/api/tourists/me/group", token=token)

    async def my_tour(self, token: str) -> dict[str, Any]:
        return await self._request("GET", "/api/tourists/me/tour", token=token)

    async def guide_contact(self, token: str) -> dict[str, Any]:
        return await self._request("GET", "/api/tourists/me/guide-contact", token=token)

    async def send_support(self, token: str, message: str) -> None:
        await self._request("POST", "/api/tourists/me/support", token=token, json={"message": message})

    async def send_feedback(self, token: str, tour_id: str, rating: int, text: str) -> None:
        await self._request(
            "POST",
            "/api/tourists/me/feedback",
            token=token,
            json={"tourId": tour_id, "rating": rating, "text": text},
        )

    # ---------- гид ----------

    async def guide_group(self, token: str) -> dict[str, Any]:
        return await self._request("GET", "/api/guides/me/group", token=token)

    async def guide_tour(self, token: str) -> dict[str, Any]:
        return await self._request("GET", "/api/guides/me/tour", token=token)

    async def broadcast(self, token: str, message: str) -> dict[str, Any]:
        return await self._request("POST", "/api/guides/me/broadcast", token=token, json={"message": message})
```


---

## Бот — тексты

`telegram-bot/app/texts.py`

```python
"""Тексты сообщений бота. Вынесены отдельно, чтобы их можно было тестировать."""
from __future__ import annotations

import html
from typing import Any

COLOR_EMOJI = {"green": "🟢", "blue": "🔵", "red": "🔴", "gray": "⚪"}


def money(value: Any) -> str:
    if value in (None, ""):
        return "цена по запросу"
    try:
        return f"{int(float(value)):,}".replace(",", " ") + " ₽"
    except (TypeError, ValueError):
        return str(value)


def welcome(name: str = "") -> str:
    hello = f"Здравствуйте, {html.escape(name)}!" if name else "Здравствуйте!"
    return (
        f"<b>{hello}</b>\n"
        "Это бот туроператора «Тут-И-Там».\n\n"
        "Здесь можно посмотреть свою группу и программу тура, написать гиду или менеджеру, "
        "оставить отзыв после поездки."
    )


def tour_card(tour: dict[str, Any], index: int) -> str:
    return (
        f"<b>{index}. {html.escape(str(tour.get('name', 'Тур')))}</b>\n"
        f"Направление: {html.escape(str(tour.get('direction') or 'уточняется'))}\n"
        f"Стоимость: {money(tour.get('price'))}\n"
        f"{html.escape(str(tour.get('description') or ''))}"
    )


def group_card(group: dict[str, Any]) -> str:
    members = group.get("members") or []
    lines = [
        f"<b>Группа «{html.escape(str(group.get('groupName')))}»</b>",
        f"Тур: {html.escape(str(group.get('tourName') or 'не назначен'))}",
        f"Участников: {group.get('participants', len(members))}",
        "",
    ]
    for member in members:
        lines.append(f"• {html.escape(str(member.get('fio')))}")
    return "\n".join(lines)


def tour_card_details(tour: dict[str, Any]) -> str:
    lines = [
        f"<b>{html.escape(str(tour.get('tourName')))}</b>",
        html.escape(str(tour.get("description") or "")),
        "",
        f"Прогресс: {tour.get('progressPercent', 0)}%",
    ]
    next_event = tour.get("nextEvent")
    if next_event:
        lines.append(
            f"Следующее: {html.escape(str(next_event.get('eventName')))} "
            f"({str(next_event.get('eventDate', ''))[:16].replace('T', ' ')})"
        )
    lines.append("")
    for event in tour.get("events") or []:
        emoji = COLOR_EMOJI.get(str(event.get("colorStatus")), "⚪")
        when = str(event.get("eventDate") or "")[:16].replace("T", " ")
        lines.append(f"{emoji} {html.escape(str(event.get('eventName')))} — {when} · {event.get('statusLabel')}")
    return "\n".join(lines)


def registration_success(email: str, password: str) -> str:
    return (
        "<b>Регистрация завершена</b>\n\n"
        f"Логин: <code>{html.escape(email)}</code>\n"
        f"Пароль: <code>{html.escape(password)}</code>\n\n"
        "Пароль показан один раз — сохраните его и смените после входа в веб-кабинет."
    )


def guide_contact(contact: dict[str, Any]) -> str:
    phone = contact.get("guidePhone") or "телефон не указан"
    telegram = contact.get("guideSocialId")
    lines = [
        f"<b>Ваш гид: {html.escape(str(contact.get('guideFio')))}</b>",
        f"Телефон: {html.escape(str(phone))}",
    ]
    if telegram:
        lines.append(f'Telegram: <a href="tg://user?id={html.escape(str(telegram))}">написать</a>')
    return "\n".join(lines)
```


---

## Тесты бота — API

`telegram-bot/tests/test_api_client.py`

```python
import asyncio
import json

import httpx
import pytest

from app.api_client import BackendClient, BackendError


def run(coro):
    return asyncio.run(coro)


def make_client(handler):
    return BackendClient("http://backend:8080", transport=httpx.MockTransport(handler))


def test_contract_check_success():
    def handler(request: httpx.Request) -> httpx.Response:
        assert request.url.path == "/api/auth/tourist/contract-check"
        body = json.loads(request.content)
        assert body["contractNumber"] == "CN-2026-001"
        return httpx.Response(200, json={"found": True, "members": [{"touristId": "t1", "fio": "Мария"}]})

    client = make_client(handler)
    result = run(client.contract_check("CN-2026-001"))
    assert result["found"] is True
    assert result["members"][0]["fio"] == "Мария"
    run(client.close())


def test_login_and_link_social_use_token():
    seen = {}

    def handler(request: httpx.Request) -> httpx.Response:
        if request.url.path.endswith("/login"):
            return httpx.Response(200, json={
                "authenticated": True, "userId": "u1", "fio": "Мария", "role": "TOURIST", "token": "jwt-token",
            })
        seen["auth"] = request.headers.get("Authorization")
        assert json.loads(request.content)["socialId"] == "777"
        return httpx.Response(204)

    client = make_client(handler)
    login = run(client.tourist_login("CN-2026-001", "t1"))
    assert login["token"] == "jwt-token"
    run(client.link_social(login["token"], 777))
    assert seen["auth"] == "Bearer jwt-token"
    run(client.close())


def test_backend_error_message_is_surfaced():
    def handler(request: httpx.Request) -> httpx.Response:
        return httpx.Response(400, json={"message": "Оценка должна быть от 1 до 5"})

    client = make_client(handler)
    with pytest.raises(BackendError) as error:
        run(client.send_feedback("token", "tour-1", 9, "плохо"))
    assert "Оценка должна быть от 1 до 5" in error.value.message
    assert error.value.status == 400
    run(client.close())


def test_register_manager_posts_public_payload():
    def handler(request: httpx.Request) -> httpx.Response:
        assert request.url.path == "/api/managers/register"
        body = json.loads(request.content)
        assert body == {"fio": "Павел Смирнов", "email": "pavel@example.com"}
        return httpx.Response(201, json={
            "success": True, "message": "Менеджер зарегистрирован", "password": "StrongPass1234!",
        })

    client = make_client(handler)
    result = run(client.register_manager("Павел Смирнов", "pavel@example.com"))
    assert result["success"] is True
    assert result["password"] == "StrongPass1234!"
    run(client.close())


def test_network_error_is_wrapped():
    def handler(request: httpx.Request) -> httpx.Response:
        raise httpx.ConnectError("no route", request=request)

    client = make_client(handler)
    with pytest.raises(BackendError) as error:
        run(client.public_tours())
    assert "недоступен" in error.value.message
    run(client.close())


def test_group_and_tour_shapes():
    def handler(request: httpx.Request) -> httpx.Response:
        if request.url.path.endswith("/group"):
            return httpx.Response(200, json={"groupId": "g1", "groupName": "Кедр", "participants": 2, "members": []})
        return httpx.Response(200, json={
            "tourId": "t1", "tourName": "Алтай", "events": [], "progressPercent": 0, "nextEvent": None,
        })

    client = make_client(handler)
    group = run(client.my_group("token"))
    tour = run(client.my_tour("token"))
    assert group["groupName"] == "Кедр"
    assert tour["tourName"] == "Алтай"
    run(client.close())
```


---

## Тесты бота — тексты

`telegram-bot/tests/test_texts.py`

```python
from app import texts


def test_group_card_lists_members_and_escapes_html():
    card = texts.group_card(
        {
            "groupName": "Кедр & Co",
            "tourName": "Алтай",
            "participants": 2,
            "members": [{"fio": "<Мария>"}, {"fio": "Алексей"}],
        }
    )
    assert "Кедр &amp; Co" in card
    assert "&lt;Мария&gt;" in card
    assert "Участников: 2" in card


def test_tour_details_use_status_emoji():
    card = texts.tour_card_details(
        {
            "tourName": "Алтай",
            "description": "Горы",
            "progressPercent": 50,
            "nextEvent": {"eventName": "Треккинг", "eventDate": "2026-05-01T09:00:00Z"},
            "events": [
                {"eventName": "Завтрак", "eventDate": "2026-05-01T08:00:00Z", "statusLabel": "В плане",
                 "colorStatus": "green"},
                {"eventName": "Треккинг", "eventDate": "2026-05-01T09:00:00Z", "statusLabel": "Пройдено",
                 "colorStatus": "blue"},
            ],
        }
    )
    assert "🟢 Завтрак" in card
    assert "🔵 Треккинг" in card
    assert "Прогресс: 50%" in card


def test_price_formatting():
    assert "78 000 ₽" in texts.money(78000)
    assert texts.money(None) == "цена по запросу"


def test_registration_success_escapes_and_shows_password_once():
    text = texts.registration_success("user+tag@example.com", "P&ss<word>1234")
    assert "user+tag@example.com" in text
    assert "P&amp;ss&lt;word&gt;1234" in text
    assert "смените после входа" in text


def test_guide_contact_includes_phone_and_link():
    text = texts.guide_contact({"guideFio": "Игорь", "guidePhone": "900", "guideSocialId": "42"})
    assert "Игорь" in text
    assert "900" in text
    assert "tg://user?id=42" in text
```


---

## Тесты бота — меню/валидация

`telegram-bot/tests/test_handlers.py`

```python
from app import handlers
from app.keyboards import start_menu


def test_start_menu_contains_manager_registration_button():
    keyboard = start_menu()
    labels = [button.text for row in keyboard.inline_keyboard for button in row]
    assert "🔑 Авторизация" in labels
    assert "🗺 Посмотреть туры" in labels
    assert "🧑‍💼 Хочу стать менеджером" in labels


def test_registration_email_regex():
    assert handlers.EMAIL_RE.match("manager@example.com")
    assert handlers.EMAIL_RE.match("a.b+tag@sub.example.ru")
    assert not handlers.EMAIL_RE.match("manager@example")
    assert not handlers.EMAIL_RE.match("manager example.com")
    assert not handlers.EMAIL_RE.match("manager@example .com")
```
