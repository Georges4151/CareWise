package com.eldercare.module.profile.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 老人档案表。
 */
@Data
@TableName("elderly_profile")
public class ElderlyProfile implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 关联用户ID sys_user.id */
    private Long userId;

    /** 年龄（冗余，便于查询） */
    private Integer age;

    /** 出生日期（用于自动计算年龄） */
    private LocalDate birthDate;

    /** 性别 0未知 1男 2女 */
    private Integer gender;

    /** 省，用于政策匹配 */
    private String province;

    /** 市，用于政策匹配 */
    private String city;

    /** 区县 */
    private String district;

    /** 详细地址 */
    private String address;

    /** 居住照护类型 1独居 2与配偶 3与子女 4机构 */
    private Integer careType;

    /** 紧急联系人 */
    private String emergencyContact;

    /** 紧急联系电话 */
    private String emergencyPhone;

    /** 画像摘要（AI 生成，供问答快速使用） */
    private String profileSummary;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableLogic
    private Integer deleted;
}
