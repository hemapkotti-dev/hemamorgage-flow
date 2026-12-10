package com.hemamorgage.ingestion.controller;

import com.hemamorgage.ingestion.model.LoanModels.AuthTokenResponse;
import com.hemamorgage.ingestion.model.LoanModels.LoginRequest;
import com.hemamorgage.ingestion.security.JwtService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final JwtService jwtService;

    public AuthController(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @PostMapping("/login")
    public ResponseEntity<AuthTokenResponse> login(@Valid @RequestBody LoginRequest request) {
        // Local demo credential check; replace with IdP/user-store lookup in production
        if (!"loanofficer".equals(request.username()) || !"Mortgage@2026".equals(request.password())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        String token = jwtService.generateToken(request.username(), List.of("LOAN_OFFICER"));
        return ResponseEntity.ok(new AuthTokenResponse(token, "Bearer", jwtService.getExpirationSeconds()));
    }
}