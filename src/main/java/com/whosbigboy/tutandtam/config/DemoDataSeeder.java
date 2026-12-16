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
    private static final ZoneId ZONE = ZoneId.of("Europe/Samara");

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
                at(0, 14, 0), at(5, 14, 0), 10, true,
                "Россия", "Europe/Moscow",
                "https://images.unsplash.com/photo-1470770841072-f978cf4d019e?auto=format&fit=crop&w=1200&q=70");
        Tour altai = tour("00000000-0000-0000-0000-000000000101", "Алтай: тропа к Белухе",
                "Двенадцать дней в горах Алтая: перевалы, кедровые леса и ночёвки у костра.",
                "Горный Алтай", new BigDecimal("78000.00"),
                at(0, 14, 0), at(11, 14, 0), 10, true,
                "Россия", "Asia/Barnaul",
                "https://images.unsplash.com/photo-1464822759023-fed622ff2c3b?auto=format&fit=crop&w=1200&q=70");
        Tour dagestan = tour("00000000-0000-0000-0000-000000000103", "Дагестан: дорога орлов",
                "Сулакский каньон, древний Дербент и солёное озеро Баскунчак.",
                "Дагестан", new BigDecimal("62000.00"),
                at(0, 14, 0), at(6, 14, 0), 10, true,
                "Россия", "Europe/Moscow",
                "https://images.unsplash.com/photo-1500534314209-a25ddb2bd429?auto=format&fit=crop&w=1200&q=70");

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
        // Один и тот же шаблон «Завтрак в лагере» используется в туре второй раз с другим временем.
        journal("00000000-0000-0000-0000-000000000610", altai, camp, 0, at(-3, 8, 0));
        journal("00000000-0000-0000-0000-000000000607", karelia, kivach, 1, kivach.getDatetime());
        journal("00000000-0000-0000-0000-000000000608", dagestan, canyon, 0, canyon.getDatetime());
        journal("00000000-0000-0000-0000-000000000609", altai, pickup, 0, pickup.getDatetime());

        Tourist maria = tourist("00000000-0000-0000-0000-000000000401", "Иванова Мария Сергеевна",
                "m.ivanova@example.com", "79001112233", date(1988, 5, 14), at(-150, 12, 0));
        Tourist alexey = tourist("00000000-0000-0000-0000-000000000402", "Петров Алексей Иванович",
                "a.petrov@example.com", "79002223344", date(1979, 9, 3), at(-120, 12, 0));
        Tourist olga = tourist("00000000-0000-0000-0000-000000000403", "Сидорова Ольга Павловна",
                "o.sidorova@example.com", "79003334455", date(1992, 2, 27), at(-90, 12, 0));
        Tourist dmitry = tourist("00000000-0000-0000-0000-000000000404", "Кузнецов Дмитрий Олегович",
                "d.kuznetsov@example.com", "79004445566", date(1985, 11, 19), at(-30, 12, 0));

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
                      Instant start, Instant finish, int capacity, boolean active,
                      String country, String timezone, String imageUrl) {
        Tour tour = tourRepository.findById(id).orElseGet(Tour::new);
        tour.setId(id);
        tour.setName(name);
        tour.setDescription(description);
        tour.setDirection(direction);
        tour.setCountry(country);
        tour.setTimezone(timezone);
        tour.setImageUrl(imageUrl);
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
        contract.setNumber(number);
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
