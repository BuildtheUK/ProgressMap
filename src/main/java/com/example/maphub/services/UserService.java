package com.example.maphub.services;

import com.example.maphub.PasswordUtil;
import com.example.maphub.Roles;
import com.example.maphub.entities.User;
import com.example.maphub.entities.otc.PasswordReset;
import com.example.maphub.repositories.ResetPasswordRepo;
import com.example.maphub.repositories.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

import static com.example.maphub.Consts.INVALID;
import static com.example.maphub.Consts.RESET;

@Service
@Transactional
public class UserService {

    private final UserRepository repo;
    private final ProxyAPIService proxyAPIService;
    private final ResetPasswordRepo resetPasswordRepo;
    private final OTCService oTCService;

    public UserService(UserRepository repo, ProxyAPIService proxyAPIService, ResetPasswordRepo resetPasswordRepo, OTCService oTCService) {
        this.repo = repo;
        this.proxyAPIService = proxyAPIService;
        this.resetPasswordRepo = resetPasswordRepo;
        this.oTCService = oTCService;
    }

    public void register(String uuid, String hashedPassword) {

        User user = new User();
        user.setUuid(uuid);
        user.setPassword(hashedPassword);
        user.setVerified(false);
        user.setRole(proxyAPIService.getPlayerRole(uuid));

        repo.save(user);
    }

    public User login(String uuid, String password) {
        User resp =repo.findByUuid(uuid)
                .filter(user -> PasswordUtil.verify(password, user.getPassword()))
                .orElse(null);
        if (resp != null){
            updateRole(uuid);
        }
        return resp;
    }

    private void updateRole(String uuid){
        repo.updateRoleByUuid(uuid, proxyAPIService.getPlayerRole(uuid));
    }

    public User findByUuid(String uuid){
        return  repo.findByUuid(uuid).orElse(null);
    }

    public boolean userExists(String uuid){
        return repo.findByUuid(uuid).isPresent();
    }

    public boolean userAccountIsActivated(String uuid) {return repo.findByUuid(uuid).filter(User::isVerified).isPresent();}

    public void verifyUser(String uuid) {
            repo.findByUuid(uuid).ifPresent(user -> {
                user.setVerified(true);
                repo.save(user);
            });
    }

    public int createPasswordResetRequest(String uuid, String password){
        resetPasswordRepo.deleteByUuid(uuid);
        PasswordReset p = new PasswordReset();
        p.setUuid(uuid);
        p.setHashedPassword(PasswordUtil.hash(password));
        int code = oTCService.createOneTimeCode(uuid,RESET);

        p.setCode(code);
        resetPasswordRepo.save(p);
        return  code;
    }

    public void updatePassword(String uuid, String password){
        String hashed = PasswordUtil.hash(password);
        repo.updatePasswordByUuid(uuid,hashed);
    }

    public void updatePasswordReset(String uuid,String hashed){
        repo.updatePasswordByUuid(uuid,hashed);
    }

    public void deleteByUuid(String uuid){
        repo.deleteByUuid(uuid);
    }
    public Roles getRole (String uuid){
        return repo.findByUuid(uuid).get().getRole(); //TODO: make robust
    }

    public String getResetPassword(String uuid, int code){
        return resetPasswordRepo.getPasswordResetByUuidAndCode(uuid,code)
                .map(otc -> {
                        String hashed = otc.getHashed();
                        resetPasswordRepo.delete(otc);
                        return hashed;
                })
                .orElse(null);

    }
}