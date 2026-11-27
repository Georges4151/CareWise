package com.eldercare.module.profile.controller;

import com.eldercare.common.result.PageQuery;
import com.eldercare.common.result.PageResult;
import com.eldercare.common.result.Result;
import com.eldercare.module.profile.dto.DietPreferenceDTO;
import com.eldercare.module.profile.dto.HealthRecordDTO;
import com.eldercare.module.profile.dto.MedicationDTO;
import com.eldercare.module.profile.dto.ProfileUpdateDTO;
import com.eldercare.module.profile.dto.TagCreateDTO;
import com.eldercare.module.profile.dto.TagUpdateDTO;
import com.eldercare.module.profile.entity.ElderlyTag;
import com.eldercare.module.profile.entity.HealthRecord;
import com.eldercare.module.profile.entity.MedicationRecord;
import com.eldercare.module.profile.service.ProfileService;
import com.eldercare.module.profile.vo.DietPreferenceVO;
import com.eldercare.module.profile.vo.ProfileMeVO;
import com.eldercare.module.profile.vo.UploadVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * 个人中心与健康档案接口。
 */
@Tag(name = "个人中心与健康档案")
@RestController
@RequestMapping("/api/profile")
@RequiredArgsConstructor
public class ProfileController {

    private final ProfileService profileService;

    /**
     * 当前用户基本信息 + 档案 + 标签。
     */
    @Operation(summary = "当前用户基本信息与档案")
    @GetMapping("/me")
    public Result<ProfileMeVO> me() {
        return Result.ok(profileService.getMyProfile());
    }

    /**
     * 修改基本信息与档案。
     */
    @Operation(summary = "修改基本信息与档案")
    @PutMapping("/me")
    public Result<Void> updateMe(@RequestBody @Valid ProfileUpdateDTO dto) {
        profileService.updateMyProfile(dto);
        return Result.ok();
    }

    /**
     * 我的体检就诊记录分页。
     */
    @Operation(summary = "体检就诊记录分页")
    @GetMapping("/health-records")
    public Result<PageResult<HealthRecord>> healthRecords(PageQuery query,
                                                          @RequestParam(value = "type", required = false) Integer type) {
        return Result.ok(profileService.pageHealthRecords(query, type));
    }

    /**
     * 新增体检就诊记录。
     */
    @Operation(summary = "新增体检就诊记录")
    @PostMapping("/health-records")
    public Result<Long> createHealthRecord(@RequestBody @Valid HealthRecordDTO dto) {
        return Result.ok(profileService.createHealthRecord(dto));
    }

    /**
     * 修改体检就诊记录。
     */
    @Operation(summary = "修改体检就诊记录")
    @PutMapping("/health-records/{id}")
    public Result<Void> updateHealthRecord(@PathVariable("id") Long id,
                                           @RequestBody @Valid HealthRecordDTO dto) {
        profileService.updateHealthRecord(id, dto);
        return Result.ok();
    }

    /**
     * 删除体检就诊记录。
     */
    @Operation(summary = "删除体检就诊记录")
    @DeleteMapping("/health-records/{id}")
    public Result<Void> deleteHealthRecord(@PathVariable("id") Long id) {
        profileService.deleteHealthRecord(id);
        return Result.ok();
    }

    /**
     * 我的用药记录分页。
     */
    @Operation(summary = "用药记录分页")
    @GetMapping("/medications")
    public Result<PageResult<MedicationRecord>> medications(PageQuery query,
                                                            @RequestParam(value = "active", required = false) Boolean active) {
        return Result.ok(profileService.pageMedications(query, active));
    }

    /**
     * 新增用药记录。
     */
    @Operation(summary = "新增用药记录")
    @PostMapping("/medications")
    public Result<Long> createMedication(@RequestBody @Valid MedicationDTO dto) {
        return Result.ok(profileService.createMedication(dto));
    }

    /**
     * 修改用药记录。
     */
    @Operation(summary = "修改用药记录")
    @PutMapping("/medications/{id}")
    public Result<Void> updateMedication(@PathVariable("id") Long id,
                                         @RequestBody @Valid MedicationDTO dto) {
        profileService.updateMedication(id, dto);
        return Result.ok();
    }

    /**
     * 删除用药记录。
     */
    @Operation(summary = "删除用药记录")
    @DeleteMapping("/medications/{id}")
    public Result<Void> deleteMedication(@PathVariable("id") Long id) {
        profileService.deleteMedication(id);
        return Result.ok();
    }

    /**
     * 查询饮食偏好。
     */
    @Operation(summary = "查询饮食偏好")
    @GetMapping("/diet-preference")
    public Result<DietPreferenceVO> dietPreference() {
        return Result.ok(profileService.getDietPreference());
    }

    /**
     * 保存饮食偏好（整体替换）。
     */
    @Operation(summary = "保存饮食偏好")
    @PutMapping("/diet-preference")
    public Result<Void> saveDietPreference(@RequestBody @Valid DietPreferenceDTO dto) {
        profileService.saveDietPreference(dto);
        return Result.ok();
    }

    /**
     * 查询画像标签。
     */
    @Operation(summary = "查询画像标签")
    @GetMapping("/tags")
    public Result<List<ElderlyTag>> tags(@RequestParam(value = "tagType", required = false) Integer tagType) {
        return Result.ok(profileService.listTags(tagType));
    }

    /**
     * 新增画像标签。
     */
    @Operation(summary = "新增画像标签")
    @PostMapping("/tags")
    public Result<Long> createTag(@RequestBody @Valid TagCreateDTO dto) {
        return Result.ok(profileService.createTag(dto));
    }

    /**
     * 修改画像标签。
     */
    @Operation(summary = "修改画像标签")
    @PutMapping("/tags/{id}")
    public Result<Void> updateTag(@PathVariable("id") Long id,
                                  @RequestBody @Valid TagUpdateDTO dto) {
        profileService.updateTag(id, dto);
        return Result.ok();
    }

    /**
     * 删除画像标签。
     */
    @Operation(summary = "删除画像标签")
    @DeleteMapping("/tags/{id}")
    public Result<Void> deleteTag(@PathVariable("id") Long id) {
        profileService.deleteTag(id);
        return Result.ok();
    }

    /**
     * 上传图片或报告文件。
     */
    @Operation(summary = "上传图片或报告")
    @PostMapping("/upload")
    public Result<UploadVO> upload(@RequestPart("file") MultipartFile file) {
        return Result.ok(profileService.upload(file));
    }
}
