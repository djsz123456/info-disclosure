package org.wlw.info.service;

import com.baomidou.mybatisplus.extension.service.IService;
import org.wlw.info.dto.InstitutionDTO;
import org.wlw.info.dto.PageResult;
import org.wlw.info.entity.SysInstitution;

public interface InstitutionService extends IService<SysInstitution> {

    /** 分页查询机构（监管员：全部机构） */
    PageResult<SysInstitution> page(int pageNum, int pageSize, String orgName);

    /** 分页查询机构（机构管理员：仅本机构） */
    PageResult<SysInstitution> pageByInstitution(int pageNum, int pageSize, String orgName, Long institutionId);

    /** 新增机构（后端生成信用代码与联系人，保存操作日志） */
    void add(InstitutionDTO dto);

    /** 编辑机构（保存操作日志） */
    void update(InstitutionDTO dto);

    /** 删除机构（保存操作日志） */
    void delete(Long id);
}
