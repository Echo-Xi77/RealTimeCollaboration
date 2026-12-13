package com.example.collab.service;

import com.example.collab.common.PageVO;
import com.example.collab.vo.OperationLogVO;

public interface OperationLogService {
    PageVO<OperationLogVO> page(Long userId, long pageNum, long pageSize);
}
