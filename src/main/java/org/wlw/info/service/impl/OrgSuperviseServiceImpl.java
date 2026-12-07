package org.wlw.info.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.wlw.info.common.BusinessException;
import org.wlw.info.common.LoginUser;
import org.wlw.info.common.UserContext;
import org.wlw.info.dto.OrgDetailVO;
import org.wlw.info.dto.OrgSuperviseVO;
import org.wlw.info.dto.PageResult;
import org.wlw.info.dto.SuperviseCreateRequest;
import org.wlw.info.dto.SuperviseTimelineEventVO;
import org.wlw.info.entity.DisclosureData;
import org.wlw.info.entity.OrgSupervise;
import org.wlw.info.entity.SysInstitution;
import org.wlw.info.entity.SysUser;
import org.wlw.info.mapper.DisclosureDataMapper;
import org.wlw.info.mapper.InstitutionMapper;
import org.wlw.info.mapper.OrgSuperviseMapper;
import org.wlw.info.mapper.UserMapper;
import org.wlw.info.service.OrgSuperviseService;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * 监管督办实现。
 *
 * <p>状态流转：0 待接收 → 1 已接收 → 2 已完成。
 * 完成校验：本机构在「收到」之后存在新的披露导入记录，否则提示先补报。</p>
 */
@Service
@RequiredArgsConstructor
public class OrgSuperviseServiceImpl implements OrgSuperviseService {

    private static final String INSTITUTION_ADMIN = "INSTITUTION_ADMIN";
    private static final DateTimeFormatter DTF = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final OrgSuperviseMapper orgSuperviseMapper;
    private final InstitutionMapper institutionMapper;
    private final UserMapper userMapper;
    private final DisclosureDataMapper disclosureDataMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrgSuperviseVO create(SuperviseCreateRequest request) {
        SysInstitution org = institutionMapper.selectById(request.getOrgId());
        if (org == null) {
            throw new BusinessException(400, "机构不存在");
        }
        LocalDateTime deadline = parseTime(request.getDeadline());
        if (deadline == null) {
            throw new BusinessException(400, "截止时间格式错误");
        }

        LoginUser user = UserContext.get();
        Long supervisorId = null;
        if (user != null) {
            SysUser sysUser = userMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                    .eq(SysUser::getUsername, user.getUsername()));
            supervisorId = sysUser == null ? null : sysUser.getId();
        }

