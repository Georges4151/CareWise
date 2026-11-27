package com.eldercare.module.profile.service;

import com.eldercare.common.result.PageQuery;
import com.eldercare.common.result.PageResult;
import com.eldercare.module.profile.dto.DietPreferenceDTO;
import com.eldercare.module.profile.dto.HealthRecordDTO;
import com.eldercare.module.profile.dto.MedicationDTO;
import com.eldercare.module.profile.dto.ProfileUpdateDTO;
import com.eldercare.module.profile.dto.TagCreateDTO;
import com.eldercare.module.profile.dto.TagUpdateDTO;
import com.eldercare.module.profile.entity.ElderlyTag;
import com.eldercare.module.profile.entity.HealthRecord;
import com.eldercare.module.profile.entity.MedicationRecord;
import com.eldercare.module.profile.vo.DietPreferenceVO;
import com.eldercare.module.profile.vo.ProfileMeVO;
import com.eldercare.module.profile.vo.UploadVO;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * 个人中心与健康档案服务。
 */
public interface ProfileService {

    /**
     * 当前用户基本信息 + 老人档案 + 画像标签，档案不存在时自动创建。
     */
    ProfileMeVO getMyProfile();

    /**
     * 修改基本信息与老人档案。
     */
    void updateMyProfile(ProfileUpdateDTO dto);

    /**
     * 我的体检/就诊记录分页。
     */
    PageResult<HealthRecord> pageHealthRecords(PageQuery query, Integer recordType);

    /**
     * 新增体检/就诊记录，返回记录ID。
     */
    Long createHealthRecord(HealthRecordDTO dto);

    /**
     * 修改体检/就诊记录。
     */
    void updateHealthRecord(Long id, HealthRecordDTO dto);

    /**
     * 删除体检/就诊记录。
     */
    void deleteHealthRecord(Long id);

    /**
     * 我的用药记录分页，active 为 true 只返回用药中（未结束）的记录。
     */
    PageResult<MedicationRecord> pageMedications(PageQuery query, Boolean active);

    /**
     * 新增用药记录，返回记录ID。
     */
    Long createMedication(MedicationDTO dto);

    /**
     * 修改用药记录。
     */
    void updateMedication(Long id, MedicationDTO dto);

    /**
     * 删除用药记录。
     */
    void deleteMedication(Long id);

    /**
     * 查询饮食偏好（过敏 / 忌口 / 口味 / 营养）。
     */
    DietPreferenceVO getDietPreference();

    /**
     * 整体替换饮食偏好标签。
     */
    void saveDietPreference(DietPreferenceDTO dto);

    /**
     * 查询画像标签，tagType 为空时返回全部。
     */
    List<ElderlyTag> listTags(Integer tagType);

    /**
     * 新增画像标签，返回标签ID。
     */
    Long createTag(TagCreateDTO dto);

    /**
     * 修改画像标签内容或确认状态。
     */
    void updateTag(Long id, TagUpdateDTO dto);

    /**
     * 删除画像标签。
     */
    void deleteTag(Long id);

    /**
     * 上传图片或报告文件。
     */
    UploadVO upload(MultipartFile file);
}
