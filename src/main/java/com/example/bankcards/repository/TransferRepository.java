package com.example.bankcards.repository;

import com.example.bankcards.entity.Transfer;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface TransferRepository extends JpaRepository<Transfer, Long> {

    Page<Transfer> findByFromCardIdOrToCardId(Long fromCardId, Long toCardId, Pageable pageable);

    @Query("SELECT DISTINCT t FROM Transfer t " +
            "LEFT JOIN FETCH t.fromCard f " +
            "LEFT JOIN FETCH t.toCard " +
            "WHERE f.user.id = :userId OR t.toCard.user.id = :userId")
    Page<Transfer> findByUserId(@Param("userId") Long userId, Pageable pageable);

    @Query("SELECT t FROM Transfer t WHERE t.fromCard.id = :cardId OR t.toCard.id = :cardId")
    List<Transfer> findByCardId(@Param("cardId") Long cardId);

    @Query("SELECT t FROM Transfer t WHERE t.transferDate BETWEEN :start AND :end")
    List<Transfer> findByTransferDateBetween(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);
}