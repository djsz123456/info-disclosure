package org.wlw.info.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.wlw.info.common.BusinessException;
import org.wlw.info.common.LoginUser;
import org.wlw.info.common.UserContext;
import org.wlw.info.dto.InstitutionDTO;
import org.wlw.info.dto.PageResult;
import org.wlw.info.entity.SysInstitution;
import org.wlw.info.mapper.InstitutionMapper;
import org.wlw.info.service.InstitutionService;
import org.wlw.info.service.OperationLogService;
import org.wlw.info.util.CodeGenerator;

import java.util.Collections;

/**
 * 机构业务实现
 *
 * <p>新增/编辑/删除时手动调用 {@link OperationLogService#saveLog} 记录操作日志，
 * 与系统管理模块保持一致（不引入 AOP）。</p>
 */
@Service
@RequiredArgsConstructor
public class InstitutionServiceImpl extends ServiceImpl<InstitutionMapper, SysInstitution>
        implements InstitutionService {

    private final OperationLogService operationLogService;

    @Override
    public PageResult<SysInstitution> page(int pageNum, int pageSize, String orgName) {
        LambdaQueryWrapper<SysInstitution> wrapper = new LambdaQueryWrapper<>();
        wrapper.like(StringUtils.hasText(orgName), SysInstitution::getOrgName, orgName);
        wrapper.orderByAsc(SysInstitution::getId);
        Page<SysInstitution> page = page(new Page<>(pageNum, pageSize), wrapper);
        return new PageResult<>(page.getRecords(), page.getTotal());
    }

    @Override
    public PageResult<SysInstitution> pageByInstitution(int pageNum, int pageSize, String orgName, Long institutionId) {
        // 机构管理员未绑定机构时返回空列表
        if (institutionId == null) {
            return new PageResult<>(Collections.emptyList(), 0L);
        }
        LambdaQueryWrapper<SysInstitution> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysInstitution::getId, institutionId);
        wrapper.like(StringUtils.hasText(orgName), SysInstitution::getOrgName, orgName);
        wrapper.orderByAsc(SysInstitution::getId);
        Page<SysInstitution> page = page(new Page<>(pageNum, pageSize), wrapper);
        return new PageResult<>(page.getRecords(), page.getTotal());
    }

    @Override
    public void add(InstitutionDTO dto) {
        validatePhone(dto.getPhone());

        SysInstitution institution = new SysInstitution();
        institution.setOrgName(dto.getOrgName());
        institution.setCreditCode(generateUniqueCreditCode());
        institution.setContactPerson(CodeGenerator.generateContactPerson());
        institution.setPhone(dto.getPhone());
        institution.setAddress(dto.getAddress());
        institution.setStatus(dto.getStatus() == null ? 1 : dto.getStatus());
        save(institution);

        // 手动保存操作日志
        operationLogService.saveLog(currentUsername(), "ADD_INST", "新增机构:" + institution.getOrgName());
    }

    @Override
    public void update(InstitutionDTO dto) {
        SysInstitution institution = getById(dto.getId());
        if (institution == null) {
            throw new BusinessException(400, "机构不存在");
        }
        validatePhone(dto.getPhone());

        // 统一社会信用代码、联系人为后端生成，编辑时保持不变
        institution.setOrgName(dto.getOrgName());
        institution.setPhone(dto.getPhone());
        institution.setAddress(dto.getAddress());
        if (dto.getStatus() != null) {
            institution.setStatus(dto.getStatus());
        }
        updateById(institution);

        operationLogService.saveLog(currentUsername(), "EDIT_INST", "编辑机构:" + institution.getOrgName());
    }

    @Override
    public void delete(Long id) {
        SysInstitution institution = getById(id);
        if (institution == null) {
            throw new BusinessException(400, "机构不存在");
        }
        removeById(id);

        operationLogService.saveLog(currentUsername(), "DELETE_INST", "删除机构:" + institution.getOrgName());
    }

    /**
     * 生成不重复的统一社会信用代码（简单重试，避免唯一键冲突）
     */
    private String generateUniqueCreditCode() {
        for (int i = 0; i < 10; i++) {
            String code = CodeGenerator.generateCreditCode();
            long count = count(new LambdaQueryWrapper<SysInstitution>().eq(SysInstitution::getCreditCode, code));
            if (count == 0) {
                return code;
            }
        }
        throw new BusinessException(500, "统一社会信用代码生成失败，请重试");
    }

    /**
     * 校验联系电话：非空 + 数字（允许区号与号码间的横杠、空格），课设简化为 7~12 位数字。
     */
    private void validatePhone(String phone) {
        if (phone == null) {
            throw new BusinessException(400, "联系电话不能为空");
        }
        String digits = phone.replaceAll("[\\s-]", "");
        if (!digits.matches("\\d{7,12}")) {
            throw new BusinessException(400, "联系电话格式不正确（需 7~12 位数字）");
        }
    }

    private String currentUsername() {
        LoginUser loginUser = UserContext.get();
        return loginUser != null ? loginUser.getUsername() : "unknown";
    }
}
