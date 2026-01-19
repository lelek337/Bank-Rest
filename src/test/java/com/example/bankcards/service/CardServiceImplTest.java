package com.example.bankcards.service;

import com.example.bankcards.dto.TransferRequestDto;
import com.example.bankcards.entity.Card;
import com.example.bankcards.entity.CardStatus;
import com.example.bankcards.entity.User;
import com.example.bankcards.repository.CardRepository;
import com.example.bankcards.repository.UserRepository;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CardServiceImplTest {

    @Mock
    private CardRepository cardRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private CardServiceImpl cardService;

    @Test
    void transferBetweenOwnCards_success() {
        String username = "user1";
        Long fromId = 1L;
        Long toId = 2L;

        User user = new User();
        user.setId(10L);
        user.setUsername(username);

        Card from = new Card();
        from.setId(fromId);
        from.setOwner(user);
        from.setStatus(CardStatus.ACTIVE);
        from.setExpirationDate(LocalDate.now().plusYears(1));
        from.setBalance(new BigDecimal("100.00"));

        Card to = new Card();
        to.setId(toId);
        to.setOwner(user);
        to.setStatus(CardStatus.ACTIVE);
        to.setExpirationDate(LocalDate.now().plusYears(1));
        to.setBalance(new BigDecimal("50.00"));

        TransferRequestDto dto = new TransferRequestDto();
        dto.setFromCardId(fromId);
        dto.setToCardId(toId);
        dto.setAmount(new BigDecimal("30.00"));

        when(userRepository.findByUsername(username)).thenReturn(Optional.of(user));
        when(cardRepository.findByIdAndOwner(fromId, user)).thenReturn(Optional.of(from));
        when(cardRepository.findByIdAndOwner(toId, user)).thenReturn(Optional.of(to));

        cardService.transferBetweenOwnCards(username, dto);

        assertEquals(new BigDecimal("70.00"), from.getBalance());
        assertEquals(new BigDecimal("80.00"), to.getBalance());

        verify(cardRepository).save(from);
        verify(cardRepository).save(to);
    }

    @Test
    void transferBetweenOwnCards_insufficientFunds_throwsException() {
        String username = "user1";
        Long fromId = 1L;
        Long toId = 2L;

        User user = new User();
        user.setId(10L);
        user.setUsername(username);

        Card from = new Card();
        from.setId(fromId);
        from.setOwner(user);
        from.setStatus(CardStatus.ACTIVE);
        from.setExpirationDate(LocalDate.now().plusYears(1));
        from.setBalance(new BigDecimal("10.00"));

        Card to = new Card();
        to.setId(toId);
        to.setOwner(user);
        to.setStatus(CardStatus.ACTIVE);
        to.setExpirationDate(LocalDate.now().plusYears(1));
        to.setBalance(new BigDecimal("50.00"));

        TransferRequestDto dto = new TransferRequestDto();
        dto.setFromCardId(fromId);
        dto.setToCardId(toId);
        dto.setAmount(new BigDecimal("30.00"));

        when(userRepository.findByUsername(username)).thenReturn(Optional.of(user));
        when(cardRepository.findByIdAndOwner(fromId, user)).thenReturn(Optional.of(from));
        when(cardRepository.findByIdAndOwner(toId, user)).thenReturn(Optional.of(to));

        assertThrows(IllegalStateException.class,
                () -> cardService.transferBetweenOwnCards(username, dto));

        assertEquals(new BigDecimal("10.00"), from.getBalance());
        assertEquals(new BigDecimal("50.00"), to.getBalance());

        verify(cardRepository, never()).save(any(Card.class));
    }
}
