package com.upi.api.controller;

import com.upi.api.dto.CreateUpiIdRequest;
import com.upi.api.dto.UpiIdResponse;
import com.upi.application.upi.UpiIdService;
import com.upi.domain.upi.UpiId;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/upi-ids")
@Tag(name = "UPI ID", description = "Register a Virtual Payment Address for the authenticated user")
public class UpiIdController {

    private final UpiIdService upiIdService;

    public UpiIdController(UpiIdService upiIdService) {
        this.upiIdService = upiIdService;
    }

    @PostMapping
    public ResponseEntity<UpiIdResponse> register(@Valid @RequestBody CreateUpiIdRequest request,
                                                   Authentication authentication) {
        UUID userId = (UUID) authentication.getPrincipal();
        UpiId upiId = upiIdService.register(userId, request.vpa());
        return ResponseEntity.ok(new UpiIdResponse(
                upiId.getId().toString(), upiId.getVpa(), upiId.isActive()));
    }
}
