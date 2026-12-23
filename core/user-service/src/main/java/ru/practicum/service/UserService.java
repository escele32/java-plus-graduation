package ru.practicum.service;

import ru.practicum.dto.NewUserDto;
import ru.practicum.user.dto.UserResponseDto;

import java.util.List;

public interface UserService {

    UserResponseDto addUserAdmin(NewUserDto userDto);

    List<UserResponseDto> getUsersAdmin(List<Long> ids, Integer from, Integer size);

    void deleteUserAdmin(Long userId);
}
