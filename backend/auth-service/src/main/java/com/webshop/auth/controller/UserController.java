package com.webshop.auth.controller;

import com.webshop.auth.dto.UserDto;
import com.webshop.auth.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth/users")
@RequiredArgsConstructor
public class UserController {

    private final AuthService authService;

    @GetMapping("/{id}")
    public UserDto getById(@PathVariable Long id) {
        return authService.getUserById(id);
    }
}
