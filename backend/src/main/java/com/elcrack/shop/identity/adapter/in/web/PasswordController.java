package com.elcrack.shop.identity.adapter.in.web;

import com.elcrack.shop.identity.application.port.in.RecoverPasswordUseCase;
import com.elcrack.shop.identity.domain.Email;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Recuperación de contraseña")
@RestController
@RequestMapping(AuthController.PATH + "/password")
class PasswordController {

    record ForgotRequest(@NotBlank @Size(max = 254) String email) {
    }

    record ResetRequest(@NotBlank @Size(max = 100) String token, @NotBlank @Size(max = 128) String password) {
    }

    private final RecoverPasswordUseCase recovery;
    private final TaskExecutor executor;

    PasswordController(RecoverPasswordUseCase recovery,
                       @Qualifier("applicationTaskExecutor") TaskExecutor executor) {
        this.recovery = recovery;
        this.executor = executor;
    }

    @Operation(summary = "Pide un enlace de recuperación", description = "Responde igual exista o no la cuenta")
    @PostMapping("/forgot")
    @ResponseStatus(HttpStatus.ACCEPTED)
    void forgot(@Valid @RequestBody ForgotRequest request) {
        Email email = new Email(request.email());
        // En segundo plano: el tiempo de respuesta tampoco revela si la cuenta existe.
        executor.execute(() -> recovery.requestReset(email));
    }

    @Operation(summary = "Cambia la contraseña con el enlace y cierra todas las sesiones")
    @PostMapping("/reset")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void reset(@Valid @RequestBody ResetRequest request) {
        recovery.resetPassword(request.token(), request.password());
    }
}
