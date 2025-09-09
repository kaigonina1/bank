package com.example.bankcards.controller;

import com.example.bankcards.entity.Transfer;
import com.example.bankcards.entity.enums.TransferStatus;
import com.example.bankcards.service.TransferService;
import com.example.bankcards.util.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.*;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import com.example.bankcards.entity.enums.TransferStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/transfers")
@RequiredArgsConstructor
public class TransferController {

    private final TransferService transferService;
    private final SecurityUtils securityUtils;

    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

    // Перевод между картами
    @PostMapping
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<?> transferBetweenCards(
            @RequestParam Long fromCardId,
            @RequestParam Long toCardId,
            @RequestParam BigDecimal amount,
            @RequestParam(required = false) String description) {

        try {
            Transfer transfer = transferService.transferBetweenOwnCards(
                    fromCardId, toCardId, amount, description, getCurrentUserId()
            );
            return ResponseEntity.ok(transfer);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    // История переводов пользователя с фильтрами
    @GetMapping("/my")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<Page<Transfer>> getMyTransfers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) TransferStatus status,
            @RequestParam(required = false) String dateFrom,
            @RequestParam(required = false) String dateTo,
            @RequestParam(required = false) BigDecimal minAmount
    ) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("timestamp").descending());
        Long userId = getCurrentUserId();

        Page<Transfer> transfers = transferService.getUserTransfersFiltered(
                userId, status, dateFrom, dateTo, minAmount, pageable
        );

        return ResponseEntity.ok(transfers);
    }

    // История переводов по карте
    @GetMapping("/card/{cardId}")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<?> getCardTransfers(
            @PathVariable Long cardId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) TransferStatus status,
            @RequestParam(required = false) String dateFrom,
            @RequestParam(required = false) String dateTo,
            @RequestParam(required = false) BigDecimal minAmount
    ) {
        Long userId = getCurrentUserId();

        if (!securityUtils.isAdmin() && !transferService.isCardOwnedByUser(cardId, userId)) {
            return ResponseEntity.status(403).body(Map.of("error", "Access denied"));
        }

        Pageable pageable = PageRequest.of(page, size, Sort.by("timestamp").descending());

        Page<Transfer> transfers = transferService.getCardTransfersFiltered(
                cardId, status, dateFrom, dateTo, minAmount, pageable
        );

        return ResponseEntity.ok(transfers);
    }

    private Long getCurrentUserId() {
        return securityUtils.getCurrentUserId();
    }
}