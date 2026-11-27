package com.eldercare.module.profile.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 饮食偏好，四类标签分别返回。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class DietPreferenceVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 过敏 */
    private List<String> allergies = new ArrayList<>();

    /** 忌口 */
    private List<String> taboos = new ArrayList<>();

    /** 口味偏好 */
    private List<String> tastes = new ArrayList<>();

    /** 营养需求 */
    private List<String> nutrients = new ArrayList<>();
}
