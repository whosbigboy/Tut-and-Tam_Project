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
    private final ContractAttemptLimiter attemptLimiter;

    public AuthService(ContractRepository contractRepository,
                       MemberListRepository memberListRepository,
                       TouristRepository touristRepository,
                       GuideRepository guideRepository,
                       ManagerRepository managerRepository,
                       PasswordEncoder passwordEncoder,
                       TourRepository tourRepository,
                       JwtService jwtService,
                       ContractAttemptLimiter attemptLimiter) {
        this.contractRepository = contractRepository;
        this.memberListRepository = memberListRepository;
        this.touristRepository = touristRepository;
        this.guideRepository = guideRepository;
        this.managerRepository = managerRepository;
        this.passwordEncoder = passwordEncoder;
        this.tourRepository = tourRepository;
        this.jwtService = jwtService;
        this.attemptLimiter = attemptLimiter;
    }

    public AuthDtos.ContractAuthResponse checkContract(String contractNumber) {
        return checkContract(contractNumber, null, null);
    }

    public AuthDtos.ContractAuthResponse checkContract(String contractNumber, Long tgId) {
        return checkContract(contractNumber, tgId, null);
    }

    public AuthDtos.ContractAuthResponse checkContract(String contractNumber, Long tgId, String username) {
        if (tgId != null && attemptLimiter.isBlocked(tgId)) {
            throw new com.whosbigboy.tutandtam.exception.RateLimitException(
                    "Слишком много попыток ввода номера. Попробуйте через 10 минут.");
        }
        String normalized = ContractNumbers.normalize(contractNumber);
        var found = normalized.isEmpty() ? java.util.Optional.<Contract>empty()
                : contractRepository.findByNumber(normalized);
        if (found.isEmpty()) {
            if (tgId != null) {
                attemptLimiter.recordFailure(tgId);
            }
            return new AuthDtos.ContractAuthResponse(false, Collections.emptyList(), null, null);
        }
        if (tgId != null) {
            attemptLimiter.reset(tgId);
        }
        return buildContractResponse(found.get(), tgId, username);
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

    /** Завершает сессию: отзывает JWT, чтобы он перестал действовать до истечения срока. */
    public void logout(String authorization) {
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            return;
        }
        String token = authorization.substring(7).trim();
        if (!token.isEmpty()) {
            jwtService.revoke(token);
        }
    }

    public AuthDtos.LoginResponse authenticateTourist(AuthDtos.TouristLoginRequest request) {
        Contract contract = contractRepository.findByNumber(ContractNumbers.normalize(request.contractNumber()))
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

    private AuthDtos.ContractAuthResponse buildContractResponse(Contract contract, Long tgId, String username) {
        List<String> ids = memberListRepository.findByContractId(contract.getId()).stream()
                .map(MemberList::getTouristId)
                .distinct()
                .limit(8)
                .toList();
        Map<String, Tourist> touristsById = touristRepository.findByIdIn(ids).stream()
                .collect(Collectors.toMap(Tourist::getId, Function.identity()));
        List<Tourist> ordered = ids.stream()
                .map(touristsById::get)
                .filter(java.util.Objects::nonNull)
                .toList();
        List<AuthDtos.TouristIdentity> identities = ordered.stream()
                .map(tourist -> new AuthDtos.TouristIdentity(tourist.getId(), tourist.getFio()))
                .toList();

        // Имя в боте больше не выбирается вручную: сопоставляем Telegram-аккаунт с анкетой
        // туриста по username из заявки, затем по уже привязанному chat id, а для договора
        // из одного туриста — однозначно с ним.
        String normalizedUsername = TelegramUsernames.normalize(username);
        Tourist matched = null;
        if (!normalizedUsername.isEmpty()) {
            matched = ordered.stream()
                    .filter(tourist -> normalizedUsername.equals(
                            TelegramUsernames.normalize(tourist.getTgUsername())))
                    .findFirst()
                    .orElse(null);
        }
        if (matched == null && tgId != null) {
            matched = ordered.stream()
                    .filter(tourist -> tgId.equals(tourist.getTgId()))
                    .findFirst()
                    .orElse(null);
        }
        if (matched == null && ordered.size() == 1) {
            matched = ordered.get(0);
        }
        return new AuthDtos.ContractAuthResponse(
                true,
                identities,
                matched == null ? null : matched.getId(),
                matched == null ? null : matched.getFio());
    }
}
