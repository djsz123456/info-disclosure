package org.wlw.info.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;
import org.wlw.info.dto.OperationLogVO;
import org.wlw.info.dto.PageResult;
import org.wlw.info.entity.OperationLog;
import org.wlw.info.mapper.OperationLogMapper;
import org.wlw.info.service.OperationLogService;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class OperationLogServiceImpl extends ServiceImpl<OperationLogMapper, OperationLog> implements OperationLogService {

    @Override
    public void saveLog(String username, String type, String detail) {
        OperationLog log = new OperationLog();
        log.setUsername(username);
        log.setType(type);
        log.setDetail(detail);
        log.setCreateTime(LocalDateTime.now());
        save(log);
    }

    @Override
    public PageResult<OperationLogVO> page(int pageNum, int pageSize, String username, String type) {
        LambdaQueryWrapper<OperationLog> wrapper = new LambdaQueryWrapper<>();
        if (username != null && !username.isBlank()) {
            wrapper.like(OperationLog::getUsername, username);
        }
        if (type != null && !type.isBlank()) {
            wrapper.eq(OperationLog::getType, type);
        }
        wrapper.orderByDesc(OperationLog::getCreateTime);

        Page<OperationLog> page = page(new Page<>(pageNum, pageSize), wrapper);

        List<OperationLogVO> list = page.getRecords().stream().map(l -> {
            OperationLogVO vo = new OperationLogVO();
            vo.setId(l.getId());
            vo.setUsername(l.getUsername());
            vo.setType(l.getType());
            vo.setTypeLabel(typeLabel(l.getType()));
            vo.setDetail(l.getDetail());
            vo.setCreateTime(l.getCreateTime());
            return vo;
        }).collect(Collectors.toList());

        return new PageResult<>(list, page.getTotal());
    }

    private String typeLabel(String type) {
        switch (type) {
            case "LOGIN":
                return "登录";
            case "ADD_USER":
                return "新增用户";
            case "EDIT_USER":
                return "编辑用户";
            case "DELETE_USER":
                return "删除用户";
            case "CHANGE_PWD":
                return "修改密码";
            case "ADD_INST":
                return "新增机构";
            case "EDIT_INST":
                return "编辑机构";
            case "DELETE_INST":
                return "删除机构";
            case "EXPORT":
                return "导出";
            case "QUERY":
                return "查询";
            case "ADD_TEMPLATE":
                return "新增模板";
            case "EDIT_TEMPLATE":
                return "编辑模板";
            case "DELETE_TEMPLATE":
                return "删除模板";
            case "TEMPLATE_STATUS":
                return "模板启停";
            case "EXECUTE_CHECK":
                return "执行检查";
            case "DELETE_CHECK":
                return "删除检查";
            case "GENERATE_VERSION":
                return "生成版本";
            case "DELETE_VERSION":
                return "删除版本";
            default:
                return type;
        }
    }
}
