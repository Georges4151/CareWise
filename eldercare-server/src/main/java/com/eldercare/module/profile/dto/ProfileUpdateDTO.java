package com.eldercare.module.profile.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * 个人资料修改参数，含基本信息与老人档案字段。
 */
@Data
public class ProfileUpdateDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /* ---------------- 基本信息（sys_user） ---------------- */

    @Size(max = 50, message = "姓名长度不能超过 50 个字符")
    private String realName;

    @Pattern(regexp = "^$|^1\\d{10}$", message = "手机号格式不正确")
    private String phone;

    @Size(max = 255, message = "头像地址过长")
    private String avatar;

    /* ---------------- 档案信息（elderly_profile） ---------------- */

    @Min(value = 0, message = "年龄不能为负数")
    @Max(value = 150, message = "年龄超出合理范围")
    private Integer age;

    private LocalDate birthDate;

    @Min(value = 0, message = "性别取值不正确")
    @Max(value = 2, message = "性别取值不正确")
    private Integer gender;

    @Size(max = 50, message = "省份名称过长")
    private String province;

    @Size(max = 50, message = "城市名称过长")
    private String city;

    @Size(max = 50, message = "区县名称过长")
    private String district;

    @Size(max = 255, message = "详细地址过长")
    private String address;

    @Min(value = 1, message = "照护类型取值不正确")
    @Max(value = 4, message = "照护类型取值不正确")
    private Integer careType;

    @Size(max = 50, message = "紧急联系人过长")
    private String emergencyContact;

    @Pattern(regexp = "^$|^1\\d{10}$", message = "紧急联系电话格式不正确")
    private String emergencyPhone;
}
