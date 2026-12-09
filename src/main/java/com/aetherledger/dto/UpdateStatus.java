package com.aetherledger.dto;

import jakarta.validation.constraints.*;

public record UpdateStatus(

    @NotBlank
    @Pattern(regexp = "OPEN|IN_PROGRESS|RESOLVED|CLOSED")
    String status

) {}