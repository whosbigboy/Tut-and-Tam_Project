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
