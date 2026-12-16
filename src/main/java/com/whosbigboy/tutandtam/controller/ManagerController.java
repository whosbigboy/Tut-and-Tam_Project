package com.whosbigboy.tutandtam.controller;

import com.whosbigboy.tutandtam.dto.ManagerDtos;
import com.whosbigboy.tutandtam.service.DashboardService;
import com.whosbigboy.tutandtam.service.ManagerService;
import com.whosbigboy.tutandtam.service.NotificationGateway;
import com.whosbigboy.tutandtam.service.ReportService;
import com.whosbigboy.tutandtam.service.SupportService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/manager")
@PreAuthorize("hasRole('MANAGER')")
public class ManagerController {

    private static final MediaType XLSX =
            MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
    private static final MediaType DOCX =
            MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.wordprocessingml.document");

    private final ManagerService managerService;
    private final DashboardService dashboardService;
    private final ReportService reportService;
    private final SupportService supportService;
    private final NotificationGateway notificationGateway;

    public ManagerController(ManagerService managerService,
                             DashboardService dashboardService,
                             ReportService reportService,
                             SupportService supportService,
                             NotificationGateway notificationGateway) {
        this.managerService = managerService;
        this.dashboardService = dashboardService;
        this.reportService = reportService;
        this.supportService = supportService;
        this.notificationGateway = notificationGateway;
    }

    @PostMapping("/diagnostics/mail-test")
    @io.swagger.v3.oas.annotations.Operation(
            summary = "Отправить тестовое письмо (только менеджер) для диагностики почтового сервиса")
    public ManagerDtos.MailTestResponse mailTest(@Valid @RequestBody ManagerDtos.MailTestRequest request) {
        String to = request.to().trim();
        NotificationGateway.Delivery delivery = notificationGateway.sendAndReport(
                new NotificationGateway.Notification(
                        "MAIL_TEST",
                        "Тестовое письмо от «Тут-И-Там». Если вы его видите — почтовый сервис настроен.",
                        List.of(),
                        List.of(to),
                        "Проверка почтового сервиса «Тут-И-Там»"));
        return new ManagerDtos.MailTestResponse(delivery.accepted(), delivery.telegram(), delivery.emails());
    }

    @GetMapping("/dashboard")
    public ManagerDtos.DashboardResponse dashboard() {
        return dashboardService.dashboard();
    }

    @GetMapping("/profile")
    public ManagerDtos.ManagerProfileResponse profile(Authentication authentication) {
        return managerService.profile(authentication.getName());
    }

    @PatchMapping("/profile")
    public ManagerDtos.ManagerProfileResponse updateProfile(@Valid @RequestBody ManagerDtos.UpdateProfileRequest request,
                                                            Authentication authentication) {
        return managerService.updateProfile(authentication.getName(), request.fio());
    }

    @GetMapping("/groups/current")
    public List<ManagerDtos.CurrentGroupResponse> currentGroups() {
        return managerService.currentGroups();
    }

    @GetMapping("/tours/{tourId}/timeline")
    public ManagerDtos.TimelineResponse timeline(@PathVariable String tourId) {
        return managerService.timeline(tourId);
    }

    @GetMapping("/reports/tour/{tourId}")
    public ResponseEntity<byte[]> tourReport(
            @PathVariable String tourId,
            @RequestParam(defaultValue = "xlsx") String format,
            @RequestParam(defaultValue = "true") boolean ai
    ) {
        byte[] body = reportService.tourReport(tourId, format, ai);
        boolean docx = "docx".equalsIgnoreCase(format);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"tour-report-" + tourId
                        + (docx ? ".docx\"" : ".xlsx\""))
                .contentType(docx ? DOCX : XLSX)
                .body(body);
    }

    @GetMapping("/reports/period")
    public ResponseEntity<byte[]> periodReport(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam List<String> tourIds,
            @RequestParam(defaultValue = "xlsx") String format,
            @RequestParam(defaultValue = "false") boolean ai
    ) {
        byte[] body = reportService.periodReport(from, to, tourIds, format, ai);
        boolean docx = "docx".equalsIgnoreCase(format);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"period-report" + (docx ? ".docx\"" : ".xlsx\""))
                .contentType(docx ? DOCX : XLSX)
                .body(body);
    }

    @GetMapping("/support-tickets")
    public ManagerDtos.PageResponse<ManagerDtos.SupportTicketResponse> supportTickets(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String tourId,
            @RequestParam(required = false) String groupId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant dateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant dateTo,
            @RequestParam(defaultValue = "createdAt,desc") String sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return supportService.list(status, tourId, groupId, dateFrom, dateTo, sort, page, size);
    }

    @PatchMapping("/support-tickets/{id}/resolve")
    public ManagerDtos.SupportTicketResponse resolve(@PathVariable String id) {
        return supportService.resolve(id);
    }
}
