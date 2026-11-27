package com.eldercare.module.notice.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 后台公告新增与修改参数。
 */
@Data
public class NoticeDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotBlank(message = "公告标题不能为空")
    @Size(max = 200, message = "公告标题不能超过 200 个字符")
    private String title;

    private String content;

    /** 公告类型 1政策更新 2客服回复 3系统公告 */
    @Min(value = 1, message = "公告类型取值不正确")
    @Max(value = 3, message = "公告类型取值不正确")
    private Integer noticeType;

    /** 目标角色 ELDERLY / AGENT / ADMIN，空表示全部 */
    @Size(max = 20, message = "目标角色过长")
    private String targetRole;

    private LocalDateTime expireTime;

    /** 状态 0草稿 1已发布 2已下线 */
    @Min(value = 0, message = "状态取值不正确")
    @Max(value = 2, message = "状态取值不正确")
    private Integer status;
}
