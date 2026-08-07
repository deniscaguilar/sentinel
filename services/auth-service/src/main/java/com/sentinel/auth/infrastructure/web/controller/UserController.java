package com.sentinel.auth.infrastructure.web.controller;

import com.sentinel.auth.application.port.in.ChangeUserRoleUseCase;
import com.sentinel.auth.application.port.in.CreateUserUseCase;
import com.sentinel.auth.application.port.in.ListUsersUseCase;
import com.sentinel.auth.infrastructure.config.AuthenticatedUser;
import com.sentinel.auth.infrastructure.web.dto.CreateUserRequest;
import com.sentinel.auth.infrastructure.web.dto.PagedResponse;
import com.sentinel.auth.infrastructure.web.dto.UpdateUserRoleRequest;
import com.sentinel.auth.infrastructure.web.dto.UserResponse;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/users")
@PreAuthorize("hasRole('ADMIN')")
public class UserController {

    private static final int DEFAULT_PAGE_SIZE = 20;

    private final CreateUserUseCase createUserUseCase;
    private final ListUsersUseCase listUsersUseCase;
    private final ChangeUserRoleUseCase changeUserRoleUseCase;

    public UserController(
            CreateUserUseCase createUserUseCase,
            ListUsersUseCase listUsersUseCase,
            ChangeUserRoleUseCase changeUserRoleUseCase) {
        this.createUserUseCase = createUserUseCase;
        this.listUsersUseCase = listUsersUseCase;
        this.changeUserRoleUseCase = changeUserRoleUseCase;
    }

    @GetMapping
    public PagedResponse<UserResponse> listUsers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "" + DEFAULT_PAGE_SIZE) int size) {
        return PagedResponse.from(
                listUsersUseCase.listUsers(AuthenticatedUser.current().tenantId(), page, size), UserResponse::from);
    }

    @PostMapping
    public ResponseEntity<UserResponse> createUser(@Valid @RequestBody CreateUserRequest request) {
        UserResponse created = UserResponse.from(createUserUseCase.createUser(
                request.email(), request.password(), request.role(), AuthenticatedUser.current().tenantId()));
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PatchMapping("/{id}/role")
    public UserResponse changeRole(@PathVariable UUID id, @Valid @RequestBody UpdateUserRoleRequest request) {
        return UserResponse.from(
                changeUserRoleUseCase.changeRole(AuthenticatedUser.current().tenantId(), id, request.role()));
    }
}
