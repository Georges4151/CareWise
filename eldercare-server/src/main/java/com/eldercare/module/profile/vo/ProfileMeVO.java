package com.eldercare.module.profile.vo;

import com.eldercare.module.profile.entity.ElderlyProfile;
import com.eldercare.module.profile.entity.ElderlyTag;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * 个人中心首页数据：用户信息 + 档案 + 画像标签。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProfileMeVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private ProfileUserVO user;

    private ElderlyProfile profile;

    private List<ElderlyTag> tags;
}
