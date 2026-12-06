package com.zhaiyk.mangareader.controller;

import com.zhaiyk.mangareader.dto.UserResponseDTO;
import com.zhaiyk.mangareader.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class UserControllerTest {
    private final UserService users = mock(UserService.class);
    private final UserController controller = new UserController(users);
    private final UserResponseDTO alice = new UserResponseDTO(1L, "alice", "alice@example.com", null, null, null);

    @Test
    void anotherUserCannotReadOrDeleteAccount() {
        when(users.getUser(1L)).thenReturn(alice);
        var bob = new UsernamePasswordAuthenticationToken("bob", null, List.of(new SimpleGrantedAuthority("ROLE_REGULAR")));
        assertThrows(AccessDeniedException.class, () -> controller.getUser(1L, bob));
        assertThrows(AccessDeniedException.class, () -> controller.deleteUser(1L, bob));
        verify(users, never()).deleteUser(anyLong());
    }

    @Test
    void ownerAndAdminCanAccessAccount() {
        when(users.getUser(1L)).thenReturn(alice);
        var owner = new UsernamePasswordAuthenticationToken("alice", null, List.of(new SimpleGrantedAuthority("ROLE_REGULAR")));
        var admin = new UsernamePasswordAuthenticationToken("admin", null, List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));
        controller.getUser(1L, owner);
        controller.deleteUser(1L, admin);
        verify(users).deleteUser(1L);
    }
}
