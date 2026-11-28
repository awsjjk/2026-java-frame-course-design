package com.petcare.user.service;

import com.petcare.user.model.dto.LoginDTO;
import com.petcare.user.model.dto.RegisterDTO;
import com.petcare.user.model.vo.LoginVO;
import com.petcare.user.model.vo.UserSimpleVO;

public interface AuthService {

    UserSimpleVO register(RegisterDTO dto);

    LoginVO login(LoginDTO dto);

    UserSimpleVO me(Long userId);
}
