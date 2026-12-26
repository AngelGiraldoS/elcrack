package com.elcrack.shop.identity.adapter.in.web;

import com.elcrack.shop.identity.adapter.out.security.SecurityProperties;
import com.elcrack.shop.identity.application.port.in.GetProfileUseCase;
import com.elcrack.shop.identity.application.port.in.RegisterUserUseCase;
import com.elcrack.shop.identity.application.port.in.SessionUseCase;
import com.elcrack.shop.identity.application.port.in.SessionUseCase.Login;
import com.elcrack.shop.identity.application.port.in.SessionUseCase.Session;
import com.elcrack.shop.identity.domain.User;
import com.elcrack.shop.shared.domain.DomainException;
import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Duration;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Autenticación")
@RestController
@RequestMapping(AuthController.PATH)
class AuthController {

    static final String PATH = "/api/v1/auth";
    static final String REFRESH_COOKIE = "refresh_token";

    // Los máximos acotan el costo de Argon2id frente a entradas gigantes.
    record RegisterRequest(@NotBlank @Size(max = 254) String email,
                           @NotBlank @Size(min = 2, max = 100) String fullName,
                           @NotBlank @Size(max = 128) String password) {
    }

    record LoginRequest(@NotBlank @Size(max = 254) String email, @NotBlank @Size(max = 128) String password) {
    }

    record UserResponse(UUID id, String email, String fullName, String role) {
        static UserResponse from(User user) {
            return new UserResponse(user.id(), user.email().value(), user.fullName(), user.role().name());
        }
    }

    record SessionResponse(String accessToken, long expiresInSeconds, UserResponse user) {
        static SessionResponse from(Session session) {
            return new SessionResponse(session.accessToken(), session.accessTokenTtl().toSeconds(),
                    UserResponse.from(session.user()));
        }
    }

    record MfaLoginRequest(@NotBlank @Size(max = 100) String mfaToken, @NotBlank @Size(max = 40) String code) {
    }

    /** Lleva la sesión o, si falta el segundo factor, solo {@code mfaToken}. */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    record LoginResponse(String accessToken, Long expiresInSeconds, UserResponse user, String mfaToken) {
    }

    private final RegisterUserUseCase registration;
    private final SessionUseCase sessions;
    private final GetProfileUseCase profiles;
    private final boolean cookieSecure;

    AuthController(RegisterUserUseCase registration, SessionUseCase sessions, GetProfileUseCase profiles,
                   SecurityProperties properties) {
        this.registration = registration;
        this.sessions = sessions;
        this.profiles = profiles;
        this.cookieSecure = properties.cookieSecure();
    }

    @Operation(summary = "Registra un cliente")
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    UserResponse register(@Valid @RequestBody RegisterRequest request) {
        return UserResponse.from(registration.register(
                new RegisterUserUseCase.Command(request.email(), request.fullName(), request.password())));
    }

    @Operation(summary = "Inicia sesión; el refresh token viaja en una cookie HttpOnly")
    @PostMapping("/login")
    ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        Login login = sessions.login(request.email(), request.password());
        if (login.session() == null) {
            return ResponseEntity.ok(new LoginResponse(null, null, null, login.mfaToken()));
        }
        SessionResponse session = SessionResponse.from(login.session());
        return withCookie(login.session(),
                new LoginResponse(session.accessToken(), session.expiresInSeconds(), session.user(), null));
    }

    @Operation(summary = "Completa el ingreso con un código de la aplicación o uno de respaldo")
    @PostMapping("/login/mfa")
    ResponseEntity<SessionResponse> completeLogin(@Valid @RequestBody MfaLoginRequest request) {
        return withCookie(sessions.completeLogin(request.mfaToken(), request.code()));
    }

    @Operation(summary = "Entrega la cookie CSRF que exigen refresh y logout")
    @GetMapping("/csrf")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void csrf(CsrfToken token) {
        token.getToken(); // el token es diferido: leerlo escribe la cookie
    }

    @Operation(summary = "Rota la sesión", description = "Requiere la cookie de sesión y el encabezado X-XSRF-TOKEN")
    @PostMapping("/refresh")
    ResponseEntity<SessionResponse> refresh(
            @CookieValue(name = REFRESH_COOKIE, required = false) String refreshToken) {
        if (refreshToken == null) {
            throw DomainException.unauthenticated("NO_SESSION", "No hay una sesión activa");
        }
        return withCookie(sessions.refresh(refreshToken));
    }

    @Operation(summary = "Cierra la sesión y revoca sus tokens", description = "Requiere X-XSRF-TOKEN")
    @PostMapping("/logout")
    ResponseEntity<Void> logout(@CookieValue(name = REFRESH_COOKIE, required = false) String refreshToken) {
        if (refreshToken != null) {
            sessions.logout(refreshToken);
        }
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cookie("", Duration.ZERO)).build();
    }

    @Operation(summary = "Perfil del usuario autenticado")
    @GetMapping("/me")
    UserResponse me(@AuthenticationPrincipal Jwt jwt) {
        return UserResponse.from(profiles.profile(UUID.fromString(jwt.getSubject())));
    }

    private ResponseEntity<SessionResponse> withCookie(Session session) {
        return withCookie(session, SessionResponse.from(session));
    }

    private <T> ResponseEntity<T> withCookie(Session session, T body) {
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie(session.refreshToken(), session.refreshTokenTtl())).body(body);
    }

    private String cookie(String value, Duration maxAge) {
        return ResponseCookie.from(REFRESH_COOKIE, value)
                .httpOnly(true).secure(cookieSecure).sameSite("Strict").path(PATH).maxAge(maxAge)
                .build().toString();
    }
}
