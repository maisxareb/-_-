package com.example.bankcards.controller;

import com.example.bankcards.dto.PageResponse;
import com.example.bankcards.dto.request.CardRequest;
import com.example.bankcards.dto.request.CardStatusUpdateRequest;
import com.example.bankcards.dto.response.CardResponse;
import com.example.bankcards.entity.User;
import com.example.bankcards.service.BankCardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/cards")
@RequiredArgsConstructor
@Tag(name = "Cards", description = "Bank card management endpoints")
@SecurityRequirement(name = "Bearer Authentication")
public class CardController {

    private final BankCardService bankCardService;

    @GetMapping
    @Operation(summary = "Get user's cards with pagination")
    public ResponseEntity<PageResponse<CardResponse>> getUserCards(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String direction) {

        Long userId = extractUserId(userDetails);
        Sort.Direction sortDirection = Sort.Direction.fromString(direction);
        PageRequest pageRequest = PageRequest.of(page, size, Sort.by(sortDirection, sortBy));

        Page<CardResponse> cards = bankCardService.getUserCards(userId, pageRequest);

        return ResponseEntity.ok(PageResponse.<CardResponse>builder()
                .content(cards.getContent())
                .pageNumber(cards.getNumber())
                .pageSize(cards.getSize())
                .totalElements(cards.getTotalElements())
                .totalPages(cards.getTotalPages())
                .first(cards.isFirst())
                .last(cards.isLast())
                .build());
    }

    @GetMapping("/{cardId}")
    @Operation(summary = "Get card by ID")
    public ResponseEntity<CardResponse> getCardById(
            @PathVariable Long cardId,
            @AuthenticationPrincipal UserDetails userDetails) {

        Long userId = extractUserId(userDetails);
        boolean isAdmin = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));

        return ResponseEntity.ok(bankCardService.getCardById(cardId, userId, isAdmin));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Create new card (Admin only)")
    public ResponseEntity<CardResponse> createCard(
            @Valid @RequestBody CardRequest request,
            @RequestParam Long userId) {

        return ResponseEntity.ok(bankCardService.createCard(userId, request));
    }

    @PatchMapping("/{cardId}/status")
    @Operation(summary = "Update card status")
    public ResponseEntity<CardResponse> updateCardStatus(
            @PathVariable Long cardId,
            @Valid @RequestBody CardStatusUpdateRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {

        Long userId = extractUserId(userDetails);
        boolean isAdmin = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));

        return ResponseEntity.ok(bankCardService.updateCardStatus(cardId, request, userId, isAdmin));
    }

    @DeleteMapping("/{cardId}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Delete card (Admin only)")
    public ResponseEntity<Void> deleteCard(
            @PathVariable Long cardId,
            @AuthenticationPrincipal UserDetails userDetails) {

        Long userId = extractUserId(userDetails);
        log.info("Admin user {} deleting card {}", userId, cardId);
        bankCardService.deleteCard(cardId, userId, true);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/admin/all")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Get all cards (Admin only)")
    public ResponseEntity<PageResponse<CardResponse>> getAllCards(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        PageRequest pageRequest = PageRequest.of(page, size);
        Page<CardResponse> cards = bankCardService.getAllCards(pageRequest);

        return ResponseEntity.ok(PageResponse.<CardResponse>builder()
                .content(cards.getContent())
                .pageNumber(cards.getNumber())
                .pageSize(cards.getSize())
                .totalElements(cards.getTotalElements())
                .totalPages(cards.getTotalPages())
                .first(cards.isFirst())
                .last(cards.isLast())
                .build());
    }

    private Long extractUserId(UserDetails userDetails) {
        if (userDetails instanceof User) {
            return ((User) userDetails).getId();
        }
        throw new IllegalStateException("UserDetails is not of type User. Authentication principal must be our custom User entity.");
    }
}