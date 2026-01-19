package com.example.bankcards.dto;

import com.example.bankcards.entity.CardStatus;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
@Builder
public class CardResponseDto {
    private Long id;
    private String maskedNumber;
    private String ownerUsername;
    private LocalDate expirationDate;
    private CardStatus status;
    private BigDecimal balance;
}
