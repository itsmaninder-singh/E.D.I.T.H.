package com.upi.simple.service;

import com.upi.simple.entity.FavoriteContact;
import com.upi.simple.exception.DuplicateFavoriteContactException;
import com.upi.simple.exception.FavoriteContactNotFoundException;
import com.upi.simple.repository.FavoriteContactRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class FavoriteContactService {

    private final FavoriteContactRepository favoriteContactRepository;

    public FavoriteContactService(FavoriteContactRepository favoriteContactRepository) {
        this.favoriteContactRepository = favoriteContactRepository;
    }

    @Transactional
    public FavoriteContact add(UUID userId, String vpa, String nickname) {
        if (favoriteContactRepository.existsByUserIdAndVpa(userId, vpa)) {
            throw new DuplicateFavoriteContactException(vpa);
        }
        FavoriteContact contact = new FavoriteContact();
        contact.setUserId(userId);
        contact.setVpa(vpa);
        contact.setNickname(nickname);
        return favoriteContactRepository.save(contact);
    }

    public List<FavoriteContact> list(UUID userId) {
        return favoriteContactRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    @Transactional
    public void remove(UUID userId, UUID contactId) {
        FavoriteContact contact = favoriteContactRepository.findByIdAndUserId(contactId, userId)
                .orElseThrow(() -> new FavoriteContactNotFoundException(contactId.toString()));
        favoriteContactRepository.delete(contact);
    }
}
