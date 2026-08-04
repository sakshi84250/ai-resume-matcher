package com.portfolio.resumematch.controller;

import com.portfolio.resumematch.dto.AuthDtos.AuthResponse;
import com.portfolio.resumematch.dto.AuthDtos.LoginRequest;
import com.portfolio.resumematch.dto.AuthDtos.RegisterRequest;
import com.portfolio.resumematch.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }
}
