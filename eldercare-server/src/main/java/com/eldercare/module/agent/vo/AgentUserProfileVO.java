package com.eldercare.module.agent.vo;

import com.eldercare.module.profile.entity.ElderlyProfile;
import com.eldercare.module.profile.entity.ElderlyTag;
import com.eldercare.module.profile.entity.HealthRecord;
import com.eldercare.module.profile.entity.MedicationRecord;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

/**
 * 客服侧用户画像。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AgentUserProfileVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private UserBrief user;

    private ElderlyProfile profile;

    private List<ElderlyTag> tags;

    private List<HealthRecord> recentHealthRecords;

    private List<MedicationRecord> recentMedications;

    /**
     * 用户基本信息，手机号脱敏。
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UserBrief implements Serializable {

        private static final long serialVersionUID = 1L;

        private Long id;

        private String username;

        private String realName;

        private String phone;

        private String avatar;
    }
}
