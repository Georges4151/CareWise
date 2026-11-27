package com.eldercare.module.profile.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.eldercare.common.constant.RedisKeys;
import com.eldercare.common.exception.BizException;
import com.eldercare.common.result.PageQuery;
import com.eldercare.common.result.PageResult;
import com.eldercare.common.result.ResultCode;
import com.eldercare.common.util.RedisUtil;
import com.eldercare.common.util.SecurityUtil;
import com.eldercare.module.profile.dto.DietPreferenceDTO;
import com.eldercare.module.profile.dto.HealthRecordDTO;
import com.eldercare.module.profile.dto.MedicationDTO;
import com.eldercare.module.profile.dto.ProfileUpdateDTO;
import com.eldercare.module.profile.dto.TagCreateDTO;
import com.eldercare.module.profile.dto.TagUpdateDTO;
import com.eldercare.module.profile.entity.ElderlyProfile;
import com.eldercare.module.profile.entity.ElderlyTag;
import com.eldercare.module.profile.entity.HealthRecord;
import com.eldercare.module.profile.entity.MedicationRecord;
import com.eldercare.module.profile.mapper.ElderlyProfileMapper;
import com.eldercare.module.profile.mapper.ElderlyTagExtMapper;
import com.eldercare.module.profile.mapper.ElderlyTagMapper;
import com.eldercare.module.profile.mapper.HealthRecordMapper;
import com.eldercare.module.profile.mapper.MedicationRecordMapper;
import com.eldercare.module.profile.service.ProfileService;
import com.eldercare.module.profile.vo.DietPreferenceVO;
import com.eldercare.module.profile.vo.ProfileMeVO;
import com.eldercare.module.profile.vo.ProfileUserVO;
import com.eldercare.module.profile.vo.UploadVO;
import com.eldercare.module.user.entity.SysUser;
import com.eldercare.module.user.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.Period;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * 个人中心与健康档案服务实现。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProfileServiceImpl implements ProfileService {

    /** 标签类型：2过敏 3忌口 4口味偏好 5营养需求 */
    private static final int TAG_TYPE_ALLERGY = 2;
    private static final int TAG_TYPE_TABOO = 3;
    private static final int TAG_TYPE_TASTE = 4;
    private static final int TAG_TYPE_NUTRIENT = 5;
    private static final List<Integer> DIET_TAG_TYPES =
            Arrays.asList(TAG_TYPE_ALLERGY, TAG_TYPE_TABOO, TAG_TYPE_TASTE, TAG_TYPE_NUTRIENT);

    /** 标签来源：用户手动 */
    private static final int TAG_SOURCE_USER = 2;
    private static final int TAG_CONFIRMED = 1;

    /** 上传限制 */
    private static final long MAX_UPLOAD_SIZE = 10L * 1024 * 1024;
    private static final Set<String> ALLOWED_EXT = Set.of("jpg", "jpeg", "png", "webp", "pdf");
    private static final DateTimeFormatter MONTH_FORMATTER = DateTimeFormatter.ofPattern("yyyyMM");

    private final SysUserMapper sysUserMapper;
    private final ElderlyProfileMapper elderlyProfileMapper;
    private final HealthRecordMapper healthRecordMapper;
    private final MedicationRecordMapper medicationRecordMapper;
    private final ElderlyTagMapper elderlyTagMapper;
    private final ElderlyTagExtMapper elderlyTagExtMapper;
    private final RedisUtil redisUtil;

    @Value("${ec.upload.path:./uploads}")
    private String uploadPath;

    @Value("${ec.upload.url-prefix:/uploads}")
    private String uploadUrlPrefix;

    @Override
    public ProfileMeVO getMyProfile() {
        Long userId = SecurityUtil.getUserId();
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            throw new BizException(ResultCode.UNAUTHORIZED);
        }
        ElderlyProfile profile = getOrCreateProfile(userId);
        List<ElderlyTag> tags = elderlyTagMapper.selectList(new LambdaQueryWrapper<ElderlyTag>()
                .eq(ElderlyTag::getElderlyId, profile.getId())
                .orderByAsc(ElderlyTag::getTagType)
                .orderByDesc(ElderlyTag::getCreateTime));

        ProfileUserVO userVO = new ProfileUserVO(user.getId(), user.getUsername(), user.getRealName(),
                user.getPhone(), user.getAvatar(), user.getRoleCode());
        return new ProfileMeVO(userVO, profile, tags);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateMyProfile(ProfileUpdateDTO dto) {
        Long userId = SecurityUtil.getUserId();
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            throw new BizException(ResultCode.UNAUTHORIZED);
        }

        boolean userChanged = false;
        SysUser userUpdate = new SysUser();
        userUpdate.setId(userId);
        if (StringUtils.hasText(dto.getRealName())) {
            userUpdate.setRealName(dto.getRealName().trim());
            userChanged = true;
        }
        if (StringUtils.hasText(dto.getPhone())) {
            String phone = dto.getPhone().trim();
            if (!phone.equals(user.getPhone())) {
                Long count = sysUserMapper.selectCount(new LambdaQueryWrapper<SysUser>()
                        .eq(SysUser::getPhone, phone)
                        .ne(SysUser::getId, userId));
                if (count != null && count > 0) {
                    throw new BizException(ResultCode.PHONE_REGISTERED);
                }
            }
            userUpdate.setPhone(phone);
            userChanged = true;
        }
        if (dto.getAvatar() != null) {
            userUpdate.setAvatar(dto.getAvatar());
            userChanged = true;
        }
        if (userChanged) {
            sysUserMapper.updateById(userUpdate);
        }

        ElderlyProfile profile = getOrCreateProfile(userId);
        ElderlyProfile profileUpdate = new ElderlyProfile();
        profileUpdate.setId(profile.getId());
        profileUpdate.setAge(dto.getAge());
        profileUpdate.setBirthDate(dto.getBirthDate());
        profileUpdate.setGender(dto.getGender());
        profileUpdate.setProvince(dto.getProvince());
        profileUpdate.setCity(dto.getCity());
        profileUpdate.setDistrict(dto.getDistrict());
        profileUpdate.setAddress(dto.getAddress());
        profileUpdate.setCareType(dto.getCareType());
        profileUpdate.setEmergencyContact(dto.getEmergencyContact());
        profileUpdate.setEmergencyPhone(dto.getEmergencyPhone());
        if (dto.getAge() == null && dto.getBirthDate() != null) {
            profileUpdate.setAge(calcAge(dto.getBirthDate()));
        }
        elderlyProfileMapper.updateById(profileUpdate);

        // 画像缓存可能被问答模块使用，资料变更后失效
        redisUtil.delete(RedisKeys.profile(userId));
    }

    @Override
    public PageResult<HealthRecord> pageHealthRecords(PageQuery query, Integer recordType) {
        ElderlyProfile profile = currentProfile();
        Page<HealthRecord> page = new Page<>(query.getPage(), query.getSize());
        LambdaQueryWrapper<HealthRecord> wrapper = new LambdaQueryWrapper<HealthRecord>()
                .eq(HealthRecord::getElderlyId, profile.getId())
                .eq(recordType != null, HealthRecord::getRecordType, recordType)
                .orderByDesc(HealthRecord::getRecordDate)
                .orderByDesc(HealthRecord::getId);
        return PageResult.of(healthRecordMapper.selectPage(page, wrapper));
    }

    @Override
    public Long createHealthRecord(HealthRecordDTO dto) {
        ElderlyProfile profile = currentProfile();
        HealthRecord record = new HealthRecord();
        record.setElderlyId(profile.getId());
        record.setRecordType(dto.getRecordType());
        record.setRecordDate(dto.getRecordDate());
        record.setHospital(dto.getHospital());
        record.setSummary(dto.getSummary());
        record.setReportUrl(dto.getReportUrl());
        healthRecordMapper.insert(record);
        return record.getId();
    }

    @Override
    public void updateHealthRecord(Long id, HealthRecordDTO dto) {
        ElderlyProfile profile = currentProfile();
        HealthRecord exist = healthRecordMapper.selectById(id);
        if (exist == null) {
            throw new BizException(ResultCode.BIZ_ERROR, "记录不存在");
        }
        checkOwner(exist.getElderlyId(), profile.getId());

        HealthRecord update = new HealthRecord();
        update.setId(id);
        update.setRecordType(dto.getRecordType());
        update.setRecordDate(dto.getRecordDate());
        update.setHospital(dto.getHospital());
        update.setSummary(dto.getSummary());
        update.setReportUrl(dto.getReportUrl());
        healthRecordMapper.updateById(update);
    }

    @Override
    public void deleteHealthRecord(Long id) {
        ElderlyProfile profile = currentProfile();
        HealthRecord exist = healthRecordMapper.selectById(id);
        if (exist == null) {
            throw new BizException(ResultCode.BIZ_ERROR, "记录不存在");
        }
        checkOwner(exist.getElderlyId(), profile.getId());
        healthRecordMapper.deleteById(id);
    }

    @Override
    public PageResult<MedicationRecord> pageMedications(PageQuery query, Boolean active) {
        ElderlyProfile profile = currentProfile();
        Page<MedicationRecord> page = new Page<>(query.getPage(), query.getSize());
        LambdaQueryWrapper<MedicationRecord> wrapper = new LambdaQueryWrapper<MedicationRecord>()
                .eq(MedicationRecord::getElderlyId, profile.getId());
        if (active != null) {
            if (active) {
                wrapper.and(w -> w.isNull(MedicationRecord::getEndDate)
                        .or().ge(MedicationRecord::getEndDate, LocalDate.now()));
            } else {
                wrapper.isNotNull(MedicationRecord::getEndDate)
                        .lt(MedicationRecord::getEndDate, LocalDate.now());
            }
        }
        wrapper.orderByDesc(MedicationRecord::getStartDate).orderByDesc(MedicationRecord::getId);
        return PageResult.of(medicationRecordMapper.selectPage(page, wrapper));
    }

    @Override
    public Long createMedication(MedicationDTO dto) {
        ElderlyProfile profile = currentProfile();
        MedicationRecord record = new MedicationRecord();
        record.setElderlyId(profile.getId());
        record.setDrugName(dto.getDrugName().trim());
        record.setDosage(dto.getDosage());
        record.setFrequency(dto.getFrequency());
        record.setStartDate(dto.getStartDate());
        record.setEndDate(dto.getEndDate());
        record.setRemark(dto.getRemark());
        medicationRecordMapper.insert(record);
        return record.getId();
    }

    @Override
    public void updateMedication(Long id, MedicationDTO dto) {
        ElderlyProfile profile = currentProfile();
        MedicationRecord exist = medicationRecordMapper.selectById(id);
        if (exist == null) {
            throw new BizException(ResultCode.BIZ_ERROR, "用药记录不存在");
        }
        checkOwner(exist.getElderlyId(), profile.getId());

        MedicationRecord update = new MedicationRecord();
        update.setId(id);
        update.setDrugName(dto.getDrugName().trim());
        update.setDosage(dto.getDosage());
        update.setFrequency(dto.getFrequency());
        update.setStartDate(dto.getStartDate());
        update.setEndDate(dto.getEndDate());
        update.setRemark(dto.getRemark());
        medicationRecordMapper.updateById(update);
    }

    @Override
    public void deleteMedication(Long id) {
        ElderlyProfile profile = currentProfile();
        MedicationRecord exist = medicationRecordMapper.selectById(id);
        if (exist == null) {
            throw new BizException(ResultCode.BIZ_ERROR, "用药记录不存在");
        }
        checkOwner(exist.getElderlyId(), profile.getId());
        medicationRecordMapper.deleteById(id);
    }

    @Override
    public DietPreferenceVO getDietPreference() {
        ElderlyProfile profile = currentProfile();
        List<ElderlyTag> tags = elderlyTagMapper.selectList(new LambdaQueryWrapper<ElderlyTag>()
                .eq(ElderlyTag::getElderlyId, profile.getId())
                .in(ElderlyTag::getTagType, DIET_TAG_TYPES)
                .orderByAsc(ElderlyTag::getCreateTime));

        DietPreferenceVO vo = new DietPreferenceVO();
        for (ElderlyTag tag : tags) {
            Integer type = tag.getTagType();
            if (type == null || !StringUtils.hasText(tag.getTagValue())) {
                continue;
            }
            switch (type) {
                case TAG_TYPE_ALLERGY -> vo.getAllergies().add(tag.getTagValue());
                case TAG_TYPE_TABOO -> vo.getTaboos().add(tag.getTagValue());
                case TAG_TYPE_TASTE -> vo.getTastes().add(tag.getTagValue());
                case TAG_TYPE_NUTRIENT -> vo.getNutrients().add(tag.getTagValue());
                default -> {
                }
            }
        }
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveDietPreference(DietPreferenceDTO dto) {
        ElderlyProfile profile = currentProfile();
        // 整体替换：先物理清理这四类标签（含历史逻辑删除行），再批量写入
        elderlyTagExtMapper.deleteByTagTypes(profile.getId(), DIET_TAG_TYPES);
        insertDietTags(profile.getId(), TAG_TYPE_ALLERGY, dto.getAllergies());
        insertDietTags(profile.getId(), TAG_TYPE_TABOO, dto.getTaboos());
        insertDietTags(profile.getId(), TAG_TYPE_TASTE, dto.getTastes());
        insertDietTags(profile.getId(), TAG_TYPE_NUTRIENT, dto.getNutrients());
        redisUtil.delete(RedisKeys.profile(SecurityUtil.getUserId()));
    }

    @Override
    public List<ElderlyTag> listTags(Integer tagType) {
        ElderlyProfile profile = currentProfile();
        return elderlyTagMapper.selectList(new LambdaQueryWrapper<ElderlyTag>()
                .eq(ElderlyTag::getElderlyId, profile.getId())
                .eq(tagType != null, ElderlyTag::getTagType, tagType)
                .orderByAsc(ElderlyTag::getTagType)
                .orderByDesc(ElderlyTag::getCreateTime));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createTag(TagCreateDTO dto) {
        ElderlyProfile profile = currentProfile();
        String value = dto.getTagValue().trim();
        ElderlyTag exist = findActiveTag(profile.getId(), dto.getTagType(), value);
        if (exist != null) {
            // 幂等：相同标签直接返回已有ID
            return exist.getId();
        }
        // 清理可能存在的逻辑删除历史行，避免唯一键冲突
        elderlyTagExtMapper.deletePhysically(profile.getId(), dto.getTagType(), value);

        ElderlyTag tag = new ElderlyTag();
        tag.setElderlyId(profile.getId());
        tag.setTagType(dto.getTagType());
        tag.setTagValue(value);
        tag.setSource(TAG_SOURCE_USER);
        tag.setConfirmed(TAG_CONFIRMED);
        elderlyTagMapper.insert(tag);
        redisUtil.delete(RedisKeys.profile(SecurityUtil.getUserId()));
        return tag.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateTag(Long id, TagUpdateDTO dto) {
        ElderlyProfile profile = currentProfile();
        ElderlyTag exist = elderlyTagMapper.selectById(id);
        if (exist == null) {
            throw new BizException(ResultCode.BIZ_ERROR, "标签不存在");
        }
        checkOwner(exist.getElderlyId(), profile.getId());

        ElderlyTag update = new ElderlyTag();
        update.setId(id);
        if (dto.getTagValue() != null) {
            String value = dto.getTagValue().trim();
            if (!StringUtils.hasText(value)) {
                throw new BizException(ResultCode.PARAM_ERROR, "标签内容不能为空");
            }
            if (!value.equals(exist.getTagValue())) {
                ElderlyTag duplicate = findActiveTag(profile.getId(), exist.getTagType(), value);
                if (duplicate != null) {
                    throw new BizException(ResultCode.PARAM_ERROR, "该标签已存在");
                }
                elderlyTagExtMapper.deletePhysically(profile.getId(), exist.getTagType(), value);
                update.setTagValue(value);
            }
        }
        update.setConfirmed(dto.getConfirmed());
        elderlyTagMapper.updateById(update);
        redisUtil.delete(RedisKeys.profile(SecurityUtil.getUserId()));
    }

    @Override
    public void deleteTag(Long id) {
        ElderlyProfile profile = currentProfile();
        ElderlyTag exist = elderlyTagMapper.selectById(id);
        if (exist == null) {
            throw new BizException(ResultCode.BIZ_ERROR, "标签不存在");
        }
        checkOwner(exist.getElderlyId(), profile.getId());
        elderlyTagMapper.deleteById(id);
        redisUtil.delete(RedisKeys.profile(SecurityUtil.getUserId()));
    }

    @Override
    public UploadVO upload(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BizException(ResultCode.PARAM_ERROR, "请选择要上传的文件");
        }
        if (file.getSize() > MAX_UPLOAD_SIZE) {
            throw new BizException(ResultCode.PARAM_ERROR, "文件大小不能超过 10MB");
        }
        String originalName = StringUtils.hasText(file.getOriginalFilename())
                ? file.getOriginalFilename() : "file";
        String ext = StringUtils.getFilenameExtension(originalName);
        ext = ext == null ? "" : ext.toLowerCase(Locale.ROOT);
        if (!ALLOWED_EXT.contains(ext)) {
            throw new BizException(ResultCode.PARAM_ERROR, "仅支持 jpg/jpeg/png/webp/pdf 格式");
        }

        String month = LocalDate.now().format(MONTH_FORMATTER);
        String fileName = UUID.randomUUID().toString().replace("-", "") + "." + ext;
        Path dir = Paths.get(uploadPath, month).toAbsolutePath().normalize();
        try {
            Files.createDirectories(dir);
            file.transferTo(dir.resolve(fileName).toFile());
        } catch (IOException e) {
            log.error("文件上传失败：{}", e.getMessage(), e);
            throw new BizException(ResultCode.SYSTEM_ERROR, "文件上传失败，请稍后再试");
        }

        String url = normalizeUrlPrefix() + "/" + month + "/" + fileName;
        return new UploadVO(url, originalName);
    }

    // ------------------------------------------------------------------
    // 内部方法
    // ------------------------------------------------------------------

    /**
     * 获取当前登录用户的档案，不存在则自动创建空档案。
     */
    private ElderlyProfile getOrCreateProfile(Long userId) {
        ElderlyProfile profile = elderlyProfileMapper.selectOne(new LambdaQueryWrapper<ElderlyProfile>()
                .eq(ElderlyProfile::getUserId, userId)
                .last("limit 1"));
        if (profile == null) {
            profile = new ElderlyProfile();
            profile.setUserId(userId);
            profile.setGender(0);
            elderlyProfileMapper.insert(profile);
        }
        return profile;
    }

    private ElderlyProfile currentProfile() {
        return getOrCreateProfile(SecurityUtil.getUserId());
    }

    private void checkOwner(Long elderlyId, Long currentElderlyId) {
        if (!Objects.equals(elderlyId, currentElderlyId)) {
            throw new BizException(ResultCode.FORBIDDEN, "无权操作");
        }
    }

    private ElderlyTag findActiveTag(Long elderlyId, Integer tagType, String tagValue) {
        return elderlyTagMapper.selectOne(new LambdaQueryWrapper<ElderlyTag>()
                .eq(ElderlyTag::getElderlyId, elderlyId)
                .eq(ElderlyTag::getTagType, tagType)
                .eq(ElderlyTag::getTagValue, tagValue)
                .last("limit 1"));
    }

    private void insertDietTags(Long elderlyId, Integer tagType, List<String> values) {
        if (values == null || values.isEmpty()) {
            return;
        }
        Set<String> distinct = new LinkedHashSet<>();
        for (String value : values) {
            if (!StringUtils.hasText(value)) {
                continue;
            }
            String trimmed = value.trim();
            if (trimmed.length() > 50) {
                trimmed = trimmed.substring(0, 50);
            }
            distinct.add(trimmed);
        }
        for (String value : distinct) {
            ElderlyTag tag = new ElderlyTag();
            tag.setElderlyId(elderlyId);
            tag.setTagType(tagType);
            tag.setTagValue(value);
            tag.setSource(TAG_SOURCE_USER);
            tag.setConfirmed(TAG_CONFIRMED);
            elderlyTagMapper.insert(tag);
        }
    }

    private Integer calcAge(LocalDate birthDate) {
        if (birthDate == null || birthDate.isAfter(LocalDate.now())) {
            return null;
        }
        return Period.between(birthDate, LocalDate.now()).getYears();
    }

    private String normalizeUrlPrefix() {
        String prefix = StringUtils.hasText(uploadUrlPrefix) ? uploadUrlPrefix.trim() : "/uploads";
        while (prefix.endsWith("/")) {
            prefix = prefix.substring(0, prefix.length() - 1);
        }
        return prefix;
    }
}
