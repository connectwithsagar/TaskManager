package com.example.taskmanager.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDate;

public record TaskRequest(
    @NotBlank @Size(max=200) String title,
    @Size(max=255) String description,
    @NotNull @Pattern(regexp="LOW|MEDIUM|HIGH") String priority,
    @NotNull @Pattern(regexp="PENDING|IN_PROGRESS|COMPLETED") String status,
    LocalDate dueDate
) {}
