package org.wlw.info.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.wlw.info.common.BusinessException;
import org.wlw.info.common.LoginUser;
import org.wlw.info.common.Result;
import org.wlw.info.common.UserContext;
import org.wlw.info.dto.CheckBatchDetailVO;
import org.wlw.info.dto.CheckBatchVO;
import org.wlw.info.dto.CheckIssueVO;
import org.wlw.info.dto.CheckLogVO;
import org.wlw.info.dto.CheckOverviewVO;
import org.wlw.info.dto.CheckStartRequest;
import org.wlw.info.dto.CheckStartVO;
import org.wlw.info.dto.PageResult;
import org.wlw.info.dto.RuleHitStatVO;
import org.wlw.info.service.CheckEngineService;
import org.wlw.info.service.OperationLogService;

import java.util.List;

/**
 * 合规检查引擎接口（/api/engine）
 *
 * <p>鉴权说明（与 WebConfig 拦截器配合，/api/engine/** 强制登录，游客 401）：
 * <ul>
 *   <li>POST /start —— 监管员（REGULATOR）发起，否则 403</li>
 *   <li>GET /batch/list、/batch/detail、/result/issues —— 登录即可；机构管理员在 Service 层限本机构</li>
 *   <li>GET /rule/hit-stats、/log/list —— 监管员专属</li>
 * </ul>
 */
@RestController
@RequestMapping("/api/engine")
@RequiredArgsConstructor
public class CheckEngineController {

    private static final String REGULATOR = "REGULATOR";

    private final CheckEngineService checkEngineService;
    private final OperationLogService operationLogService;

    /** 发起检查（监管员） */
    @PostMapping("/start")
    public Result<CheckStartVO> start(@Valid @RequestBody CheckStartRequest request) {
        requireSupervisor();
        CheckStartVO vo = checkEngineService.start(request);
        operationLogService.saveLog(currentUsername(), "ENGINE_START",
                "发起合规检查(模板ID:" + request.getTemplateId() + ",批次:" + vo.getBatchNo() + ")");
        return Result.success(vo);
    }

    /** 批次分页（监管员全量 / 机构管理员本机构） */
    @GetMapping("/batch/list")
    public Result<PageResult<CheckBatchVO>> batchList(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String batchNo,
            @RequestParam(required = false) String templateName,
            @RequestParam(required = false) Integer status) {
        requireLogin();
        return Result.success(checkEngineService.batchList(pageNum, pageSize, batchNo, templateName, status));
    }

    /** 批次详情：概览 + 机构结果分页（机构管理员限本机构） */
    @GetMapping("/batch/detail")
    public Result<CheckBatchDetailVO> batchDetail(
            @RequestParam Long batchId,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize) {
        requireLogin();
        return Result.success(checkEngineService.batchDetail(batchId, pageNum, pageSize));
    }

    /** 问题项列表（机构管理员限本机构） */
    @GetMapping("/result/issues")
    public Result<List<CheckIssueVO>> resultIssues(@RequestParam Long resultId) {
        requireLogin();
        return Result.success(checkEngineService.resultIssues(resultId));
    }

    /** 规则命中统计（监管员） */
    @GetMapping("/rule/hit-stats")
    public Result<List<RuleHitStatVO>> ruleHitStats(
            @RequestParam Long batchId,
            @RequestParam(defaultValue = "10") Integer topN) {
        requireSupervisor();
        return Result.success(checkEngineService.ruleHitStats(batchId, topN));
    }

    /** 执行日志分页（监管员） */
    @GetMapping("/log/list")
    public Result<PageResult<CheckLogVO>> logList(
            @RequestParam(required = false) Long batchId,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize) {
        requireSupervisor();
        return Result.success(checkEngineService.logList(batchId, pageNum, pageSize));
    }

    /** 首页指标卡片 */
    @GetMapping("/overview")
    public Result<CheckOverviewVO> overview() {
        requireLogin();
        return Result.success(checkEngineService.overview());
    }

    // ==================== 鉴权辅助 ====================

    private void requireLogin() {
        if (UserContext.get() == null) {
            throw new BusinessException(401, "未登录或登录已过期");
        }
    }

    private void requireSupervisor() {
        LoginUser loginUser = UserContext.get();
        if (loginUser == null) {
            throw new BusinessException(401, "未登录或登录已过期");
        }
        if (!REGULATOR.equals(loginUser.getRole())) {
            throw new BusinessException(403, "无权限操作，仅监管员可发起检查/查看分析");
        }
    }

    private String currentUsername() {
        LoginUser loginUser = UserContext.get();
        return loginUser != null ? loginUser.getUsername() : "unknown";
    }
}
