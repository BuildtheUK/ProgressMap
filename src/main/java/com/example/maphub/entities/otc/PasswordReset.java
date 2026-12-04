package com.example.maphub.entities.otc;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name="passwordReset")
public class PasswordReset {
    @Id
    private String uuid;
    private String hashedPassword;
    private Integer code;

    public void setUuid(String uuid){
        this.uuid = uuid;
    }
    public void setHashedPassword(String password){
        this.hashedPassword = password;
    }
    public  void setCode(Integer code){
        this.code = code;
    }
    public Integer getCode(){
        return code;
    }
    public String getHashed(){
        return hashedPassword;
    }
}
