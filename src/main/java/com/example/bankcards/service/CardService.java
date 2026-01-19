package com.example.bankcards.service;

import com.example.bankcards.dto.AdminCardFilter;
import com.example.bankcards.dto.CardResponseDto;
import com.example.bankcards.dto.CreateCardRequest;
import com.example.bankcards.dto.TransferRequestDto;
import com.example.bankcards.entity.CardStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface CardService {
    Page<CardResponseDto> getUserCards(String username,
                                       CardStatus status,
                                       Pageable pageable);

    CardResponseDto getUserCardById(String username, Long cardId);

    void transferBetweenOwnCards(String username, TransferRequestDto request);

    void requestBlock(Long cardId, String username);

    CardResponseDto createCardForUser(CreateCardRequest request);

    Page<CardResponseDto> getAllCards(AdminCardFilter filter, Pageable pageable);

    CardResponseDto getCardByIdForAdmin(Long cardId);

    void blockCard(Long cardId);

    void activateCard(Long cardId);

    void deleteCard(Long cardId);
}
