package com.example.bankcards.dto;

import com.example.bankcards.entity.CardStatus;
import lombok.Builder;
import lombok.Getter;

@Builder
@Getter
public class AdminCardFilter {
    private String ownerUsername;
    private CardStatus status;
}
