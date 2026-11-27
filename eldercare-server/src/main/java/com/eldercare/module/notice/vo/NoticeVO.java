package com.eldercare.module.notice.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 公告视图，带当前用户已读标记。
 */
@Data
public class NoticeVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private String title;

    private String content;

    /** 公告类型 1政策更新 2客服回复 3系统公告 */
    private Integer noticeType;

    private String targetRole;

    private LocalDateTime publishTime;

    private LocalDateTime expireTime;

    private Integer status;

    /** 当前用户是否已读 */
    private Boolean read;
}
