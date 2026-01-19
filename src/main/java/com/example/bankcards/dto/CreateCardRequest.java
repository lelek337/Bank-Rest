package com.example.bankcards.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Builder
@Getter
@Setter
public class CreateCardRequest {

    @NotBlank
    @Pattern(regexp = "\\d{16}", message = "Номер карты должен содержать 16 цифр")
    private String cardNumber;

    @NotBlank
    private String ownerUsername;

    @NotBlank
    @Pattern(
            regexp = "^(0[1-9]|1[0-2])/(\\d{2}|\\d{4})$",
            message = "Срок действия должен быть в формате MM/YY или MM/YYYY"
    )
    private String expiration;

    @DecimalMin(value = "0.00", inclusive = true, message = "Баланс не может быть отрицательным")
    private BigDecimal initialBalance;
}
