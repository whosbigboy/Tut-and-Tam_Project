package com.whosbigboy.tutandtam.controller;

import com.whosbigboy.tutandtam.dto.ManagerDtos;
import com.whosbigboy.tutandtam.service.ManagerCrudService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/manager")
@PreAuthorize("hasRole('MANAGER')")
@Tag(name = "Управление турами", description = "CRUD туров, мероприятий и журнала программы")
public class ManagerCrudController {

    private final ManagerCrudService service;

    public ManagerCrudController(ManagerCrudService service) {
        this.service = service;
    }

    // ---------- Туристы ----------

    @GetMapping("/tourists")
    public ManagerDtos.PageResponse<ManagerDtos.TouristResponse> tourists(
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "fio,asc") String sort) {
        return service.tourists(q, page, size, sort);
    }

    @GetMapping("/tourists/{id}")
    public ManagerDtos.TouristResponse tourist(@PathVariable String id) {
        return service.tourist(id);
    }

    @PostMapping("/tourists")
    @ResponseStatus(HttpStatus.CREATED)
    public ManagerDtos.TouristResponse createTourist(@Valid @RequestBody ManagerDtos.TouristRequest request) {
        return service.createTourist(request);
    }

    @PutMapping("/tourists/{id}")
    public ManagerDtos.TouristResponse updateTourist(@PathVariable String id,
                                                     @Valid @RequestBody ManagerDtos.TouristRequest request) {
        return service.updateTourist(id, request);
    }

    @DeleteMapping("/tourists/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTourist(@PathVariable String id) {
        service.deleteTourist(id);
    }

    // ---------- Туры ----------

    @GetMapping("/tours")
    public ManagerDtos.PageResponse<ManagerDtos.TourResponse> tours(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Boolean active,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt,desc") String sort) {
        return service.tours(q, active, page, size, sort);
    }

    @GetMapping("/tours/{id}")
    public ManagerDtos.TourResponse tour(@PathVariable String id) {
        return service.tour(id);
    }

    @PostMapping("/tours")
    @ResponseStatus(HttpStatus.CREATED)
    public ManagerDtos.TourResponse createTour(@Valid @RequestBody ManagerDtos.TourRequest request) {
        return service.createTour(request);
    }

    @PutMapping("/tours/{id}")
    public ManagerDtos.TourResponse updateTour(@PathVariable String id,
                                               @Valid @RequestBody ManagerDtos.TourRequest request) {
        return service.updateTour(id, request);
    }

    @DeleteMapping("/tours/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTour(@PathVariable String id) {
        service.deleteTour(id);
    }

    // ---------- Группы ----------

    @GetMapping("/groups")
    public ManagerDtos.PageResponse<ManagerDtos.GroupResponse> groups(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String tourId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String guideId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant dateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant dateTo,
            @RequestParam(required = false) String seats,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "startDate,asc") String sort) {
        return service.groups(q, tourId, status, guideId, dateFrom, dateTo, seats, page, size, sort);
    }

    @GetMapping("/groups/{id}")
    public ManagerDtos.GroupResponse group(@PathVariable String id) {
        return service.group(id);
    }

    @PostMapping("/groups")
    @ResponseStatus(HttpStatus.CREATED)
    public ManagerDtos.GroupResponse createGroup(@Valid @RequestBody ManagerDtos.GroupRequest request) {
        return service.createGroup(request);
    }

    @PutMapping("/groups/{id}")
    public ManagerDtos.GroupResponse updateGroup(@PathVariable String id,
                                                 @Valid @RequestBody ManagerDtos.GroupRequest request) {
        return service.updateGroup(id, request);
    }

    @DeleteMapping("/groups/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteGroup(@PathVariable String id) {
        service.deleteGroup(id);
    }

    @GetMapping("/guides")
    public List<ManagerDtos.GuideOption> guides() {
        return service.guides();
    }

    // ---------- Участники группы ----------

    @GetMapping("/groups/{groupId}/members")
    public ManagerDtos.PageResponse<ManagerDtos.GroupMemberResponse> members(
            @PathVariable String groupId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return service.members(groupId, page, size);
    }

    @PostMapping("/groups/{groupId}/members")
    @ResponseStatus(HttpStatus.CREATED)
    public ManagerDtos.GroupMemberResponse addMember(@PathVariable String groupId,
                                                      @Valid @RequestBody ManagerDtos.GroupMemberRequest request) {
        return service.addMember(groupId, request);
    }

    @PutMapping("/groups/{groupId}/members/{memberId}")
    public ManagerDtos.GroupMemberResponse updateMember(
            @PathVariable String groupId, @PathVariable String memberId,
            @Valid @RequestBody ManagerDtos.GroupMemberRequest request) {
        return service.updateMember(groupId, memberId, request);
    }

    @DeleteMapping("/groups/{groupId}/members/{memberId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteMember(@PathVariable String groupId, @PathVariable String memberId) {
        service.deleteMember(groupId, memberId);
    }

    // ---------- Мероприятия ----------

    @GetMapping("/events")
    public ManagerDtos.PageResponse<ManagerDtos.EventResponse> events(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
            @RequestParam(required = false) Integer type,
            @RequestParam(required = false) Integer durationFrom,
            @RequestParam(required = false) Integer durationTo,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "datetime,asc") String sort) {
        return service.events(q, from, to, type, durationFrom, durationTo, page, size, sort);
    }

    @GetMapping("/events/{id}")
    public ManagerDtos.EventResponse event(@PathVariable String id) {
        return service.event(id);
    }

    @Operation(summary = "Создать шаблон мероприятия",
            description = "Название, тип и длительность по умолчанию. Конкретное время задаётся при добавлении в журнал.")
    @PostMapping("/events")
    @ResponseStatus(HttpStatus.CREATED)
    public ManagerDtos.EventResponse createEvent(@Valid @RequestBody ManagerDtos.EventRequest request) {
        return service.createEvent(request);
    }

    @PutMapping("/events/{id}")
    public ManagerDtos.EventResponse updateEvent(@PathVariable String id,
                                                 @Valid @RequestBody ManagerDtos.EventRequest request) {
        return service.updateEvent(id, request);
    }

    @DeleteMapping("/events/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteEvent(@PathVariable String id) {
        service.deleteEvent(id);
    }

    // ---------- Журнал программы групп ----------

    @GetMapping("/group-program")
    public ManagerDtos.PageResponse<ManagerDtos.GroupProgramEntry> groupProgramJournal(
            @RequestParam(required = false) String tourId,
            @RequestParam(required = false) String groupId,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant dateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant dateTo,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return service.groupProgramJournal(tourId, groupId, status, dateFrom, dateTo, page, size);
    }

    // ---------- Журнал ----------

    @GetMapping("/journal")
    public ManagerDtos.PageResponse<ManagerDtos.JournalResponse> journals(
            @RequestParam(required = false) String tourId,
            @RequestParam(required = false) Integer status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "startDate,asc") String sort) {
        return service.journals(tourId, status, page, size, sort);
    }

    @Operation(summary = "Добавить вхождение мероприятия в программу тура",
            description = "Одно и то же мероприятие-шаблон можно добавлять многократно, если отличается startDate. "
                    + "После сохранения участники активного/будущего тура получают одно уведомление.")
    @PostMapping("/journal")
    @ResponseStatus(HttpStatus.CREATED)
    public ManagerDtos.JournalResponse createJournal(@Valid @RequestBody ManagerDtos.JournalRequest request) {
        return service.createJournal(request);
    }

    @Operation(summary = "Изменить вхождение мероприятия",
            description = "Меняет время, статус или шаблон. Все изменения одного сохранения уходят одним сообщением.")
    @PutMapping("/journal/{id}")
    public ManagerDtos.JournalResponse updateJournal(@PathVariable String id,
                                                     @Valid @RequestBody ManagerDtos.JournalRequest request) {
        return service.updateJournal(id, request);
    }

    @Operation(summary = "Удалить вхождение мероприятия из программы")
    @DeleteMapping("/journal/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteJournal(@PathVariable String id) {
        service.deleteJournal(id);
    }

    // ---------- Шаблон программы тура ----------

    @GetMapping("/tours/{tourId}/program")
    public List<ManagerDtos.TemplateProgramResponse> templateProgram(@PathVariable String tourId) {
        return service.templateProgram(tourId);
    }

    @PostMapping("/tours/{tourId}/program")
    @ResponseStatus(HttpStatus.CREATED)
    public ManagerDtos.TemplateProgramResponse createTemplateProgramItem(
            @PathVariable String tourId,
            @Valid @RequestBody ManagerDtos.TemplateProgramRequest request) {
        return service.createTemplateProgramItem(tourId, request);
    }

    @PutMapping("/tours/{tourId}/program/{itemId}")
    public ManagerDtos.TemplateProgramResponse updateTemplateProgramItem(
            @PathVariable String tourId, @PathVariable String itemId,
            @Valid @RequestBody ManagerDtos.TemplateProgramRequest request) {
        return service.updateTemplateProgramItem(tourId, itemId, request);
    }

    @DeleteMapping("/tours/{tourId}/program/{itemId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTemplateProgramItem(@PathVariable String tourId, @PathVariable String itemId) {
        service.deleteTemplateProgramItem(tourId, itemId);
    }

    // ---------- Программа конкретной группы ----------

    @GetMapping("/groups/{groupId}/program")
    public List<ManagerDtos.GroupProgramResponse> groupProgram(@PathVariable String groupId) {
        return service.groupProgram(groupId);
    }

    @PutMapping("/groups/{groupId}/program/{itemId}")
    public ManagerDtos.GroupProgramResponse updateGroupProgramItem(
            @PathVariable String groupId, @PathVariable String itemId,
            @Valid @RequestBody ManagerDtos.GroupProgramUpdateRequest request) {
        return service.updateGroupProgramItem(groupId, itemId, request);
    }
}
