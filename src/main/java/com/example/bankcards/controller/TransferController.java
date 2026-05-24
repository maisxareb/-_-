package com.example.bankcards.controller;

import com.example.bankcards.dto.PageResponse;
import com.example.bankcards.dto.request.TransferRequest;
import com.example.bankcards.dto.response.TransferResponse;
import com.example.bankcards.entity.User;
import com.example.bankcards.service.TransferService;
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
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/transfers")
@RequiredArgsConstructor
@Tag(name = "Transfers", description = "Money transfer endpoints")
@SecurityRequirement(name = "Bearer Authentication")
public class TransferController {

    private final TransferService transferService;

    @PostMapping
    @Operation(summary = "Transfer money between own cards")
    public ResponseEntity<TransferResponse> transfer(
            @Valid @RequestBody TransferRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {

        Long userId = extractUserId(userDetails);
        log.info("User {} initiating transfer from card {} to card {}",
                userId, request.getFromCardId(), request.getToCardId());
        return ResponseEntity.ok(transferService.transferBetweenOwnCards(userId, request));
    }

    @GetMapping
    @Operation(summary = "Get user's transfer history with pagination")
    public ResponseEntity<PageResponse<TransferResponse>> getUserTransfers(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "transferDate") String sortBy,
            @RequestParam(defaultValue = "desc") String direction) {

        Long userId = extractUserId(userDetails);
        Sort.Direction sortDirection = Sort.Direction.fromString(direction);
        PageRequest pageRequest = PageRequest.of(page, size, Sort.by(sortDirection, sortBy));

        Page<TransferResponse> transfers = transferService.getUserTransfers(userId, pageRequest);

        return ResponseEntity.ok(PageResponse.<TransferResponse>builder()
                .content(transfers.getContent())
                .pageNumber(transfers.getNumber())
                .pageSize(transfers.getSize())
                .totalElements(transfers.getTotalElements())
                .totalPages(transfers.getTotalPages())
                .first(transfers.isFirst())
                .last(transfers.isLast())
                .build());
    }

    @GetMapping("/{transferId}")
    @Operation(summary = "Get transfer by ID")
    public ResponseEntity<TransferResponse> getTransferById(
            @PathVariable Long transferId,
            @AuthenticationPrincipal UserDetails userDetails) {

        Long userId = extractUserId(userDetails);
        boolean isAdmin = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));

        return ResponseEntity.ok(transferService.getTransferById(transferId, userId, isAdmin));
    }

    private Long extractUserId(UserDetails userDetails) {
        if (userDetails instanceof User) {
            return ((User) userDetails).getId();
        }
        log.warn("UserDetails is not of type User, actual type: {}", userDetails.getClass().getName());

        throw new IllegalStateException("UserDetails is not of type User. Authentication principal must be our custom User entity.");
    }
}