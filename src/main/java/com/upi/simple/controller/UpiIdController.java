package com.upi.simple.controller;

import com.upi.simple.dto.CreateUpiIdRequest;
import com.upi.simple.dto.UpiIdResponse;
import com.upi.simple.entity.UpiId;
import com.upi.simple.service.UpiIdService;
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
        return ResponseEntity.ok(new UpiIdResponse(upiId.getId().toString(), upiId.getVpa(), upiId.isActive()));
    }
}
