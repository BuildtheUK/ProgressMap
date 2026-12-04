package com.example.maphub.repositories;

import com.example.maphub.entities.otc.OneTimeCode;
import com.example.maphub.entities.otc.PasswordReset;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ResetPasswordRepo extends JpaRepository<PasswordReset, Long> {
    Optional<PasswordReset> getPasswordResetByUuid(String uuid);
    Optional<PasswordReset> getPasswordResetByUuidAndCode(String uuid, Integer code );
    void deleteByUuid(String uuid);
}
