package com.petcare.user.service;

import com.petcare.common.result.PageResult;
import com.petcare.user.model.dto.StaffCreateDTO;
import com.petcare.user.model.vo.UserSimpleVO;

import java.util.List;

public interface UserService {

    UserSimpleVO createStaff(StaffCreateDTO dto);

    PageResult<UserSimpleVO> listUsers(String roleCode, String keyword, Integer status, long pageNum, long pageSize);

    List<UserSimpleVO> listDoctors();

    void updateUserStatus(Long userId, Integer status);
}
