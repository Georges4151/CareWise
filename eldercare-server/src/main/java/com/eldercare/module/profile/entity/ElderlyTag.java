package com.eldercare.module.profile.entity;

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
 * 画像标签表。
 */
@Data
@TableName("elderly_tag")
public class ElderlyTag implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 关联老人档案ID elderly_profile.id */
    private Long elderlyId;

    /** 标签类型 1慢病 2过敏 3忌口 4口味偏好 5营养需求 6其他 */
    private Integer tagType;

    /** 标签值，如 高血压、花生 */
    private String tagValue;

    /** 来源 1档案自动抽取 2用户手动 3管理员维护 */
    private Integer source;

    /** 用户是否已确认 0否 1是 */
    private Integer confirmed;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableLogic
    private Integer deleted;
}
