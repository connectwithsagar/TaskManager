package com.example.taskmanager.dto;

import jakarta.validation.constraints.*;
public record AuthenticationRequest(
    @NotBlank @Size(max=100) String username,
    @NotBlank @Size(max=72) String password
) {}
