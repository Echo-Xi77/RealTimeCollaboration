package com.example.collab.service;

import com.example.collab.common.PageVO;
import com.example.collab.vo.UserVO;

public interface UserService {
    PageVO<UserVO> page(int pageNum, int pageSize, String keyword);
    void updateStatus(Long operatorId, Long userId, Integer status);
    void updateRole(Long operatorId, Long userId, Long roleId);
}
