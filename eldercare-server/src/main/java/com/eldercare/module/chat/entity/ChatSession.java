package com.eldercare.module.chat.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 会话表。
 */
@Data
@TableName("chat_session")
public class ChatSession implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 会话编号（唯一） */
    private String sessionNo;

    /** 老人用户ID，关联 sys_user.id */
    private Long userId;

    /** 会话类型 1AI 会话 2人工会话 */
    private Integer sessionType;

    /** 客服ID，AI 会话为空 */
    private Long agentId;

    /** 状态 0排队中 1AI 进行中 2人工进行中 3已结束 4超时关闭 */
    private Integer status;

    /** 入口 首页问答/政策页/人工入口 */
    private String source;

    /** 转人工原因 */
    private String transferReason;

    /** AI 阶段摘要，供客服接手时查看 */
    private String aiSummary;

    /** 开始时间 */
    private LocalDateTime startTime;

    /** 结束时间 */
    private LocalDateTime endTime;

    /** 评分 1-5，冗余便于统计 */
    private Integer rating;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableLogic
    private Integer deleted;
}
