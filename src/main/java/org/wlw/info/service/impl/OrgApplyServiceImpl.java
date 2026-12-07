package org.wlw.info.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.wlw.info.common.BusinessException;
import org.wlw.info.dto.ApproveResultVO;
import org.wlw.info.dto.OrgApplyVO;
import org.wlw.info.dto.PageResult;
import org.wlw.info.dto.RegisterOrgRequest;
import org.wlw.info.entity.OrgApply;
import org.wlw.info.entity.SysInstitution;
import org.wlw.info.entity.SysUser;
import org.wlw.info.mapper.InstitutionMapper;
import org.wlw.info.mapper.OrgApplyMapper;
import org.wlw.info.mapper.UserMapper;
import org.wlw.info.service.OrgApplyService;
import org.wlw.info.util.CodeGenerator;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 机构入驻申请服务实现（核心）
 *
 * <p>审核通过为事务：生成唯一信用代码 → 插入 sys_institution（机构） + sys_user（机构管理员）
 * + 更新 org_apply，任一失败整体回滚。信用代码仅在此处由后端生成。</p>
 */
@Service
@RequiredArgsConstructor
public class OrgApplyServiceImpl extends ServiceImpl<OrgApplyMapper, OrgApply> implements OrgApplyService {

    /** 默认初始密码（申请人未填时使用） */
    private static final String DEFAULT_PASSWORD = "123456";

    private final InstitutionMapper institutionMapper;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final EmailCodeService emailCodeService;

    @Override
    public String sendEmailCode(String email) {
        return emailCodeService.generateAndSend(email);
    }

    @Override
    public void registerOrg(RegisterOrgRequest request) {
        // 1. 校验邮箱验证码（一次性，5 分钟有效）
        if (!emailCodeService.verify(request.getEmail(), request.getEmailCode())) {
            throw new BusinessException(400, "邮箱验证码错误或已过期");
        }

        // 2. 重复提交校验：同一邮箱 / 机构名称存在待审核申请
        long pending = count(new LambdaQueryWrapper<OrgApply>()
                .eq(OrgApply::getStatus, 0)
                .and(w -> w.eq(OrgApply::getEmail, request.getEmail())
                        .or().eq(OrgApply::getOrgName, request.getOrgName())));
        if (pending > 0) {
            throw new BusinessException(400, "该邮箱或机构已提交过入驻申请，请勿重复提交");
        }

        // 3. 入库待审核（密码 BCrypt 加密存储）
        OrgApply apply = new OrgApply();
        apply.setOrgName(request.getOrgName().trim());
        apply.setLegalPerson(request.getLegalPerson().trim());
        apply.setIdCard(request.getIdCard().toUpperCase());
        apply.setEmail(request.getEmail().trim());
        apply.setPassword((request.getPassword() == null || request.getPassword().isBlank())
                ? null : passwordEncoder.encode(request.getPassword()));
        apply.setStatus(0);
        apply.setCreateTime(LocalDateTime.now());
        save(apply);
    }

    @Override
    public PageResult<OrgApplyVO> list(int pageNum, int pageSize, Integer status) {
        LambdaQueryWrapper<OrgApply> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(status != null, OrgApply::getStatus, status);
        wrapper.orderByAsc(OrgApply::getStatus).orderByDesc(OrgApply::getCreateTime);
        Page<OrgApply> page = page(new Page<>(pageNum, pageSize), wrapper);
        List<OrgApply> records = page.getRecords();

        // 批量解析「审核通过」申请对应的信用代码（关联 sys_institution.credit_code）
        Set<Long> orgIds = records.stream().map(OrgApply::getOrgId)
                .filter(Objects::nonNull).collect(Collectors.toSet());
        Map<Long, String> creditCodeMap = new HashMap<>();
        if (!orgIds.isEmpty()) {
            institutionMapper.selectBatchIds(orgIds)
                    .forEach(i -> creditCodeMap.put(i.getId(), i.getCreditCode()));
        }

        List<OrgApplyVO> list = records.stream()
                .map(a -> toVO(a, creditCodeMap.get(a.getOrgId())))
                .toList();
        return new PageResult<>(list, page.getTotal());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ApproveResultVO approve(Long applyId) {
        OrgApply apply = getById(applyId);
        if (apply == null) {
            throw new BusinessException(400, "申请不存在");
        }
        if (!Integer.valueOf(0).equals(apply.getStatus())) {
            throw new BusinessException(400, "该申请已处理，请勿重复审核");
        }

        // 1. 后台生成唯一统一社会信用代码（重试3次）
        String creditCode = CodeGenerator.generateUniqueCreditCode(code ->
                institutionMapper.selectCount(
                        new LambdaQueryWrapper<SysInstitution>().eq(SysInstitution::getCreditCode, code)) > 0);

        // 2. 自动创建机构（联系人 = 法人，电话/地址默认，状态启用）
        SysInstitution institution = new SysInstitution();
        institution.setOrgName(apply.getOrgName());
        institution.setCreditCode(creditCode);
        institution.setContactPerson(apply.getLegalPerson());
        institution.setPhone("");
        institution.setAddress("");
        institution.setStatus(1);
        institutionMapper.insert(institution);

        // 3. 自动创建机构管理员账号（用户名 = 信用代码后6位，冲突追加序号）
        String username = generateUniqueUsername(creditCode);
        boolean defaultPassword = (apply.getPassword() == null || apply.getPassword().isBlank());
        String userPassword = defaultPassword ? passwordEncoder.encode(DEFAULT_PASSWORD) : apply.getPassword();
        SysUser user = new SysUser();
        user.setUsername(username);
        user.setPassword(userPassword);
        user.setRole("INSTITUTION_ADMIN");
        user.setInstitutionId(institution.getId());
        user.setStatus(1);
        user.setCreateTime(LocalDateTime.now());
        userMapper.insert(user);

        // 4. 更新申请状态为通过，并关联生成的机构/用户
        apply.setStatus(1);
        apply.setOrgId(institution.getId());
        apply.setUserId(user.getId());
        updateById(apply);

        ApproveResultVO vo = new ApproveResultVO();
        vo.setOrgId(institution.getId());
        vo.setOrgName(institution.getOrgName());
        vo.setCreditCode(creditCode);
        vo.setUserId(user.getId());
        vo.setUsername(username);
        vo.setPassword(defaultPassword ? DEFAULT_PASSWORD : "申请人自设密码");
        return vo;
    }

    @Override
    public void reject(Long applyId, String reason) {
        OrgApply apply = getById(applyId);
        if (apply == null) {
            throw new BusinessException(400, "申请不存在");
        }
        if (!Integer.valueOf(0).equals(apply.getStatus())) {
            throw new BusinessException(400, "该申请已处理，请勿重复审核");
        }
        if (reason == null || reason.isBlank()) {
            throw new BusinessException(400, "请填写拒绝原因");
        }
        apply.setStatus(2);
        apply.setReason(reason.trim());
        updateById(apply);
    }

    /** 生成唯一用户名：信用代码后6位；冲突则追加序号 */
    private String generateUniqueUsername(String creditCode) {
        String base = creditCode.substring(12);
        String candidate = base;
        int i = 1;
        while (userMapper.selectCount(
                new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, candidate)) > 0) {
            candidate = base + i++;
        }
        return candidate;
    }

    private OrgApplyVO toVO(OrgApply apply, String creditCode) {
        OrgApplyVO vo = new OrgApplyVO();
        BeanUtils.copyProperties(apply, vo);
        vo.setCreditCode(creditCode);
        return vo;
    }
}
