package com.example.maphub.services;

import com.example.maphub.entities.otc.OneTimeCode;
import com.example.maphub.repositories.OneTimeCodeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;

import static com.example.maphub.Consts.INVALID;

@Service
@Transactional
public class OTCService {
    private final OneTimeCodeRepository repo;
    private final ProxyAPIService proxyAPIService;

    public OTCService(OneTimeCodeRepository repo, ProxyAPIService proxyAPIService) {
        this.repo = repo;
        this.proxyAPIService = proxyAPIService;
    }

    public String isValidCode(String uuid, int code){
            return (String) repo.findByUuidAndCode(uuid, code)
                    .map(otc -> {
                        if (LocalDateTime.now().isBefore(otc.getExpiry())) {
                            String purpose = otc.getPurpose();
                            repo.delete(otc);
                            return purpose;
                        }
                        return false;
                    })
                    .orElse(INVALID);
    }

    //Creates a one timeCode, Stores it in the DB and sends to the players MC account.
    @Transactional
    public Integer createOneTimeCode(String uuid, String purpose)
    {
        repo.deleteByUuid(uuid);
        OneTimeCode c = new OneTimeCode();
        c.setUuid(uuid);
        c.setPurpose(purpose);
        c.setExpiry(LocalDateTime.now().plusMinutes(15));
        int code = new SecureRandom().nextInt(100000,999999);
        c.setCode(code);
        boolean success = proxyAPIService.sendOTC(uuid,c.getCode());
        if (!success){
            throw new RuntimeException("Unable to send OTC");
        }
        repo.save(c);
        return  code;
    }
}
