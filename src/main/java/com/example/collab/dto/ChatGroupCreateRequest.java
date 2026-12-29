package com.example.collab.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

public record ChatGroupCreateRequest(
        @NotBlank @Size(max = 100) String name,
        @NotNull @Size(min = 1, max = 100) List<@NotNull @Positive Long> userIds) {}
