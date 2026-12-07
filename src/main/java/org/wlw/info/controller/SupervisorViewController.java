package org.wlw.info.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.wlw.info.common.BusinessException;
import org.wlw.info.common.LoginUser;
import org.wlw.info.common.Result;
import org.wlw.info.common.UserContext;
import org.wlw.info.dto.NotDisclosedVO;
import org.wlw.info.dto.OrgRankVO;
import org.wlw.info.dto.PageResult;
import org.wlw.info.dto.RuleHitStatVO;
import org.wlw.info.dto.SupervisorOverviewVO;
import org.wlw.info.service.SupervisorViewService;

import java.util.List;

/**
 * 监管视图接口（/api/supervisor，仅监管员）
 *
 * <p>鉴权：/api/supervisor/** 已加入 JwtAuthInterceptor（游客 401）；
 * 本类所有方法仅监管员（REGULATOR）可调用，机构管理员返回 403。</p>
 */
@RestController
@RequestMapping("/api/supervisor")
@RequiredArgsConstructor
public class SupervisorViewController {

    private final SupervisorViewService supervisorViewService;

    /** 全景概览（指标卡 + 饼图 + 趋势） */
    @GetMapping("/overview")
    public Result<SupervisorOverviewVO> overview(
            @RequestParam(required = false) Long batchId,
            @RequestParam(required = false) String startTime,
            @RequestParam(required = false) String endTime) {
        checkSupervisor();
        return Result.success(supervisorViewService.overview(batchId, startTime, endTime));
    }

    /** 机构合规排行分页 */
    @GetMapping("/org/rank")
    public Result<PageResult<OrgRankVO>> orgRank(
            @RequestParam(required = false) Long batchId,
            @RequestParam(required = false) Long templateId,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize) {
        checkSupervisor();
        return Result.success(supervisorViewService.orgRank(batchId, templateId, pageNum, pageSize));
    }

    /** 规则命中排行（TopN） */
    @GetMapping("/rule/hit-rank")
    public Result<List<RuleHitStatVO>> ruleHitRank(
            @RequestParam(required = false) Long batchId,
            @RequestParam(defaultValue = "10") Integer topN) {
        checkSupervisor();
        return Result.success(supervisorViewService.ruleHitRank(batchId, topN));
    }

    /** 未披露/异常机构列表 */
    @GetMapping("/org/not-disclosed")
    public Result<PageResult<NotDisclosedVO>> notDisclosed(
            @RequestParam(required = false) Long batchId,
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize) {
        checkSupervisor();
        return Result.success(supervisorViewService.notDisclosed(batchId, pageNum, pageSize));
    }

    /** 仅监管员（REGULATOR）可访问，否则 403 */
    private void checkSupervisor() {
        LoginUser loginUser = UserContext.get();
        if (loginUser == null) {
            throw new BusinessException(401, "未登录或登录已过期");
        }
        if (!"REGULATOR".equals(loginUser.getRole())) {
            throw new BusinessException(403, "无权限访问，仅监管员可查看监管视图");
        }
    }
}
