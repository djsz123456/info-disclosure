package org.wlw.info.controller;
import org.wlw.info.entity.IfComplianceTask;
import org.wlw.info.entity.IfDisclosureData;
import org.wlw.info.service.IfComplianceService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletResponse;
import java.util.List;

@RestController
@RequestMapping("/ifCompliance")
public class IfComplianceController {

    @Resource
    private IfComplianceService complianceService;

    /**
     * 启动合规检查
     */
    @PostMapping("/runCheck")
    public IfComplianceTask runCheck(@RequestBody IfDisclosureData disclosureData,
                                     @RequestParam Long orgId,
                                     @RequestParam String taskName){
        return complianceService.executeCheck(orgId, disclosureData, taskName);
    }

    /**
     * 获取机构合规排名（管理端）
     */
    @GetMapping("/rank")
    public List<IfComplianceTask> getRank(){
        return complianceService.getOrgRank();
    }

    /**
     * 导出合规报告
     */
    @GetMapping("/export")
    public void exportReport(@RequestParam Long taskId, HttpServletResponse response){
        complianceService.exportReport(taskId);
    }
}