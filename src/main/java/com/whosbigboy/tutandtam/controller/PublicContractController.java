package com.whosbigboy.tutandtam.controller;

import com.whosbigboy.tutandtam.dto.ContractDtos;
import com.whosbigboy.tutandtam.dto.DictionaryDtos;
import com.whosbigboy.tutandtam.service.ContractService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Публичный каталог и оформление заявки без авторизации. */
@RestController
@RequestMapping("/api/public")
@Tag(name = "Публичный каталог и заявки", description = "Каталог туров, договор-заявка и заглушка оплаты")
public class PublicContractController {

    private final ContractService contractService;

    public PublicContractController(ContractService contractService) {
        this.contractService = contractService;
    }

    @GetMapping("/dictionaries")
    @Operation(summary = "Публичные справочники для формы заявки (уровень здоровья и т. п.)")
    public DictionaryDtos.PublicDictionariesResponse dictionaries() {
        return DictionaryDtos.publicDictionaries();
    }

    @GetMapping("/tours")
    @Operation(summary = "Активные туры с ценами и свободными местами")
    public List<ContractDtos.PublicTourResponse> tours() {
        return contractService.publicTours();
    }

    @GetMapping("/tours/{id}")
    @Operation(summary = "Карточка тура с программой")
    public ContractDtos.PublicTourResponse tour(@PathVariable String id) {
        return contractService.publicTour(id);
    }

    @GetMapping("/tours/{id}/groups")
    @Operation(summary = "Ближайшие группы тура со свободными местами")
    public List<ContractDtos.PublicGroupResponse> groups(@PathVariable String id,
                                                          @org.springframework.web.bind.annotation.RequestParam(defaultValue = "3") int limit) {
        return contractService.nearestGroups(id, limit);
    }

    @GetMapping("/tours/{id}/guides")
    @Operation(summary = "Гиды и их занятость на выбранные даты")
    public List<ContractDtos.PublicGuideResponse> guides(
            @PathVariable String id,
            @org.springframework.web.bind.annotation.RequestParam @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE)
            java.time.LocalDate startDate) {
        return contractService.publicGuides(id, startDate);
    }

    @PostMapping("/contracts")
    @Operation(summary = "Создать договор-заявку",
            description = "Принимает анкету на каждого туриста (до 8): ФИО, телефон в формате РФ, "
                    + "дату рождения, уровень здоровья, необязательные email и Telegram username. "
                    + "Нужен минимум один совершеннолетний на дату начала тура и username хотя бы у одного "
                    + "туриста. Ошибки возвращаются по ключам tourists[i].<поле>; цена, номер и участники "
                    + "создаются в одной транзакции на сервере.")
    public ResponseEntity<ContractDtos.ContractResponse> create(
            @Valid @RequestBody ContractDtos.CreateContractRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(contractService.create(request));
    }

    @GetMapping("/contracts/{id}")
    @Operation(summary = "Получить договор по идентификатору")
    public ContractDtos.ContractResponse contract(@PathVariable String id) {
        return contractService.get(id);
    }

    @PostMapping("/contracts/{id}/pay")
    @Operation(summary = "Оплатить договор (заглушка платёжного шлюза)")
    public ContractDtos.ContractResponse pay(@PathVariable String id) {
        return contractService.pay(id);
    }
}
