package org.wlw.info.service;
import org.wlw.info.entity.IfComplianceTask;
import org.wlw.info.entity.IfDisclosureData;
import java.util.List;

public interface IfComplianceService {
    /**
     * 执行合规检查，自动计算总分、生成扣分明细、整改建议
     * @param orgId 机构ID
     * @param disclosureData 披露原始数据
     * @param taskName 任务名称
     * @return 合规任务
     */
    IfComplianceTask executeCheck(Long orgId, IfDisclosureData disclosureData, String taskName);

    /**
     * 导出报告（返回文件流，前端下载PDF/Word）
     * @param taskId 任务ID
     */
    void exportReport(Long taskId);

    /**
     * 获取机构合规排名（管理端）
     */
    List<IfComplianceTask> getOrgRank();
}