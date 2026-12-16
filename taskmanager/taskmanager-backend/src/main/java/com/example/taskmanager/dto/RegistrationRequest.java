package com.example.taskmanager.dto;

import jakarta.validation.constraints.*;
public record RegistrationRequest(
    @NotBlank @Pattern(regexp="[A-Za-z0-9_][A-Za-z0-9_.-]{2,31}") String username,
    @NotBlank @Email @Size(max=254) String email,
    @NotBlank @Size(min=12,max=72) String password
) {}
