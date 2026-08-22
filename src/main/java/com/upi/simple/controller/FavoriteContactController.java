package com.upi.simple.controller;

import com.upi.simple.dto.AddFavoriteContactRequest;
import com.upi.simple.dto.FavoriteContactResponse;
import com.upi.simple.entity.FavoriteContact;
import com.upi.simple.service.FavoriteContactService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/contacts")
public class FavoriteContactController {

    private final FavoriteContactService favoriteContactService;

    public FavoriteContactController(FavoriteContactService favoriteContactService) {
        this.favoriteContactService = favoriteContactService;
    }

    @PostMapping
    public ResponseEntity<FavoriteContactResponse> add(@Valid @RequestBody AddFavoriteContactRequest request,
                                                        Authentication authentication) {
        UUID userId = (UUID) authentication.getPrincipal();
        FavoriteContact contact = favoriteContactService.add(userId, request.vpa(), request.nickname());
        return ResponseEntity.ok(toResponse(contact));
    }

    @GetMapping
    public ResponseEntity<List<FavoriteContactResponse>> list(Authentication authentication) {
        UUID userId = (UUID) authentication.getPrincipal();
        List<FavoriteContactResponse> contacts = favoriteContactService.list(userId).stream()
                .map(this::toResponse).toList();
        return ResponseEntity.ok(contacts);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> remove(@PathVariable UUID id, Authentication authentication) {
        UUID userId = (UUID) authentication.getPrincipal();
        favoriteContactService.remove(userId, id);
        return ResponseEntity.noContent().build();
    }

    private FavoriteContactResponse toResponse(FavoriteContact contact) {
        return new FavoriteContactResponse(contact.getId().toString(), contact.getVpa(), contact.getNickname());
    }
}
