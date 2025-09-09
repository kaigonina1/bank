package com.example.bankcards.service;

import com.example.bankcards.entity.Card;
import com.example.bankcards.entity.Transfer;
import com.example.bankcards.entity.enums.CardStatus;
import com.example.bankcards.entity.enums.TransferStatus;
import com.example.bankcards.repository.CardRepository;
import com.example.bankcards.repository.TransferRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class TransferServiceTest {

    @InjectMocks
    private TransferServiceImpl transferService;

    @Mock
    private TransferRepository transferRepository;

    @Mock
    private CardRepository cardRepository;

    @Mock
    private CardService cardService;

    private Card cardFrom;
    private Card cardTo;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);

        cardFrom = Card.builder()
                .id(1L)
                .balance(BigDecimal.valueOf(200))
                .status(CardStatus.ACTIVE)
                .build();

        cardTo = Card.builder()
                .id(2L)
                .balance(BigDecimal.valueOf(50))
                .status(CardStatus.ACTIVE)
                .build();
    }

    @Test
    void transferBetweenOwnCards_success() {
        when(cardService.isCardOwnedByUser(1L, 10L)).thenReturn(true);
        when(cardService.isCardOwnedByUser(2L, 10L)).thenReturn(true);
        when(cardRepository.findById(1L)).thenReturn(Optional.of(cardFrom));
        when(cardRepository.findById(2L)).thenReturn(Optional.of(cardTo));
        when(transferRepository.save(any(Transfer.class))).thenAnswer(inv -> inv.getArgument(0));

        Transfer transfer = transferService.transferBetweenOwnCards(1L, 2L, BigDecimal.valueOf(50), "pay", 10L);

        assertNotNull(transfer);
        assertEquals(TransferStatus.COMPLETED, transfer.getStatus());
        assertEquals(BigDecimal.valueOf(150), cardFrom.getBalance());
        assertEquals(BigDecimal.valueOf(100), cardTo.getBalance());
    }

    @Test
    void transferBetweenOwnCards_insufficientFunds() {
        when(cardService.isCardOwnedByUser(1L, 10L)).thenReturn(true);
        when(cardService.isCardOwnedByUser(2L, 10L)).thenReturn(true);
        when(cardRepository.findById(1L)).thenReturn(Optional.of(cardFrom));
        when(cardRepository.findById(2L)).thenReturn(Optional.of(cardTo));

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> transferService.transferBetweenOwnCards(1L, 2L, BigDecimal.valueOf(500), "pay", 10L));

        assertTrue(ex.getMessage().toLowerCase().contains("insufficient"));
    }

    @Test
    void transferBetweenOwnCards_cardNotOwned() {
        when(cardService.isCardOwnedByUser(1L, 10L)).thenReturn(false);

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> transferService.transferBetweenOwnCards(1L, 2L, BigDecimal.valueOf(10), "pay", 10L));

        assertTrue(ex.getMessage().toLowerCase().contains("not owned"));
    }

    @Test
    void getUserTransfers_delegatesToRepository() {
        Page<Transfer> page = new PageImpl<>(List.of());
        when(transferRepository.findByUserId(eq(10L), any(Pageable.class))).thenReturn(page);

        Page<Transfer> result = transferService.getUserTransfers(10L, Pageable.unpaged());
        assertSame(page, result);
    }

    @Test
    void getCardTransfers_delegatesToRepository() {
        Page<Transfer> page = new PageImpl<>(List.of());
        when(transferRepository.findByCardId(eq(1L), any(Pageable.class))).thenReturn(page);

        Page<Transfer> result = transferService.getCardTransfers(1L, Pageable.unpaged());
        assertSame(page, result);
    }
}
