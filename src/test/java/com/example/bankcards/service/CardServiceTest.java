package com.example.bankcards.service;

import com.example.bankcards.entity.Card;
import com.example.bankcards.entity.User;
import com.example.bankcards.entity.enums.CardStatus;
import com.example.bankcards.repository.CardRepository;
import com.example.bankcards.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.*;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CardServiceTest {

    @InjectMocks
    private CardServiceImpl cardService;

    @Mock
    private CardRepository cardRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private EncryptionService encryptionService;

    private User user;
    private Card card;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);

        user = User.builder().id(1L).build();

        card = Card.builder()
                .id(1L)
                .user(user)
                .cardHolder("John Doe")
                .balance(BigDecimal.valueOf(100))
                .status(CardStatus.ACTIVE)
                .encryptedNumber("ENC_1234")
                // ВАЖНО: задаём expiryDate чтобы isExpired() не падал с NPE
                .expiryDate(LocalDate.now().plusYears(1))
                .build();
    }

    // ======= Positive tests =======

    @Test
    void testCreateCard_success() {
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));
        when(cardRepository.save(any(Card.class))).thenReturn(card);
        when(encryptionService.encrypt(anyString())).thenReturn("ENC_1234");

        Card created = cardService.createCard(user.getId(), "John Doe");
        assertNotNull(created);
        assertEquals(CardStatus.ACTIVE, created.getStatus());
    }

    @Test
    void testGetUserCards_noSearch() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<Card> page = new PageImpl<>(List.of(card));
        when(cardRepository.findAll(any(Specification.class), eq(pageable))).thenReturn(page);

        Page<Card> result = cardService.getUserCards(user.getId(), pageable, null);
        assertEquals(1, result.getTotalElements());
    }

    @Test
    void testGetAllCards() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<Card> page = new PageImpl<>(List.of(card));
        when(cardRepository.findAll(pageable)).thenReturn(page);

        Page<Card> result = cardService.getAllCards(pageable);
        assertEquals(1, result.getTotalElements());
    }

    @Test
    void testGetCardById_found() {
        when(cardRepository.findById(card.getId())).thenReturn(Optional.of(card));
        Optional<Card> result = cardService.getCardById(card.getId());
        assertTrue(result.isPresent());
    }

    @Test
    void testUpdateCardStatus_admin() {
        when(cardRepository.findById(card.getId())).thenReturn(Optional.of(card));
        when(cardRepository.save(card)).thenReturn(card);

        Card updated = cardService.updateCardStatus(card.getId(), CardStatus.BLOCKED, "ADMIN");
        assertEquals(CardStatus.BLOCKED, updated.getStatus());
    }

    @Test
    void testUpdateCardBalance_increase() {
        when(cardRepository.findById(card.getId())).thenReturn(Optional.of(card));
        when(cardRepository.save(card)).thenReturn(card);

        Card updated = cardService.updateCardBalance(card.getId(), BigDecimal.valueOf(50));
        assertEquals(BigDecimal.valueOf(150), updated.getBalance());
    }

    @Test
    void testIsCardOwnedByUser_true() {
        when(cardRepository.existsByIdAndUserId(card.getId(), user.getId())).thenReturn(true);
        assertTrue(cardService.isCardOwnedByUser(card.getId(), user.getId()));
    }

    @Test
    void testGetMaskedCardNumberByCardId() {
        when(cardRepository.findById(card.getId())).thenReturn(Optional.of(card));
        when(encryptionService.decrypt("ENC_1234")).thenReturn("1234123412341234");
        when(encryptionService.maskCardNumber("1234123412341234")).thenReturn("**** **** **** 1234");

        String masked = cardService.getMaskedCardNumberByCardId(card.getId());
        assertEquals("**** **** **** 1234", masked);
    }

    @Test
    void testTransferBetweenCards_success() {
        Card targetCard = Card.builder()
                .id(2L)
                .user(user)
                .balance(BigDecimal.valueOf(50))
                .status(CardStatus.ACTIVE)
                .expiryDate(LocalDate.now().plusYears(1)) // <- обязательно
                .build();

        when(cardRepository.findById(1L)).thenReturn(Optional.of(card));
        when(cardRepository.findById(2L)).thenReturn(Optional.of(targetCard));
        when(cardRepository.save(any())).thenReturn(card);

        cardService.transferBetweenCards(1L, 2L, BigDecimal.valueOf(50), user.getId());

        assertEquals(BigDecimal.valueOf(50), card.getBalance());
        assertEquals(BigDecimal.valueOf(100), targetCard.getBalance());
    }

    // ======= Negative / Exception tests =======

    @Test
    void testUpdateCardBalance_insufficientFunds() {
        when(cardRepository.findById(card.getId())).thenReturn(Optional.of(card));

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> cardService.updateCardBalance(card.getId(), BigDecimal.valueOf(-200)));

        // В CardServiceImpl используется сообщение "Insufficient funds"
        assertEquals("Insufficient funds", ex.getMessage());
    }

    @Test
    void testUpdateCardStatus_noAdminAccess() {
        when(cardRepository.findById(card.getId())).thenReturn(Optional.of(card));

        org.springframework.security.access.AccessDeniedException ex = assertThrows(
                org.springframework.security.access.AccessDeniedException.class,
                () -> cardService.updateCardStatus(card.getId(), CardStatus.ACTIVE, "USER")
        );

        assertEquals("Users can only block cards", ex.getMessage());
    }

    @Test
    void testGetCardById_notFound() {
        when(cardRepository.findById(99L)).thenReturn(Optional.empty());

        Optional<Card> result = cardService.getCardById(99L);
        assertTrue(result.isEmpty());
    }

    @Test
    void testGetMaskedCardNumber_shortNumber() {
        Card shortCard = Card.builder()
                .id(2L)
                .encryptedNumber("ENC_5678")
                .expiryDate(LocalDate.now().plusYears(1)) // <- обязательно
                .build();
        when(cardRepository.findById(2L)).thenReturn(Optional.of(shortCard));
        when(encryptionService.decrypt("ENC_5678")).thenReturn("12345678");
        when(encryptionService.maskCardNumber("12345678")).thenReturn("****5678");

        String masked = cardService.getMaskedCardNumberByCardId(2L);
        assertEquals("****5678", masked);
    }

    @Test
    void testTransferBetweenCards_insufficientFunds() {
        Card targetCard = Card.builder()
                .id(2L)
                .balance(BigDecimal.valueOf(50))
                .status(CardStatus.ACTIVE)
                .expiryDate(LocalDate.now().plusYears(1)) // <- обязательно
                .build();
        when(cardRepository.findById(1L)).thenReturn(Optional.of(card));
        when(cardRepository.findById(2L)).thenReturn(Optional.of(targetCard));

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> cardService.transferBetweenCards(1L, 2L, BigDecimal.valueOf(500), user.getId()));

        // В CardServiceImpl текст: "Insufficient balance"
        assertEquals("Insufficient balance", ex.getMessage());
    }

    @Test
    void testTransferBetweenCards_blockedCard() {
        Card targetCard = Card.builder()
                .id(2L)
                .balance(BigDecimal.valueOf(50))
                .status(CardStatus.BLOCKED)
                .expiryDate(LocalDate.now().plusYears(1)) // <- обязательно
                .build();
        when(cardRepository.findById(1L)).thenReturn(Optional.of(card));
        when(cardRepository.findById(2L)).thenReturn(Optional.of(targetCard));

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> cardService.transferBetweenCards(1L, 2L, BigDecimal.valueOf(50), user.getId()));

        assertEquals("Source card inactive or expired", ex.getMessage());
    }

    @Test
    void testTransferBetweenCards_sameCard() {
        when(cardRepository.findById(1L)).thenReturn(Optional.of(card));

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> cardService.transferBetweenCards(1L, 1L, BigDecimal.valueOf(50), user.getId()));

        assertEquals("Cannot transfer to the same card", ex.getMessage());
    }

    @Test
    void testCreateCard_userNotFound() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> cardService.createCard(99L, "Alice"));

        assertEquals("User not found", ex.getMessage());
    }
}
