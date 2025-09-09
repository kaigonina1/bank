package com.example.bankcards.service;

import com.example.bankcards.entity.Card;
import com.example.bankcards.entity.Transfer;
import com.example.bankcards.entity.enums.CardStatus;
import com.example.bankcards.entity.enums.TransferStatus;
import com.example.bankcards.repository.CardRepository;
import com.example.bankcards.repository.TransferRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.criteria.Predicate;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class TransferServiceImpl implements TransferService {

    private final TransferRepository transferRepository;
    private final CardRepository cardRepository;
    private final CardService cardService;

    @Override
    @Transactional
    public Transfer transferBetweenOwnCards(Long fromCardId, Long toCardId, BigDecimal amount,
                                            String description, Long userId) {

        if (!cardService.isCardOwnedByUser(fromCardId, userId)) {
            throw new RuntimeException("Source card not owned by user");
        }
        if (!cardService.isCardOwnedByUser(toCardId, userId)) {
            throw new RuntimeException("Destination card not owned by user");
        }

        Card fromCard = cardRepository.findById(fromCardId)
                .orElseThrow(() -> new RuntimeException("Source card not found"));
        Card toCard = cardRepository.findById(toCardId)
                .orElseThrow(() -> new RuntimeException("Destination card not found"));

        validateTransfer(fromCard, toCard, amount);

        cardService.updateCardBalance(fromCardId, amount.negate());
        cardService.updateCardBalance(toCardId, amount);

        Transfer transfer = Transfer.builder()
                .fromCard(fromCard)
                .toCard(toCard)
                .amount(amount)
                .description(description)
                .status(TransferStatus.COMPLETED)
                .timestamp(LocalDateTime.now())
                .build();

        return transferRepository.save(transfer);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Transfer> getUserTransfersFiltered(Long userId,
                                                   TransferStatus status,
                                                   String dateFrom,
                                                   String dateTo,
                                                   BigDecimal minAmount,
                                                   Pageable pageable) {

        Specification<Transfer> spec = (root, query, cb) -> {
            Predicate predicate = cb.or(
                    cb.equal(root.get("fromCard").get("user").get("id"), userId),
                    cb.equal(root.get("toCard").get("user").get("id"), userId)
            );

            if (status != null) {
                predicate = cb.and(predicate, cb.equal(root.get("status"), status));
            }
            if (dateFrom != null) {
                predicate = cb.and(predicate, cb.greaterThanOrEqualTo(root.get("timestamp"), LocalDateTime.parse(dateFrom)));
            }
            if (dateTo != null) {
                predicate = cb.and(predicate, cb.lessThanOrEqualTo(root.get("timestamp"), LocalDateTime.parse(dateTo)));
            }
            if (minAmount != null) {
                predicate = cb.and(predicate, cb.greaterThanOrEqualTo(root.get("amount"), minAmount));
            }
            return predicate;
        };

        return transferRepository.findAll(spec, pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Transfer> getCardTransfersFiltered(Long cardId,
                                                   TransferStatus status,
                                                   String dateFrom,
                                                   String dateTo,
                                                   BigDecimal minAmount,
                                                   Pageable pageable) {

        Specification<Transfer> spec = (root, query, cb) -> {
            Predicate predicate = cb.or(
                    cb.equal(root.get("fromCard").get("id"), cardId),
                    cb.equal(root.get("toCard").get("id"), cardId)
            );

            if (status != null) {
                predicate = cb.and(predicate, cb.equal(root.get("status"), status));
            }
            if (dateFrom != null) {
                predicate = cb.and(predicate, cb.greaterThanOrEqualTo(root.get("timestamp"), LocalDateTime.parse(dateFrom)));
            }
            if (dateTo != null) {
                predicate = cb.and(predicate, cb.lessThanOrEqualTo(root.get("timestamp"), LocalDateTime.parse(dateTo)));
            }
            if (minAmount != null) {
                predicate = cb.and(predicate, cb.greaterThanOrEqualTo(root.get("amount"), minAmount));
            }
            return predicate;
        };

        return transferRepository.findAll(spec, pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Transfer> getUserTransfers(Long userId, Pageable pageable) {
        return transferRepository.findByUserId(userId, pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Transfer> getCardTransfers(Long cardId, Pageable pageable) {
        return transferRepository.findByCardId(cardId, pageable);
    }

    @Override
    public boolean isCardOwnedByUser(Long cardId, Long userId) {
        return cardService.isCardOwnedByUser(cardId, userId);
    }

    private void validateTransfer(Card fromCard, Card toCard, BigDecimal amount) {
        if (fromCard.getId().equals(toCard.getId())) {
            throw new RuntimeException("Cannot transfer to the same card");
        }
        if (fromCard.getStatus() != CardStatus.ACTIVE || fromCard.isExpired()) {
            throw new RuntimeException("Source card is not active or expired");
        }
        if (toCard.getStatus() != CardStatus.ACTIVE || toCard.isExpired()) {
            throw new RuntimeException("Destination card is not active or expired");
        }
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new RuntimeException("Amount must be positive");
        }
        if (fromCard.getBalance().compareTo(amount) < 0) {
            throw new RuntimeException("Insufficient funds");
        }
    }
}
