package com.zhaiyk.mangareader.controller;

import com.zhaiyk.mangareader.dto.JWTResponseDTO;
import com.zhaiyk.mangareader.dto.LoginRequestDTO;
import com.zhaiyk.mangareader.dto.UserCreationDTO;
import com.zhaiyk.mangareader.dto.UserResponseDTO;
import jakarta.validation.Valid;
import com.zhaiyk.mangareader.jwt.JWTService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import com.zhaiyk.mangareader.service.UserService;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Slf4j

public class AuthController {
    private final JWTService jwtService;
    private final AuthenticationManager authenticationManager;

    private final UserService userService;

    @PostMapping("/login")
    public ResponseEntity<JWTResponseDTO> login(
            @Valid @RequestBody LoginRequestDTO dto
    ){
        log.info("Login request received");
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(dto.username(), dto.password())
        );

        SecurityContextHolder.getContext().setAuthentication(authentication);

        String jwt = jwtService.generateToken(authentication);
        log.info("Login request successfully completed!");

        return ResponseEntity.ok(new JWTResponseDTO(jwt, dto.username()));
    }
    @PostMapping("/register")
    public ResponseEntity<UserResponseDTO> registerUser(@Valid @RequestBody UserCreationDTO dto) {
        System.out.println("BABABEBBEBEBUBU controller");
        UserResponseDTO userResponseDTO = userService.registerUser(dto);
        log.info("Registering User: {}", userResponseDTO);
        return ResponseEntity.ok(userResponseDTO);
    }
}
