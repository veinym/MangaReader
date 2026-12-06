package com.zhaiyk.mangareader.controller;

import com.zhaiyk.mangareader.dto.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.*;
import com.zhaiyk.mangareader.service.UserService;

import java.util.List;

@RequiredArgsConstructor
@RequestMapping("/api/user")
@RestController
@Slf4j
public class UserController {
    private final UserService userService;

    @GetMapping("/{id}")
    public ResponseEntity<UserResponseDTO> getUser(@PathVariable Long id, Authentication auth) {
        UserResponseDTO userResponseDTO =  userService.getUser(id);
        requireOwnerOrAdmin(userResponseDTO, auth);
        log.info("Getting User with id: {}", id);
        return ResponseEntity.ok(userResponseDTO);
    }

    @GetMapping("/all")
    public ResponseEntity<List<UserResponseDTO>> getAllUsers() {
        List<UserResponseDTO> userResponseDTOList = userService.getAllUsers();
        log.info("Getting All Users");
        return ResponseEntity.ok(userResponseDTOList);
    }


    @DeleteMapping("/{id}/delete")
    public ResponseEntity<Void> deleteUser(@PathVariable Long id, Authentication auth) {
        requireOwnerOrAdmin(userService.getUser(id), auth);
        userService.deleteUser(id);
        log.info("Deleting User with id: {}", id);
        return ResponseEntity.ok().build();
    }

    private void requireOwnerOrAdmin(UserResponseDTO user, Authentication auth) {
        boolean admin = auth.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN"));
        if (!admin && !user.username().equals(auth.getName())) {
            throw new AccessDeniedException("Access denied");
        }
    }

    // 1. Смена всего пароль тачки срачки
    @PutMapping("/profile")
    public ResponseEntity<Void> updateProfile(@Valid @RequestBody UserUpdateDTO dto, Authentication auth) {
        userService.updateProfile(auth.getName(), dto);
        return ResponseEntity.ok().build();
    }

    // 2. Смена пароля
    @PutMapping("/security/password")
    public ResponseEntity<Void> changePassword(@Valid @RequestBody ChangePasswordDTO dto, Authentication auth) {
        userService.changePassword(auth.getName(), dto);
        return ResponseEntity.ok().build();
    }

    // 3. Смена почты
    @PutMapping("/security/email")
    public ResponseEntity<Void> changeEmail(@Valid @RequestBody ChangeEmailDTO dto, Authentication auth) {
        userService.changeEmail(auth.getName(), dto);
        return ResponseEntity.ok().build();
    }

    @PutMapping("/username")
    public ResponseEntity<Void> changeUsername(@Valid @RequestBody ChangeUsernameDTO dto, Authentication auth) {
        userService.changeUsername(auth.getName(), dto);
        return ResponseEntity.ok().build();
    }
}
