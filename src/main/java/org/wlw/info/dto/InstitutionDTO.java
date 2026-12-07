package org.wlw.info.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 机构新增/编辑入参
 *
 * <p>统一社会信用代码、联系人由后端随机生成，前端无需传值；
 * 前端弹窗中这两项只读展示（编辑时展示已有值）。</p>
 */
@Data
public class InstitutionDTO {

    /** 机构ID（编辑时必填） */
    private Long id;

    /** 机构名称 */
    @NotBlank(message = "机构名称不能为空")
    private String orgName;

    /** 联系电话（前端输入，后端校验非空 + 数字） */
    @NotBlank(message = "联系电话不能为空")
    private String phone;

    /** 地址 */
    private String address;

    /** 状态：1启用 / 0禁用（默认启用） */
    private Integer status;
}