        OrgSupervise order = new OrgSupervise();
        order.setOrgId(org.getId());
        order.setOrgName(org.getOrgName());
        order.setSupervisorId(supervisorId);
        order.setSupervisorName(user != null ? user.getUsername() : null);
        order.setRequirement(request.getRequirement());
        order.setDeadline(deadline);
        order.setRemark(request.getRemark());
        order.setStatus(0);
        order.setCreateTime(LocalDateTime.now());
        orgSuperviseMapper.insert(order);
        return toVO(order);
    }

    @Override
    public PageResult<OrgSuperviseVO> list(Integer pageNum, Integer pageSize, Integer status, String orgName, Long orgId) {
        LambdaQueryWrapper<OrgSupervise> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(status != null, OrgSupervise::getStatus, status);
        wrapper.like(StringUtils.hasText(orgName), OrgSupervise::getOrgName, orgName);
        wrapper.eq(orgId != null, OrgSupervise::getOrgId, orgId);
        // 机构管理员仅看本机构待办
        if (isInstitutionAdmin()) {
            wrapper.eq(OrgSupervise::getOrgId, currentOrgId());
        }
        wrapper.orderByDesc(OrgSupervise::getCreateTime).orderByDesc(OrgSupervise::getId);

        Page<OrgSupervise> page = orgSuperviseMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
        List<OrgSuperviseVO> list = page.getRecords().stream().map(this::toVO).toList();
        // 已接收的督办单：计算是否已有新披露导入，供前端「完成」按钮禁用态
        for (OrgSuperviseVO vo : list) {
            if (vo.getStatus() != null && vo.getStatus() == 1) {
                vo.setHasNewDisclose(hasNewDisclose(vo.getOrgId(), vo.getReceiveTime()));
            } else {
                vo.setHasNewDisclose(false);
            }
        }
        return new PageResult<>(list, page.getTotal());
    }

    @Override
    public OrgDetailVO orgDetail(Long orgId) {
        SysInstitution org = institutionMapper.selectById(orgId);
        if (org == null) {
            throw new BusinessException(400, "机构不存在");
        }
        // 最后披露时间：披露数据表该机构最大创建时间
        LocalDateTime last = null;
        List<DisclosureData> dataList = disclosureDataMapper.selectList(new LambdaQueryWrapper<DisclosureData>()
                .eq(DisclosureData::getInstitutionId, orgId)
                .orderByDesc(DisclosureData::getCreateTime)
                .last("LIMIT 1"));
        if (!dataList.isEmpty() && dataList.get(0) != null) {
            last = dataList.get(0).getCreateTime();
        }

        OrgDetailVO vo = new OrgDetailVO();
        vo.setId(org.getId());
        vo.setOrgName(org.getOrgName());
        vo.setCreditCode(org.getCreditCode());
        vo.setContactPerson(org.getContactPerson());
        vo.setPhone(org.getPhone());
        vo.setAddress(org.getAddress());
        vo.setStatus(org.getStatus());
        vo.setCreateTime(org.getCreateTime());
        vo.setLastDiscloseTime(last);
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void receive(Long id) {
        OrgSupervise order = requireOrder(id);
        if (!order.getOrgId().equals(currentOrgId())) {
            throw new BusinessException(403, "无权处理非本机构的督办单");
        }
        if (order.getStatus() != 0) {
            throw new BusinessException(400, "当前督办单状态不可接收");
        }
        order.setStatus(1);
        order.setReceiveTime(LocalDateTime.now());
        order.setReceiveBy(currentUsername());
        orgSuperviseMapper.updateById(order);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void finish(Long id) {
        OrgSupervise order = requireOrder(id);
        if (!order.getOrgId().equals(currentOrgId())) {
            throw new BusinessException(403, "无权处理非本机构的督办单");
        }
        if (order.getStatus() != 1) {
            throw new BusinessException(400, "请先点击「收到」再完成整改");
        }
        // 校验：收到之后本机构存在新的披露导入记录
        LocalDateTime baseTime = order.getReceiveTime() != null ? order.getReceiveTime() : order.getCreateTime();
        Long newDisclose = disclosureDataMapper.selectCount(new LambdaQueryWrapper<DisclosureData>()
                .eq(DisclosureData::getInstitutionId, order.getOrgId())
                .gt(DisclosureData::getCreateTime, baseTime));
        if (newDisclose == null || newDisclose == 0) {
            throw new BusinessException(400, "请先完成信息披露导入，再点击完成");
        }
        order.setStatus(2);
        order.setFinishTime(LocalDateTime.now());
        order.setFinishBy(currentUsername());
        orgSuperviseMapper.updateById(order);
    }

    @Override
    public List<SuperviseTimelineEventVO> timeline(Long id) {
        OrgSupervise order = requireOrder(id);
        List<SuperviseTimelineEventVO> events = new ArrayList<>();
        events.add(new SuperviseTimelineEventVO(order.getCreateTime(), "发起督办", order.getSupervisorName(), order.getRequirement()));
        if (order.getReceiveTime() != null) {
            events.add(new SuperviseTimelineEventVO(order.getReceiveTime(), "已接收", order.getReceiveBy(), "机构已接收督办，开始整改"));
        }
        if (order.getFinishTime() != null) {
            events.add(new SuperviseTimelineEventVO(order.getFinishTime(), "已完成", order.getFinishBy(), "整改完成"));
        }
        return events;
    }

    // ==================== 内部辅助 ====================

    private OrgSupervise requireOrder(Long id) {
        OrgSupervise order = orgSuperviseMapper.selectById(id);
        if (order == null) {
            throw new BusinessException(400, "督办单不存在");
        }
        return order;
    }

    /** 该机构在基准时间之后是否有新的披露数据 */
    private boolean hasNewDisclose(Long orgId, LocalDateTime baseTime) {
        if (orgId == null) {
            return false;
        }
        LocalDateTime base = baseTime != null ? baseTime : LocalDateTime.MIN;
        Long cnt = disclosureDataMapper.selectCount(new LambdaQueryWrapper<DisclosureData>()
                .eq(DisclosureData::getInstitutionId, orgId)
                .gt(DisclosureData::getCreateTime, base));
        return cnt != null && cnt > 0;
    }

    private OrgSuperviseVO toVO(OrgSupervise o) {
        OrgSuperviseVO vo = new OrgSuperviseVO();
        vo.setId(o.getId());
        vo.setOrgId(o.getOrgId());
        vo.setOrgName(o.getOrgName());
        vo.setSupervisorId(o.getSupervisorId());
        vo.setSupervisorName(o.getSupervisorName());
        vo.setRequirement(o.getRequirement());
        vo.setDeadline(o.getDeadline());
        vo.setRemark(o.getRemark());
        vo.setStatus(o.getStatus());
        vo.setCreateTime(o.getCreateTime());
        vo.setReceiveTime(o.getReceiveTime());
        vo.setReceiveBy(o.getReceiveBy());
        vo.setFinishTime(o.getFinishTime());
        vo.setFinishBy(o.getFinishBy());
        return vo;
    }

    private LocalDateTime parseTime(String s) {
        if (!StringUtils.hasText(s)) {
            return null;
        }
        try {
            return LocalDateTime.parse(s.trim().replace("T", " "), DTF);
        } catch (Exception e) {
            return null;
        }
    }

    private LoginUser currentUser() {
        return UserContext.get();
    }

    private boolean isInstitutionAdmin() {
        LoginUser u = currentUser();
        return u != null && INSTITUTION_ADMIN.equals(u.getRole());
    }

    private String currentUsername() {
        LoginUser u = currentUser();
        return u != null ? u.getUsername() : "unknown";
    }

    private Long currentOrgId() {
        LoginUser u = currentUser();
        return u != null ? u.getInstitutionId() : null;
    }
}
