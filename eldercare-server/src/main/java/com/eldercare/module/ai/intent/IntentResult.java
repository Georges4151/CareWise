package com.eldercare.module.ai.intent;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 意图识别结果。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class IntentResult implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 意图标签 POLICY / DIET / SERVICE / CHITCHAT */
    private String intent;

    /** 置信度 0~1 */
    private double confidence;
}
