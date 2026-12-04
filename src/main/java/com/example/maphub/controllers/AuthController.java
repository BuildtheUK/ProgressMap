package com.example.maphub.controllers;
import com.example.maphub.PasswordUtil;
import com.example.maphub.entities.*;
import com.example.maphub.entities.otc.NewOTCRequest;
import com.example.maphub.entities.otc.ResetPasswordRequest;
import com.example.maphub.entities.otc.VerificationRequest;
import com.example.maphub.entities.otc.VerificationResponse;
import com.example.maphub.services.OTCService;
import com.example.maphub.services.PasswordValidationService;
import com.example.maphub.services.ProxyAPIService;
import com.example.maphub.services.UserService;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

import static com.example.maphub.Consts.*;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final UserService userService;
    private final OTCService otcService;
    private final PasswordValidationService passwordValidationService;
    private final ProxyAPIService proxyAPIService;

    public AuthController(UserService service, OTCService otcservice, PasswordValidationService passwordValidationService, ProxyAPIService proxyAPIService) {
        this.userService = service;
        this.otcService = otcservice;
        this.passwordValidationService = passwordValidationService;
        this.proxyAPIService = proxyAPIService;
    }

    @PostMapping("/newOTC")
    public ResponseEntity<?> newOTC(@RequestBody NewOTCRequest request){
        String uuid = proxyAPIService.getUuid(request.username);
        if (uuid.isEmpty() || !userService.userExists(uuid)){
            return ResponseEntity.badRequest().body("Invalid username");

        }
        otcService.createOneTimeCode(uuid,request.purpose);
        return ResponseEntity.ok().body("New OTC created");
    }

    @PostMapping("/reset-password")
    public ResponseEntity<?> resetPassword( @RequestBody ResetPasswordRequest request) {
        String uuid = proxyAPIService.getUuid(request.username);
        if (uuid.isEmpty()) {
            return ResponseEntity.badRequest().body("Invalid user");
        }

        List<String> passwordErrors = passwordValidationService.validate(request.newPassword);
        if (!passwordErrors.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("errors", passwordErrors));
        }
        int code = userService.createPasswordResetRequest(uuid, request.newPassword);
        return ResponseEntity.ok(Map.of("code",code));
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody LoginUser user) {
        String uuid = proxyAPIService.getUuid(user.username);

        if (uuid.isEmpty()){
            return ResponseEntity.badRequest().body("Player hasn't logged onto btuk.org");
        }

        if(userService.userAccountIsActivated(uuid))
        {
            return ResponseEntity
                    .badRequest()
                    .body("Account already exists");
        }
        List<String> passwordErrors = passwordValidationService.validate(user.password);
        if(!passwordErrors.isEmpty()){
            return ResponseEntity.badRequest().body(passwordErrors);
        }
        userService.deleteByUuid(uuid);
        userService.register(uuid, PasswordUtil.hash(user.password));
        int code = otcService.createOneTimeCode(uuid,REGISTER);
        return ResponseEntity.ok(Map.of("Code",code));
    }

    //still need OTC, should look more like //progressmap verify OTC
    //otherwise attack possible where someone is streaming. they hit create account and someone else tries to create an account with their user just after
    //when /verify is ran it would verify the most recent. This is not what is wanted intended behaviour probably should be to verify the most recent only if
    //the codes match otherwise give an error. There is an option to allow multiple requests to be active but then when do they get cleaned from the DB because can't
    //do it by user
    @PostMapping("/verify_account")
    public ResponseEntity<?> verify(@RequestBody VerificationRequest request){
        String purpose = otcService.isValidCode(request.uuid,request.OTC);
        if (purpose.equals(INVALID)){
            return ResponseEntity.badRequest().body(Map.of("Message","Invalid or Expired Code"));
        }
        if (purpose.equals(RESET)){
            String password = userService.getResetPassword(request.uuid, request.OTC);
            if(password == null){
                return ResponseEntity.badRequest().body(Map.of("Message","Invalid or Expired Code"));
            }
            userService.updatePassword(request.uuid,password);
            return ResponseEntity.ok(Map.of("Message","Account verified! login into your account here:","link", "https://progress.buildtheuk.org/login"));
        }else if (purpose.equals(REGISTER)){
            userService.verifyUser(request.uuid);
            return ResponseEntity.ok(Map.of("Message","Account verified! login into your account here:","link", "https://progress.buildtheuk.org/login"));
        }
        return ResponseEntity.ok(Map.of("Message", "Verification received. Invalid action requested","link",""));

    }


    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginObject request, HttpSession session) {
        String uuid = proxyAPIService.getUuid(request.username);
        User user = userService.login(uuid, request.password);

        return logInUser(user,session);

    }

    public ResponseEntity<?> logInUser(User user, HttpSession session){
        if (user == null) {
            return ResponseEntity.status(401).body("Invalid credentials");
        }
        if (!user.isVerified())
        {
            return ResponseEntity.status(401).body("Account not verified");
        }

        createAuthenticatedSession(user.getUuid(),session);
        System.out.println("SESSION ID (login): " + session.getId());
        return ResponseEntity.ok("Logged in");
    }

    @PostMapping("/logout")
    public ResponseEntity<?> logout(HttpSession session) {
        session.invalidate();
        return ResponseEntity.ok("Logged out");
    }



    private void createAuthenticatedSession(String uuid, HttpSession session) {


        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(
                        uuid,
                        null,
                        java.util.Collections.emptyList()
                );

        SecurityContextHolder.getContext().setAuthentication(auth);
        session.setAttribute("SPRING_SECURITY_CONTEXT",
                SecurityContextHolder.getContext());
        session.setAttribute("uuid", uuid);

    }


}
