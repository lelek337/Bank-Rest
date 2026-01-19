package com.example.bankcards.service;

import com.example.bankcards.dto.AdminCardFilter;
import com.example.bankcards.dto.CardResponseDto;
import com.example.bankcards.dto.CreateCardRequest;
import com.example.bankcards.dto.TransferRequestDto;
import com.example.bankcards.entity.Card;
import com.example.bankcards.entity.CardStatus;
import com.example.bankcards.entity.User;
import com.example.bankcards.repository.CardRepository;
import com.example.bankcards.repository.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;

@Service
@Transactional
@RequiredArgsConstructor
public class CardServiceImpl implements CardService {

    private final CardRepository cardRepository;
    private final UserRepository userRepository;
    private final EncryptionService encryptionService;

    private final DateTimeFormatter expirationFormatterMmYy = DateTimeFormatter.ofPattern("MM/yy");
    private final DateTimeFormatter expirationFormatterMmYyyy = DateTimeFormatter.ofPattern("MM/yyyy");

    @Transactional(readOnly = true)
    @Override
    public Page<CardResponseDto> getUserCards(String username,
                                              CardStatus status,
                                              Pageable pageable) {
        User user = getUserByUsername(username);

        Page<Card> page = (status != null)
                ? cardRepository.findByOwnerAndStatus(user, status, pageable)
                : cardRepository.findByOwner(user, pageable);
        return page.map(this::toDto);
    }

    @Transactional(readOnly = true)
    @Override
    public CardResponseDto getUserCardById(String username, Long cardId) {
        User user = getUserByUsername(username);

        Card card = cardRepository.findByIdAndOwner(cardId, user)
                .orElseThrow(() -> new EntityNotFoundException("Карта не найдена или не принадлежит пользователю"));
        return toDto(card);
    }

    @Override
    public void transferBetweenOwnCards(String username, TransferRequestDto request) {
        if (request.getFromCardId().equals(request.getToCardId())) {
            throw new IllegalArgumentException("Нельзя делать перевод на ту же карту");
        }

        User user = getUserByUsername(username);

        Card from = cardRepository.findByIdAndOwner(request.getFromCardId(), user)
                .orElseThrow(() -> new EntityNotFoundException("Карта-отправитель не найдена или не принадлежит пользователю"));

        Card to = cardRepository.findByIdAndOwner(request.getToCardId(), user)
                .orElseThrow(() -> new EntityNotFoundException("Карта-получатель не найдена или не принадлежит пользователю"));

        if (from.getStatus() != CardStatus.ACTIVE || to.getStatus() != CardStatus.ACTIVE) {
            throw new IllegalStateException("Обе карты должны быть активны");
        }

        BigDecimal amount = request.getAmount();
        if (from.getBalance().compareTo(amount) < 0) {
            throw new IllegalStateException("Недостаточно средств");
        }

        from.setBalance(from.getBalance().subtract(amount));
        to.setBalance(to.getBalance().add(amount));

        cardRepository.save(from);
        cardRepository.save(to);
    }

    @Override
    public void requestBlock(Long cardId, String username) {
        User user = getUserByUsername(username);

        Card card = cardRepository.findByIdAndOwner(cardId, user)
                .orElseThrow(() -> new EntityNotFoundException("Карта не найдена или не принадлежит пользователю"));

        card.setStatus(CardStatus.BLOCKED);
        cardRepository.save(card);
    }


    @Override
    public CardResponseDto createCardForUser(CreateCardRequest request) {
        User owner = getUserByUsername(request.getOwnerUsername());

        String cardNumber = request.getCardNumber();
        String encrypted = encryptionService.encrypt(cardNumber);

        LocalDate expirationDate = parseExpirationToLocalDate(request.getExpiration());
        BigDecimal initialBalance = request.getInitialBalance() == null
                ? BigDecimal.ZERO
                : request.getInitialBalance();

        Card card = new Card();
        card.setOwner(owner);
        card.setCardNumberEncrypted(encrypted);
        card.setExpirationDate(expirationDate);
        card.setStatus(CardStatus.ACTIVE);
        card.setBalance(initialBalance);

        card = cardRepository.save(card);
        return toDtoWithMasked(card, cardNumber);
    }

