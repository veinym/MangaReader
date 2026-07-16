package com.zhaiyk.mangareader.mapper;

import com.zhaiyk.mangareader.dto.UserCreationDTO;
import com.zhaiyk.mangareader.dto.UserResponseDTO;
import com.zhaiyk.mangareader.entity.User;
import org.mapstruct.Mapper;
import org.mapstruct.NullValuePropertyMappingStrategy;

import java.util.List;

@Mapper(componentModel = "spring", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
public interface UserMapper {
    User toEntity(UserCreationDTO dto);
    UserResponseDTO toResponseDTO(User user);
    List<UserResponseDTO> toResponseDTO(List<User> users);
}
