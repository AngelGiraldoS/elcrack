package com.elcrack.shop.identity.adapter.in.web;

import com.elcrack.shop.identity.application.port.in.ManageMfaUseCase;
import com.elcrack.shop.identity.application.port.in.ManageMfaUseCase.Enrollment;
import com.elcrack.shop.identity.application.port.in.ManageMfaUseCase.Status;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Segundo factor")
@RestController
@RequestMapping(AuthController.PATH + "/mfa")
class MfaController {

    record SetupRequest(@NotBlank @Size(max = 128) String password) {
    }

    record ConfirmRequest(@NotBlank @Size(max = 40) String code) {
    }

    record DisableRequest(@NotBlank @Size(max = 128) String password, @NotBlank @Size(max = 40) String code) {
    }

    record RecoveryCodesResponse(List<String> recoveryCodes) {
    }

    private final ManageMfaUseCase mfa;

    MfaController(ManageMfaUseCase mfa) {
        this.mfa = mfa;
    }

    @Operation(summary = "Estado del segundo factor")
    @GetMapping
    Status status(@AuthenticationPrincipal Jwt jwt) {
        return mfa.status(userId(jwt));
    }

    @Operation(summary = "Genera el secreto; no protege la cuenta hasta confirmarlo")
    @PostMapping("/setup")
    Enrollment setup(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody SetupRequest request) {
        return mfa.startEnrollment(userId(jwt), request.password());
    }

    @Operation(summary = "Activa el segundo factor y entrega los códigos de respaldo una única vez")
    @PostMapping("/confirm")
    RecoveryCodesResponse confirm(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ConfirmRequest request) {
        return new RecoveryCodesResponse(mfa.confirmEnrollment(userId(jwt), request.code()));
    }

    @Operation(summary = "Desactiva el segundo factor")
    @PostMapping("/disable")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void disable(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody DisableRequest request) {
        mfa.disable(userId(jwt), request.password(), request.code());
    }

    private static UUID userId(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}
