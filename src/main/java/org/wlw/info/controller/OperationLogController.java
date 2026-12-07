package org.wlw.info.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.wlw.info.common.Result;
import org.wlw.info.dto.OperationLogVO;
import org.wlw.info.dto.PageResult;
import org.wlw.info.service.OperationLogService;

@RestController
@RequestMapping("/api/system/log")
@RequiredArgsConstructor
public class OperationLogController {

    private final OperationLogService operationLogService;

    @GetMapping("/list")
    public Result<PageResult<OperationLogVO>> list(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String username,
            @RequestParam(required = false) String type) {
        return Result.success(operationLogService.page(pageNum, pageSize, username, type));
    }
}
