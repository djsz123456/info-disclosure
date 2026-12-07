package org.wlw.info.service;

import com.baomidou.mybatisplus.extension.service.IService;
import org.wlw.info.dto.PageResult;
import org.wlw.info.dto.SuperviseTemplateDTO;
import org.wlw.info.dto.SuperviseTemplateVO;
import org.wlw.info.entity.SuperviseTemplate;

public interface SuperviseTemplateService extends IService<SuperviseTemplate> {

    /** 分页条件查询（公开：游客可看） */
    PageResult<SuperviseTemplateVO> list(Integer pageNum, Integer pageSize, String name, Integer status, String outputScope);

    /** 详情（公开，含字段明细） */
    SuperviseTemplateVO detail(Long id);

    /** 新增（机构管理员/监管员专属，事务级联保存字段） */
    void add(SuperviseTemplateDTO dto);

    /** 编辑（机构管理员/监管员专属，事务级联保存字段） */
    void update(SuperviseTemplateDTO dto);

    /** 删除（机构管理员/监管员专属，级联删除字段） */
    void delete(Long id);

    /** 启用/停用（机构管理员/监管员专属） */
    void changeStatus(Long id, Integer status);
}
