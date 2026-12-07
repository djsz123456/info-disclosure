package org.wlw.info.service.impl;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.wlw.info.entity.IfComplianceDetail;
import org.wlw.info.entity.IfComplianceRule;
import org.wlw.info.entity.IfComplianceTask;
import org.wlw.info.entity.IfDisclosureData;
import org.wlw.info.mapper.IfComplianceDetailMapper;
import org.wlw.info.mapper.IfComplianceRuleMapper;
import org.wlw.info.mapper.IfComplianceTaskMapper;
import org.wlw.info.service.IfComplianceService;
import org.springframework.stereotype.Service;
import jakarta.annotation.Resource;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class IfComplianceServiceImpl implements IfComplianceService {

    @Resource
    private IfComplianceTaskMapper taskMapper;
    @Resource
    private IfComplianceDetailMapper detailMapper;
    @Resource
    private IfComplianceRuleMapper ruleMapper;

    @Override
    public IfComplianceTask executeCheck(Long orgId, IfDisclosureData data, String taskName) {
        //1.新建检查任务，初始满分100
        IfComplianceTask task = new IfComplianceTask();
        task.setOrgId(orgId);
        task.setTaskName(taskName);
        task.setTaskStatus(0);
        task.setTotalScore(100);
        task.setCreateTime(LocalDateTime.now());
        taskMapper.insert(task);
        Long taskId = task.getId();

        List<IfComplianceDetail> detailList = new ArrayList<>();
        LambdaQueryWrapper<IfComplianceRule> ruleWapper = new LambdaQueryWrapper<>();
        ruleWapper.eq(IfComplianceRule::getEnable, 1);
        List<IfComplianceRule> ruleList = ruleMapper.selectList(ruleWapper);

        //2.逐条规则校验，扣分、生成整改建议
        for (IfComplianceRule rule : ruleList) {
            IfComplianceDetail detail = checkSingleRule(rule, data);
            if(detail != null){
                detail.setTaskId(taskId);
                detailList.add(detail);
                //总分减去扣分值
                task.setTotalScore(task.getTotalScore() - detail.getDeductScore());
            }
        }
        //批量插入扣分明细
        if(!detailList.isEmpty()){
            for (IfComplianceDetail detail : detailList) {
                detailMapper.insert(detail);
            }
        }
        task.setTaskStatus(1);
        task.setCheckTime(LocalDateTime.now());
        taskMapper.updateById(task);
        return task;
    }

    /**
     * 单条规则校验，返回扣分记录，无违规返回null
     */
    private IfComplianceDetail checkSingleRule(IfComplianceRule rule, IfDisclosureData data){
        String ruleCode = rule.getRuleCode();
        IfComplianceDetail detail = new IfComplianceDetail();
        detail.setCheckDimension(rule.getCheckDimension());
        detail.setFieldName(rule.getFieldName());
        detail.setDeductScore(rule.getDeductScore());

        switch (ruleCode){
            case "R001":
                //必填缺失：实缴资本
                if(data.getPaidCapital() == null || data.getPaidCapital().trim().isEmpty()){
                    detail.setFieldDesc("实缴资本");
                    detail.setOriginalValue("空");
                    detail.setSuggestion("请补充填写'实缴资本'字段");
                    return detail;
                }
                break;
            case "R002":
                //收益率畸高>15%
                if(data.getExpectedYield() != null && data.getExpectedYield().compareTo(new java.math.BigDecimal("15")) > 0){
                    detail.setFieldDesc("预期收益率");
                    detail.setOriginalValue(data.getExpectedYield().toString());
                    detail.setSuggestion("预期收益率过高，请核查披露数据真实性，调整至合理区间");
                    return detail;
                }
                break;
            case "R003":
                //逾期披露：报告期假设202512，超过30天
                if(data.getDiscloseDate() == null || data.getDiscloseDate().isBefore(LocalDate.now().minusDays(30))){
                    detail.setFieldDesc("披露日期");
                    detail.setOriginalValue(data.getDiscloseDate()==null?"空":data.getDiscloseDate().toString());
                    detail.setSuggestion("存在逾期未披露，请尽快完成信息披露工作");
                    return detail;
                }
                break;
            case "R004":
                //实缴资本格式错误
                if(data.getPaidCapital() != null && !data.getPaidCapital().matches("^\\d+(\\.\\d+)?$")){
                    detail.setFieldDesc("实缴资本");
                    detail.setOriginalValue(data.getPaidCapital());
                    detail.setSuggestion("实缴资本格式错误，请填写规范数字");
                    return detail;
                }
                break;
        }
        return null;
    }

    @Override
    public void exportReport(Long taskId) {
        // 集成POI导出Word / iText导出PDF，这里预留接口，后续补文件流
    }

    @Override
    public List<IfComplianceTask> getOrgRank() {
        LambdaQueryWrapper<IfComplianceTask> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByDesc(IfComplianceTask::getTotalScore);
        return taskMapper.selectList(wrapper);
    }
}