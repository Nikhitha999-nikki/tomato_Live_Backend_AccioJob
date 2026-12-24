package com.tomatolive.api;

import com.tomatolive.dto.LoginRequest;
import com.tomatolive.dto.LoginResponse;
import com.tomatolive.repository.ActorRepository;
import com.tomatolive.security.JwtService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final ActorRepository actorRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthController(ActorRepository actorRepository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.actorRepository = actorRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequest request) {
        var actor = actorRepository.findById(request.id())
                .orElse(null);
        if (actor == null) {
            return ResponseEntity.status(401).body(java.util.Map.of(
                    "error", java.util.Map.of("code", "UNAUTHORIZED", "message", "Invalid credentials")));
        }
        if (!passwordEncoder.matches(request.password(), actor.getPasswordHash())) {
            return ResponseEntity.status(401).body(java.util.Map.of(
                    "error", java.util.Map.of("code", "UNAUTHORIZED", "message", "Invalid credentials")));
        }
        return ResponseEntity.ok(new LoginResponse(
                actor.getId(), actor.getRole().name(), jwtService.createToken(actor)));
    }
}
