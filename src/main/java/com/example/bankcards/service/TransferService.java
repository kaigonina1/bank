package com.example.bankcards.service;

import com.example.bankcards.entity.Transfer;
import com.example.bankcards.entity.enums.TransferStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;

public interface TransferService {

    Transfer transferBetweenOwnCards(Long fromCardId, Long toCardId, BigDecimal amount,
                                     String description, Long userId);

    Page<Transfer> getUserTransfers(Long userId, Pageable pageable);
    Page<Transfer> getCardTransfers(Long cardId, Pageable pageable);
    boolean isCardOwnedByUser(Long cardId, Long userId);

    // Добавляем новые методы фильтров
    Page<Transfer> getUserTransfersFiltered(Long userId,
                                            TransferStatus status,
                                            String dateFrom,
                                            String dateTo,
                                            BigDecimal minAmount,
                                            Pageable pageable);

    Page<Transfer> getCardTransfersFiltered(Long cardId,
                                            TransferStatus status,
                                            String dateFrom,
                                            String dateTo,
                                            BigDecimal minAmount,
                                            Pageable pageable);
}
