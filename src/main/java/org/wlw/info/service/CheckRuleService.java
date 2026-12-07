package org.wlw.info.service;

import com.baomidou.mybatisplus.extension.service.IService;
import org.wlw.info.dto.CheckExecuteRequest;
import org.wlw.info.dto.CheckRuleVO;
import org.wlw.info.dto.PageResult;
import org.wlw.info.entity.CheckRule;
import org.wlw.info.entity.SysInstitution;

import java.util.List;

public interface CheckRuleService extends IService<CheckRule> {

    /** 分页条件查询（公开） */
    PageResult<CheckRuleVO> list(Integer pageNum, Integer pageSize, String templateName, Long institutionId, Integer status);

    /** 详情（公开） */
    CheckRuleVO detail(Long id);

    /** 执行合规检查并保存（机构管理员/监管员专属） */
    CheckRuleVO execute(CheckExecuteRequest request, String operator);

    /** 删除（机构管理员/监管员专属） */
    void delete(Long id);

    /** 可检查机构列表（公开，供下拉选择） */
    List<SysInstitution> institutions();
}
