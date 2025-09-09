package com.example.bankcards.service;

import com.example.bankcards.entity.Card;
import com.example.bankcards.entity.enums.CardStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.util.Optional;

public interface CardService {

    Card createCard(Long userId, String cardHolder);
    Page<Card> getUserCards(Long userId, Pageable pageable, String search);
    Page<Card> getAllCards(Pageable pageable);
    Optional<Card> getCardById(Long cardId);
    Card updateCardStatus(Long cardId, CardStatus newStatus, String requesterRole);
    Card updateCardBalance(Long cardId, BigDecimal amount);
    boolean isCardOwnedByUser(Long cardId, Long userId);

    String getMaskedCardNumberByCardId(Long cardId);
    String getMaskedCardNumber(Card card);
    String getMaskedCardNumber(String encryptedCardNumber);
    boolean isCardActive(Long cardId);

    void deleteCard(Long cardId, String requesterRole); // Удаление карты
    void transferBetweenCards(Long fromCardId, Long toCardId, BigDecimal amount, Long userId);
}