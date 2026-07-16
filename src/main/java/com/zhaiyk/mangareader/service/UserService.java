package com.zhaiyk.mangareader.service;

import com.zhaiyk.mangareader.dto.*;
import com.zhaiyk.mangareader.entity.User;
import com.zhaiyk.mangareader.enums.Role;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import com.zhaiyk.mangareader.mapper.UserMapper;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import com.zhaiyk.mangareader.repo.UserRepository;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    public UserResponseDTO getUser(Long id) {
        return userMapper.toResponseDTO(userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Can't find user with id: " + id)));
    }

    public UserResponseDTO registerUser(UserCreationDTO dto) {
        System.out.println("BABABEBBEBEBUBU service");
        if(userRepository.existsByUsername(dto.username())){
            throw new RuntimeException("Username is already in use");
        }
        User user = new User();
        user.setUsername(dto.username());
        user.setEmail(dto.email());
        user.setRole(Role.REGULAR);
        user.setCreatedAt(LocalDateTime.now());
        user.setEnabled(true);
        user.setDob(dto.dob());
        user.setPhoneNumber(dto.phoneNumber());
        user.setCountry(dto.country());

        String hashedPassword = passwordEncoder.encode(dto.password());
        user.setPassword(hashedPassword);
        User savedUser = userRepository.save(user);
        return userMapper.toResponseDTO(savedUser);
    }

    @Transactional
    public void deleteUser(Long id) {
        if(!userRepository.existsById(id)){
            throw new RuntimeException("User with id: " + id + " does not exist");
        }
        userRepository.deleteById(id);
    }

    @Transactional
    public void updateProfile(String name, @Valid UserUpdateDTO dto) {
        User user = userRepository.findByUsername(name)
                .orElseThrow(() -> new RuntimeException("User Not Found"));
        user.setDob(dto.dob());
        user.setPhoneNumber(dto.phoneNumber());
        user.setCountry(dto.country());

        user.setUpdatedAt(LocalDateTime.now());

        userRepository.save(user);
    }

    @Transactional
    public void changeUsername(String name, @Valid ChangeUsernameDTO dto) {
        User user = userRepository.findByUsername(name)
                .orElseThrow(() -> new RuntimeException("User Not Found"));

        if(userRepository.existsByUsername(dto.newUsername())){
            throw new RuntimeException("Username is already in use");
        }
        user.setUsername(dto.newUsername());

        userRepository.save(user);
    }

    @Transactional
    public void changeEmail(String name, @Valid ChangeEmailDTO dto) {
        User user =  userRepository.findByUsername(name)
                .orElseThrow(() -> new RuntimeException("User Not Found"));
        if (!passwordEncoder.matches(dto.password(), user.getPassword())) {
            throw new RuntimeException("Passwords don't match");
        }

        // Не забудь проверить, не занят ли новый email кем-то другим
        if (userRepository.existsByEmail(dto.newEmail())) {
            throw new RuntimeException("Email is already taken");
        }
        user.setEmail(dto.newEmail());
        userRepository.save(user);
    }

    @Transactional
    public void changePassword(String name, @Valid ChangePasswordDTO dto) {
        User user = userRepository.findByUsername(name)
                .orElseThrow(() -> new RuntimeException("User Not Found"));
        if (!passwordEncoder.matches(dto.currentPassword(), user.getPassword())) {
            throw new RuntimeException("Passwords don't match");
        }
        String hashedPassword = passwordEncoder.encode(dto.newPassword());
        user.setPassword(hashedPassword);

        userRepository.save(user);
    }

    public List<UserResponseDTO> getAllUsers() {
        return userMapper.toResponseDTO(userRepository.findAll());
    }
}
