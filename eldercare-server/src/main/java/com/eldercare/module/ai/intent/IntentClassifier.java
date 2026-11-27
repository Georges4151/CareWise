package com.eldercare.module.ai.intent;

import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 规则关键词意图分类器，输出意图标签与置信度。
 * <p>命中关键词越多，置信度越高；均未命中时归为闲聊。</p>
 */
@Component
public class IntentClassifier {

    /** 政策类 */
    public static final String POLICY = "POLICY";
    /** 健康饮食类 */
    public static final String DIET = "DIET";
    /** 生活服务类 */
    public static final String SERVICE = "SERVICE";
    /** 闲聊 */
    public static final String CHITCHAT = "CHITCHAT";

    private static final Map<String, List<String>> KEYWORD_MAPPING = new LinkedHashMap<>();

    static {
        KEYWORD_MAPPING.put(POLICY, List.of(
                "政策", "补贴", "申请", "办理", "长护险", "助餐", "养老", "医保", "报销",
                "待遇", "资格", "福利", "备案", "评估", "政府", "社区补贴"));
        KEYWORD_MAPPING.put(DIET, List.of(
                "吃", "菜", "食谱", "高血压", "糖尿病", "忌口", "饮食", "营养", "低盐",
                "低糖", "做法", "食材", "早餐", "午餐", "晚餐", "水果", "血脂", "养生"));
        KEYWORD_MAPPING.put(SERVICE, List.of(
                "上门", "家政", "陪护", "助浴", "维修", "护理", "保洁", "理发", "送餐",
                "照护", "服务", "打扫", "陪诊"));
    }

    private static final double BASE_CONFIDENCE = 0.45D;
    private static final double STEP_CONFIDENCE = 0.15D;
    private static final double MAX_CONFIDENCE = 0.95D;
    private static final double CHITCHAT_CONFIDENCE = 0.3D;

    /**
     * 分类问题意图。
     */
    public IntentResult classify(String question) {
        String text = question == null ? "" : question;
        String bestIntent = CHITCHAT;
        int maxHits = 0;
        for (Map.Entry<String, List<String>> entry : KEYWORD_MAPPING.entrySet()) {
            int hits = 0;
            for (String keyword : entry.getValue()) {
                if (text.contains(keyword)) {
                    hits++;
                }
            }
            if (hits > maxHits) {
                maxHits = hits;
                bestIntent = entry.getKey();
            }
        }
        if (maxHits == 0) {
            return new IntentResult(CHITCHAT, CHITCHAT_CONFIDENCE);
        }
        double confidence = Math.min(MAX_CONFIDENCE, BASE_CONFIDENCE + STEP_CONFIDENCE * maxHits);
        return new IntentResult(bestIntent, Math.round(confidence * 1000D) / 1000D);
    }
}
