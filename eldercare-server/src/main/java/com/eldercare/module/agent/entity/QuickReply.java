package com.eldercare.module.agent.entity;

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
 * 快捷话术表。
 */
@Data
@TableName("quick_reply")
public class QuickReply implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 归属客服ID，0 表示公共话术 */
    private Long ownerId;

    /** 话术标题 */
    private String title;

    /** 话术内容 */
    private String content;

    /** 话术分类 */
    private String category;

    /** 使用次数 */
    private Integer useCount;

    /** 排序值，越小越靠前 */
    private Integer sort;

    /** 状态 0停用 1正常 */
    private Integer status;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableLogic
    private Integer deleted;
}
