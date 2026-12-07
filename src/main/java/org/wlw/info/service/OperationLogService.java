package org.wlw.info.service;

import com.baomidou.mybatisplus.extension.service.IService;
import org.wlw.info.dto.OperationLogVO;
import org.wlw.info.dto.PageResult;
import org.wlw.info.entity.OperationLog;

public interface OperationLogService extends IService<OperationLog> {

    void saveLog(String username, String type, String detail);

    PageResult<OperationLogVO> page(int pageNum, int pageSize, String username, String type);
}
