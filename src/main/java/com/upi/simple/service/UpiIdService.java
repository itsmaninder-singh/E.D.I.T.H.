package com.upi.simple.service;

import com.upi.simple.entity.UpiId;
import com.upi.simple.exception.VpaAlreadyRegisteredException;
import com.upi.simple.repository.UpiIdRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class UpiIdService {

    private final UpiIdRepository upiIdRepository;

    public UpiIdService(UpiIdRepository upiIdRepository) {
        this.upiIdRepository = upiIdRepository;
    }

    @Transactional
    public UpiId register(UUID userId, String vpa) {
        if (upiIdRepository.existsByVpa(vpa)) {
            throw new VpaAlreadyRegisteredException(vpa);
        }
        UpiId upiId = new UpiId();
        upiId.setUserId(userId);
        upiId.setVpa(vpa);
        return upiIdRepository.save(upiId);
    }
}