    @Transactional(readOnly = true)
    @Override
    public Page<CardResponseDto> getAllCards(AdminCardFilter filter, Pageable pageable) {
        if (filter.getOwnerUsername() != null && filter.getStatus() != null) {
            User owner = getUserByUsername(filter.getOwnerUsername());
            return cardRepository
                    .findByOwnerAndStatus(owner, filter.getStatus(), pageable)
                    .map(this::toDto);
        } else if (filter.getOwnerUsername() != null) {
            User owner = getUserByUsername(filter.getOwnerUsername());
            return cardRepository
                    .findByOwner(owner, pageable)
                    .map(this::toDto);
        } else if (filter.getStatus() != null) {
            return cardRepository
                    .findByStatus(filter.getStatus(), pageable)
                    .map(this::toDto);
        } else {
            return cardRepository
                    .findAll(pageable)
                    .map(this::toDto);
        }
    }

    @Transactional(readOnly = true)
    @Override
    public CardResponseDto getCardByIdForAdmin(Long cardId) {
        Card card = cardRepository.findById(cardId)
                .orElseThrow(() -> new EntityNotFoundException("Карта не найдена"));
        return toDto(card);
    }

    @Override
    public void blockCard(Long cardId) {
        Card card = getCardOrThrow(cardId);
        card.setStatus(CardStatus.BLOCKED);
        cardRepository.save(card);
    }

    @Override
    public void activateCard(Long cardId) {
        Card card = getCardOrThrow(cardId);
        card.setStatus(CardStatus.ACTIVE);
        cardRepository.save(card);
    }

    @Override
    public void deleteCard(Long cardId) {
        Card card = getCardOrThrow(cardId);
        cardRepository.delete(card);
    }

    private User getUserByUsername(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new EntityNotFoundException("Пользователь не найден: " + username));
    }

    private Card getCardOrThrow(Long cardId) {
        return cardRepository.findById(cardId)
                .orElseThrow(() -> new EntityNotFoundException("Карта не найдена: id=" + cardId));
    }

    private CardResponseDto toDto(Card card) {
        CardResponseDto dto = CardResponseDto.builder()
                .id(card.getId())
                .ownerUsername(card.getOwner().getUsername())
                .expirationDate(card.getExpirationDate())
                .status(card.getStatus())
                .balance(card.getBalance())
                .build();

        String decrypted = encryptionService.decrypt(card.getCardNumberEncrypted());
        String lastFour = decrypted.substring(decrypted.length() - 4);
        dto.setMaskedNumber(mask(lastFour));
        return dto;
    }

    private CardResponseDto toDtoWithMasked(Card card, String rawNumber) {
        String lastFour = rawNumber.substring(rawNumber.length() - 4);
        CardResponseDto dto = CardResponseDto.builder()
                .id(card.getId())
                .ownerUsername(card.getOwner().getUsername())
                .expirationDate(card.getExpirationDate())
                .status(card.getStatus())
                .balance(card.getBalance())
                .maskedNumber(mask(lastFour))
                .build();
        return dto;
    }

    private String mask(String lastFour) {
        return "**** **** **** " + lastFour;
    }

    private LocalDate parseExpirationToLocalDate(String expiration) {
        YearMonth ym;
        if (expiration.matches("^(0[1-9]|1[0-2])/\\d{2}$")) {
            ym = YearMonth.parse(expiration, expirationFormatterMmYy);
        } else {
            ym = YearMonth.parse(expiration, expirationFormatterMmYyyy);
        }
        return ym.atEndOfMonth();
    }
}
