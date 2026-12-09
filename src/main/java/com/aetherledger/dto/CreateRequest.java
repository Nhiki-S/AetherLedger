package com.aetherledger.dto;

import jakarta.validation.constraints.*;

public record CreateRequest(

    @NotBlank
    @Size(max = 200)
    String title,

    @NotBlank
    @Size(max = 2000)
    String description,

    @NotBlank
    @Pattern(regexp = "IT|HR|FINANCE|OPERATIONS|OTHER")
    String category,

    @NotBlank
    @Pattern(regexp = "LOW|MEDIUM|HIGH|CRITICAL")
    String priority

) {}