package com.example.bankcards.repository;

import com.example.bankcards.entity.Card;
import com.example.bankcards.entity.enums.CardStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CardRepository extends JpaRepository<Card, Long>, JpaSpecificationExecutor<Card> {

    // Найти все карты пользователя с пагинацией
    Page<Card> findByUserId(Long userId, Pageable pageable);

    // Проверить принадлежит ли карта пользователю
    boolean existsByIdAndUserId(Long cardId, Long userId);

    // Найти карту по ID и пользователю
    Optional<Card> findByIdAndUserId(Long cardId, Long userId);

    // Поиск карт пользователя по имени держателя (с пагинацией)
    @Query("SELECT c FROM Card c WHERE c.user.id = :userId AND c.cardHolder ILIKE %:searchTerm%")
    Page<Card> findByUserIdAndCardHolder(@Param("userId") Long userId,
                                         @Param("searchTerm") String searchTerm,
                                         Pageable pageable);

    // Найти все карты по статусу
    Page<Card> findByStatus(CardStatus status, Pageable pageable); // Исправлено: тип Enum

    // УДАЛЕНО: existsByCardNumber - так как поля cardNumber больше нет

    // Найти карту по зашифрованному номеру
    Optional<Card> findByEncryptedNumber(String encryptedNumber);

    // Новый метод: найти карты пользователя по статусу
    Page<Card> findByUserIdAndStatus(Long userId, CardStatus status, Pageable pageable);
}