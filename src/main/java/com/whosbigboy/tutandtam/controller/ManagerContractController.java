package com.whosbigboy.tutandtam.controller;

import com.whosbigboy.tutandtam.dto.ContractDtos;
import com.whosbigboy.tutandtam.dto.ManagerDtos;
import com.whosbigboy.tutandtam.service.ContractService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Администрирование договоров-заявок менеджером. */
@RestController
@RequestMapping("/api/manager/contracts")
public class ManagerContractController {

    private final ContractService contractService;

    public ManagerContractController(ContractService contractService) {
        this.contractService = contractService;
    }

    @GetMapping
    public ManagerDtos.PageResponse<ContractDtos.ContractResponse> list(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String tourId,
            @RequestParam(required = false) @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE_TIME) java.time.Instant dateFrom,
            @RequestParam(required = false) @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE_TIME) java.time.Instant dateTo,
            @RequestParam(defaultValue = "createdAt,desc") String sort,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw new com.whosbigboy.tutandtam.exception.BadRequestException("Некорректные параметры пагинации");
        }
        return contractService.contracts(status, tourId, dateFrom, dateTo, sort, page, size);
    }

    @GetMapping("/{id}")
    public ContractDtos.ContractResponse get(@PathVariable String id) {
        return contractService.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ContractDtos.ContractResponse create(@Valid @RequestBody ContractDtos.CreateManagerContractRequest request) {
        return contractService.createByManager(request);
    }

    @PatchMapping("/{id}/status")
    public ContractDtos.ContractResponse updateStatus(@PathVariable String id,
                                                      @Valid @RequestBody ContractDtos.UpdateContractStatusRequest request) {
        return contractService.updateStatus(id, request.status());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id) {
        contractService.delete(id);
    }

    @PostMapping("/{id}/notify")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void resendNotification(@PathVariable String id) {
        contractService.resendNotification(id);
    }
}
