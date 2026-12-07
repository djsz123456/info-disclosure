package org.wlw.info.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.wlw.info.common.BusinessException;
import org.wlw.info.dto.AddUserRequest;
import org.wlw.info.dto.ChangePasswordRequest;
import org.wlw.info.dto.PageResult;
import org.wlw.info.dto.UpdateUserRequest;
import org.wlw.info.dto.UserVO;
import org.wlw.info.entity.SysInstitution;
import org.wlw.info.entity.SysUser;
import org.wlw.info.mapper.InstitutionMapper;
import org.wlw.info.mapper.UserMapper;
import org.wlw.info.service.UserService;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class UserServiceImpl extends ServiceImpl<UserMapper, SysUser> implements UserService {

    private final InstitutionMapper institutionMapper;
    private final PasswordEncoder passwordEncoder;

    private static final Pattern PASSWORD_PATTERN = Pattern.compile(
            "^(?=.*[A-Za-z])(?=.*\\d)[A-Za-z\\d!@#$%^&*()_+\\-=\\[\\]{};':\"\\\\|,.<>/?]{12,}$");

    @Override
    public SysUser findByUsername(String username) {
        return getOne(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, username));
    }

    @Override
    public PageResult<UserVO> list(int pageNum, int pageSize, String username, String institution) {
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<>();
        if (username != null && !username.isBlank()) {
            wrapper.like(SysUser::getUsername, username);
        }
        if (institution != null && !institution.isBlank()) {
            SysInstitution inst = institutionMapper.selectOne(
                    new LambdaQueryWrapper<SysInstitution>().eq(SysInstitution::getOrgName, institution));
            if (inst != null) {
                wrapper.eq(SysUser::getInstitutionId, inst.getId());
            } else {
                wrapper.eq(SysUser::getInstitutionId, -1L);
            }
        }
        wrapper.orderByAsc(SysUser::getId);

        Page<SysUser> page = page(new Page<>(pageNum, pageSize), wrapper);

        Set<Long> institutionIds = page.getRecords().stream()
                .map(SysUser::getInstitutionId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, String> nameMap = new HashMap<>();
        if (!institutionIds.isEmpty()) {
            institutionMapper.selectBatchIds(institutionIds)
                    .forEach(i -> nameMap.put(i.getId(), i.getOrgName()));
        }

        List<UserVO> list = page.getRecords().stream().map(u -> {
            UserVO vo = new UserVO();
            vo.setId(u.getId());
            vo.setUsername(u.getUsername());
            vo.setRole(u.getRole());
            vo.setRoleLabel(roleLabel(u.getRole()));
            vo.setInstitutionId(u.getInstitutionId());
            vo.setInstitution(u.getInstitutionId() == null
                    ? "监管总局"
                    : nameMap.getOrDefault(u.getInstitutionId(), "监管总局"));
            vo.setStatus(u.getStatus());
            return vo;
        }).collect(Collectors.toList());

        return new PageResult<>(list, page.getTotal());
    }

    @Override
    public void add(AddUserRequest request) {
        if (findByUsername(request.getUsername()) != null) {
            throw new BusinessException(400, "账号已存在");
        }
        SysUser user = new SysUser();
        user.setUsername(request.getUsername());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRole(request.getRole());
        user.setInstitutionId(request.getInstitutionId());
        user.setStatus(request.getStatus() == null ? 1 : request.getStatus());
        user.setCreateTime(LocalDateTime.now());
        save(user);
    }

    @Override
    public void edit(UpdateUserRequest request) {
        SysUser user = getById(request.getId());
        if (user == null) {
            throw new BusinessException(400, "用户不存在");
        }
        SysUser exist = findByUsername(request.getUsername());
        if (exist != null && !exist.getId().equals(request.getId())) {
            throw new BusinessException(400, "账号已存在");
        }
        user.setUsername(request.getUsername());
        user.setRole(request.getRole());
        user.setInstitutionId(request.getInstitutionId());
        if (request.getStatus() != null) {
            user.setStatus(request.getStatus());
        }
        updateById(user);
    }

    @Override
    public void delete(Long id) {
        removeById(id);
    }

    @Override
    public void changeStatus(Long id, Integer status) {
        SysUser user = getById(id);
        if (user == null) {
            throw new BusinessException(400, "用户不存在");
        }
        user.setStatus(status);
        updateById(user);
    }

    @Override
    public void changePassword(String username, ChangePasswordRequest request) {
        SysUser user = findByUsername(username);
        if (user == null) {
            throw new BusinessException(400, "用户不存在");
        }

        String newPassword = request.getNewPassword();
        String confirmPassword = request.getConfirmPassword();

        // 新密码长度 ≥ 12 且同时包含字母和数字（符号可选）
        if (!PASSWORD_PATTERN.matcher(newPassword).matches()) {
            throw new BusinessException(400, "新密码需至少12位，且同时包含字母和数字");
        }
        // 两次输入一致
        if (!newPassword.equals(confirmPassword)) {
            throw new BusinessException(400, "两次输入的新密码不一致");
        }
        // 原密码 BCrypt 匹配
        if (!passwordEncoder.matches(request.getOldPassword(), user.getPassword())) {
            throw new BusinessException(400, "原密码错误");
        }
        // 新密码不能与原密码相同
        if (passwordEncoder.matches(newPassword, user.getPassword())) {
            throw new BusinessException(400, "新密码不能与原密码相同");
        }

        user.setPassword(passwordEncoder.encode(newPassword));
        updateById(user);
    }

    private String roleLabel(String role) {
        if ("REGULATOR".equals(role)) {
            return "监管员";
        }
        if ("INSTITUTION_ADMIN".equals(role)) {
            return "机构管理员";
        }
        return role;
    }
}
