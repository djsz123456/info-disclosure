package org.wlw.info.service;

import org.wlw.info.dto.OrgDetailVO;
import org.wlw.info.dto.OrgSuperviseVO;
import org.wlw.info.dto.PageResult;
import org.wlw.info.dto.SuperviseCreateRequest;
import org.wlw.info.dto.SuperviseTimelineEventVO;

import java.util.List;

/**
 * 监管督办服务：识别 → 发起 → 接收 → 整改 → 回流 全链路
 */
public interface OrgSuperviseService {

    /** 监管员发起督办 */
    OrgSuperviseVO create(SuperviseCreateRequest request);

    /** 督办单分页（监管员全量 / 机构管理员仅本机构） */
    PageResult<OrgSuperviseVO> list(Integer pageNum, Integer pageSize, Integer status, String orgName, Long orgId);

    /** 机构注册全量信息 + 最后披露时间 */
    OrgDetailVO orgDetail(Long orgId);

    /** 机构管理员点「收到」 */
    void receive(Long id);

    /** 机构管理员点「完成」（校验已有新披露导入） */
    void finish(Long id);

    /** 督办处理轨迹 */
    List<SuperviseTimelineEventVO> timeline(Long id);
}
