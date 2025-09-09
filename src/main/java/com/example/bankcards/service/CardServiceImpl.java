package com.example.bankcards.service;

import com.example.bankcards.entity.Card;
import com.example.bankcards.entity.User;
import com.example.bankcards.entity.enums.CardStatus;
import com.example.bankcards.repository.CardRepository;
import com.example.bankcards.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.criteria.Predicate;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.Random;

@Service
@RequiredArgsConstructor
public class CardServiceImpl implements CardService {

    private final CardRepository cardRepository;
    private final UserRepository userRepository;
    private final EncryptionService encryptionService;

    private String encryptCardNumber(String rawNumber) {
        return encryptionService.encrypt(rawNumber);
    }

    private String generateCardNumber() {
        Random random = new Random();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 16; i++) {
            sb.append(random.nextInt(10));
            if ((i + 1) % 4 == 0 && i != 15) sb.append(" ");
        }
        return sb.toString();
    }

    private LocalDate generateExpirationDate() {
        return LocalDate.now().plusYears(3);
    }

    @Override
    @Transactional
    public Card createCard(Long userId, String cardHolder) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        String number = generateCardNumber();
        Card card = Card.builder()
                .user(user)
                .cardHolder(cardHolder)
                .encryptedNumber(encryptCardNumber(number))
                .expiryDate(generateExpirationDate())
                .balance(BigDecimal.ZERO)
                .status(CardStatus.ACTIVE)
                .build();

        return cardRepository.save(card);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Card> getUserCards(Long userId, Pageable pageable, String search) {
        Specification<Card> spec = (root, query, cb) -> {
            Predicate userPredicate = cb.equal(root.get("user").get("id"), userId);
            if (search != null && !search.isBlank()) {
                Predicate searchPredicate = cb.or(
                        cb.like(cb.lower(root.get("cardHolder")), "%" + search.toLowerCase() + "%"),
                        cb.like(root.get("id").as(String.class), "%" + search + "%")
                );
                return cb.and(userPredicate, searchPredicate);
            }
            return userPredicate;
        };
        return cardRepository.findAll(spec, pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Card> getAllCards(Pageable pageable) {
        return cardRepository.findAll(pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Card> getCardById(Long cardId) {
        return cardRepository.findById(cardId);
    }

    @Override
    @Transactional
    public Card updateCardStatus(Long cardId, CardStatus newStatus, String requesterRole) {
        Card card = cardRepository.findById(cardId)
                .orElseThrow(() -> new RuntimeException("Card not found"));

        if ("USER".equalsIgnoreCase(requesterRole) && newStatus != CardStatus.BLOCKED) {
            throw new AccessDeniedException("Users can only block cards");
        }

        card.setStatus(newStatus);
        return cardRepository.save(card);
    }

    @Override
    @Transactional
    public Card updateCardBalance(Long cardId, BigDecimal amount) {
        Card card = cardRepository.findById(cardId)
                .orElseThrow(() -> new RuntimeException("Card not found"));
        BigDecimal newBalance = card.getBalance().add(amount);
        if (newBalance.compareTo(BigDecimal.ZERO) < 0) {
            throw new RuntimeException("Insufficient funds");
        }
        card.setBalance(newBalance);
        return cardRepository.save(card);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isCardOwnedByUser(Long cardId, Long userId) {
        return cardRepository.existsByIdAndUserId(cardId, userId);
    }

    @Override
    public String getMaskedCardNumberByCardId(Long cardId) {
        Card card = cardRepository.findById(cardId)
                .orElseThrow(() -> new RuntimeException("Card not found"));
        return getMaskedCardNumber(card);
    }

    @Override
    public String getMaskedCardNumber(Card card) {
        try {
            String decrypted = encryptionService.decrypt(card.getEncryptedNumber());
            return encryptionService.maskCardNumber(decrypted);
        } catch (Exception e) {
            return "**** **** **** ****";
        }
    }

    @Override
    public String getMaskedCardNumber(String encryptedCardNumber) {
        try {
            String decrypted = encryptionService.decrypt(encryptedCardNumber);
            return encryptionService.maskCardNumber(decrypted);
        } catch (Exception e) {
            return "**** **** **** ****";
        }
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isCardActive(Long cardId) {
        return cardRepository.findById(cardId)
                .map(card -> card.getStatus() == CardStatus.ACTIVE && !card.isExpired())
                .orElse(false);
    }

    @Override
    @Transactional
    public void deleteCard(Long cardId, String requesterRole) {
        if (!"ADMIN".equalsIgnoreCase(requesterRole)) {
            throw new RuntimeException("Only ADMIN can delete cards");
        }
        cardRepository.deleteById(cardId);
    }

    @Override
    @Transactional
    public void transferBetweenCards(Long fromCardId, Long toCardId, BigDecimal amount, Long userId) {
        Card fromCard = cardRepository.findById(fromCardId)
                .orElseThrow(() -> new RuntimeException("Source card not found"));
        Card toCard = cardRepository.findById(toCardId)
                .orElseThrow(() -> new RuntimeException("Target card not found"));

        if (!fromCard.getUser().getId().equals(userId)) {
            throw new RuntimeException("Cannot transfer from card not owned by user");
        }
        if (!fromCard.canPerformTransaction()) {
            throw new RuntimeException("Source card inactive or expired");
        }
        if (fromCard.getBalance().compareTo(amount) < 0) {
            throw new RuntimeException("Insufficient balance");
        }

        fromCard.setBalance(fromCard.getBalance().subtract(amount));
        toCard.setBalance(toCard.getBalance().add(amount));

        cardRepository.save(fromCard);
        cardRepository.save(toCard);
    }

    @Transactional(readOnly = true)
    public Page<Card> getUserCardsByStatus(Long userId, CardStatus status, Pageable pageable) {
        return cardRepository.findByUserIdAndStatus(userId, status, pageable);
    }

    @Transactional(readOnly = true)
    public BigDecimal getCardBalance(Long cardId) {
        return cardRepository.findById(cardId)
                .map(Card::getBalance)
                .orElseThrow(() -> new RuntimeException("Card not found"));
    }

    @Transactional
    public void blockCard(Long cardId) {
        updateCardStatus(cardId, CardStatus.BLOCKED, "ADMIN");
    }

    @Transactional
    public void activateCard(Long cardId) {
        updateCardStatus(cardId, CardStatus.ACTIVE, "ADMIN");
    }

    @Transactional(readOnly = true)
    public boolean isCardExpired(Long cardId) {
        return cardRepository.findById(cardId)
                .map(Card::isExpired)
                .orElse(false);
    }
}
