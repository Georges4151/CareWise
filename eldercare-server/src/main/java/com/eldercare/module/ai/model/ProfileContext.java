package com.eldercare.module.ai.model;

import lombok.Data;
import org.springframework.util.StringUtils;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 送入 Prompt 的用户画像裁剪结果。
 * <p>只包含年龄、地区、慢病、过敏、忌口、营养需求，不含手机号与地址等隐私字段。</p>
 */
@Data
public class ProfileContext implements Serializable {

    private static final long serialVersionUID = 1L;

    private Integer age;

    private String province;

    private String city;

    private List<String> diseases = new ArrayList<>();

    private List<String> allergies = new ArrayList<>();

    private List<String> taboos = new ArrayList<>();

    private List<String> nutritionNeeds = new ArrayList<>();

    /**
     * 地区文本，省 + 市。
     */
    public String getRegion() {
        StringBuilder region = new StringBuilder();
        if (StringUtils.hasText(province)) {
            region.append(province);
        }
        if (StringUtils.hasText(city)) {
            region.append(city);
        }
        return region.toString();
    }

    /**
     * 过敏与忌口合并后的食材词，用于答案后处理校验。
     */
    public List<String> getAllergyWords() {
        List<String> words = new ArrayList<>(allergies);
        for (String taboo : taboos) {
            if (!words.contains(taboo)) {
                words.add(taboo);
            }
        }
        return words;
    }
}
