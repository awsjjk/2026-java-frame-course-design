package com.petcare.user.model.vo;

public class LoginVO {

    private String token;
    private UserSimpleVO user;

    public LoginVO() {
    }

    public LoginVO(String token, UserSimpleVO user) {
        this.token = token;
        this.user = user;
    }

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public UserSimpleVO getUser() {
        return user;
    }

    public void setUser(UserSimpleVO user) {
        this.user = user;
    }
}
