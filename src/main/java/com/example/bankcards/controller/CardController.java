package com.example.bankcards.controller;

import com.example.bankcards.entity.Card;
import com.example.bankcards.entity.enums.CardStatus;
import com.example.bankcards.service.CardService;
import com.example.bankcards.util.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/cards")
@RequiredArgsConstructor
public class CardController {

    private final CardService cardService;
    private final SecurityUtils securityUtils;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Card> createCard(@RequestParam Long userId,
                                           @RequestParam String cardHolder) {
        Card card = cardService.createCard(userId, cardHolder);
        return ResponseEntity.ok(card);
    }

    @GetMapping("/my")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<Page<Card>> getMyCards(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String search) {

        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        Page<Card> cards = cardService.getUserCards(getCurrentUserId(), pageable, search);
        return ResponseEntity.ok(cards);
    }

    @GetMapping("/admin/all")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Page<Card>> getAllCards(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        Page<Card> cards = cardService.getAllCards(pageable);
        return ResponseEntity.ok(cards);
    }

    @PatchMapping("/{cardId}/block")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<Card> blockCard(@PathVariable Long cardId) {
        if (!cardService.isCardOwnedByUser(cardId, getCurrentUserId())) {
            return ResponseEntity.status(403).body(null);
        }
        Card card = cardService.updateCardStatus(cardId, CardStatus.BLOCKED, "USER");
        return ResponseEntity.ok(card);
    }

    @PatchMapping("/admin/{cardId}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Card> updateCardStatus(@PathVariable Long cardId,
                                                 @RequestParam CardStatus status) {
        Card card = cardService.updateCardStatus(cardId, status, "ADMIN");
        return ResponseEntity.ok(card);
    }

    @GetMapping("/{cardId}/balance")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<BigDecimal> getCardBalance(@PathVariable Long cardId) {
        // ADMIN может смотреть любой баланс, USER только свой
        if (!securityUtils.isAdmin() && !cardService.isCardOwnedByUser(cardId, getCurrentUserId())) {
            return ResponseEntity.status(403).body(null);
        }

        Card card = cardService.getCardById(cardId)
                .orElseThrow(() -> new RuntimeException("Card not found"));

        return ResponseEntity.ok(card.getBalance());
    }

    @DeleteMapping("/admin/{cardId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteCard(@PathVariable Long cardId) {
        cardService.deleteCard(cardId, "ADMIN");
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/transfer")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<Void> transfer(@RequestParam Long fromCardId,
                                         @RequestParam Long toCardId,
                                         @RequestParam BigDecimal amount) {
        Long userId = securityUtils.getCurrentUserId();
        cardService.transferBetweenCards(fromCardId, toCardId, amount, userId);
        return ResponseEntity.ok().build();
    }

    private Long getCurrentUserId() {
        return securityUtils.getCurrentUserId();
    }
}