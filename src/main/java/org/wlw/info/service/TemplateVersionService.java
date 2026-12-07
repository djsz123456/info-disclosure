package org.wlw.info.service;

import com.baomidou.mybatisplus.extension.service.IService;
import org.wlw.info.dto.PageResult;
import org.wlw.info.dto.TemplateVersionVO;
import org.wlw.info.dto.VersionGenerateRequest;
import org.wlw.info.entity.TemplateVersion;

public interface TemplateVersionService extends IService<TemplateVersion> {

    /** 分页条件查询（公开） */
    PageResult<TemplateVersionVO> list(Integer pageNum, Integer pageSize, String templateName, String versionNo);

    /** 版本快照详情（公开） */
    TemplateVersionVO snapshot(Long id);

    /** 生成新版本（机构管理员/监管员专属，复制当前模板结构为快照） */
    TemplateVersionVO generate(VersionGenerateRequest request, String creator);

    /** 删除（机构管理员/监管员专属） */
    void delete(Long id);
}
