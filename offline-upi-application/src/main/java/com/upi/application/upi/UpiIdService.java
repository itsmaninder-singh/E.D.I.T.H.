package com.upi.application.upi;

import com.upi.domain.exception.VpaAlreadyRegisteredException;
import com.upi.domain.ports.out.UpiIdRepositoryPort;
import com.upi.domain.upi.UpiId;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class UpiIdService {

    private final UpiIdRepositoryPort upiIdRepository;

    public UpiIdService(UpiIdRepositoryPort upiIdRepository) {
        this.upiIdRepository = upiIdRepository;
    }

    @Transactional
    public UpiId register(UUID userId, String vpa) {
        if (upiIdRepository.existsByVpa(vpa)) {
            throw new VpaAlreadyRegisteredException(vpa);
        }
        UpiId upiId = UpiId.createFor(userId, vpa);
        return upiIdRepository.save(upiId);
    }
}
