package com.example.bankcards.repository;

import com.example.bankcards.entity.BankCard;
import com.example.bankcards.entity.enums.CardStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BankCardRepository extends JpaRepository<BankCard, Long> {
    Page<BankCard> findByUserId(Long userId, Pageable pageable);

    List<BankCard> findByUserId(Long userId);

    Optional<BankCard> findByIdAndUserId(Long id, Long userId);

    Optional<BankCard> findByCardNumberEncrypted(String cardNumberEncrypted);

    @Query("SELECT b FROM BankCard b WHERE b.user.id = :userId AND b.status = :status")
    List<BankCard> findByUserIdAndStatus(@Param("userId") Long userId, @Param("status") CardStatus status);

    boolean existsByIdAndUserId(Long id, Long userId);
}