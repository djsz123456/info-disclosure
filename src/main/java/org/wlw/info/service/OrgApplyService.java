package org.wlw.info.service;

import com.baomidou.mybatisplus.extension.service.IService;
import org.wlw.info.dto.ApproveResultVO;
import org.wlw.info.dto.OrgApplyVO;
import org.wlw.info.dto.PageResult;
import org.wlw.info.dto.RegisterOrgRequest;
import org.wlw.info.entity.OrgApply;

/**
 * 机构入驻申请服务
 *
 * <ul>
 *   <li>sendEmailCode —— 生成并发送 6 位邮箱验证码（5 分钟有效）</li>
 *   <li>registerOrg —— 校验邮箱验证码 + 表单，入库待审核</li>
 *   <li>list —— 监管员分页查询申请（状态筛选）</li>
 *   <li>approve —— 审核通过（事务：自动建机构 + 建机构管理员账号）</li>
 *   <li>reject —— 审核拒绝（填原因）</li>
 * </ul>
 */
public interface OrgApplyService extends IService<OrgApply> {

    /** 发送邮箱验证码，返回验证码（Mock 下便于测试） */
    String sendEmailCode(String email);

    /** 提交入驻申请（校验邮箱验证码 + 去重） */
    void registerOrg(RegisterOrgRequest request);

    /** 分页查询申请 */
    PageResult<OrgApplyVO> list(int pageNum, int pageSize, Integer status);

    /** 审核通过：自动建机构 + 建机构管理员账号 */
    ApproveResultVO approve(Long applyId);

    /** 审核拒绝 */
    void reject(Long applyId, String reason);
}
