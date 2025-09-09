package com.example.bankcards.repository;

import com.example.bankcards.entity.Transfer;
import com.example.bankcards.entity.enums.TransferStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;


import java.math.BigDecimal;
import java.time.LocalDateTime;

@Repository
public interface TransferRepository extends JpaRepository<Transfer, Long>, JpaSpecificationExecutor<Transfer> {

    @Query("SELECT t FROM Transfer t WHERE t.fromCard.user.id = :userId OR t.toCard.user.id = :userId")
    Page<Transfer> findByUserId(@Param("userId") Long userId, Pageable pageable);

    @Query("SELECT t FROM Transfer t WHERE t.fromCard.id = :cardId OR t.toCard.id = :cardId")
    Page<Transfer> findByCardId(@Param("cardId") Long cardId, Pageable pageable);

    Page<Transfer> findByFromCardId(Long fromCardId, Pageable pageable);

    Page<Transfer> findByToCardId(Long toCardId, Pageable pageable);

    @Query("SELECT t FROM Transfer t WHERE t.timestamp BETWEEN :startDate AND :endDate " +
            "AND (t.fromCard.user.id = :userId OR t.toCard.user.id = :userId)")
    Page<Transfer> findByUserIdAndPeriod(@Param("userId") Long userId,
                                         @Param("startDate") LocalDateTime startDate,
                                         @Param("endDate") LocalDateTime endDate,
                                         Pageable pageable);

    Page<Transfer> findByStatus(TransferStatus status, Pageable pageable);

    @Query("SELECT t FROM Transfer t WHERE t.amount >= :minAmount " +
            "AND (t.fromCard.user.id = :userId OR t.toCard.user.id = :userId)")
    Page<Transfer> findByUserIdAndMinAmount(@Param("userId") Long userId,
                                            @Param("minAmount") BigDecimal minAmount,
                                            Pageable pageable);

    @Query("SELECT t FROM Transfer t WHERE (t.fromCard.user.id = :userId OR t.toCard.user.id = :userId) AND t.status = :status")
    Page<Transfer> findByUserIdAndStatus(@Param("userId") Long userId,
                                         @Param("status") TransferStatus status,
                                         Pageable pageable);
}