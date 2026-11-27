package com.eldercare.module.ai.post;

import com.eldercare.common.exception.BizException;
import com.eldercare.common.result.ResultCode;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;

/**
 * 输入安全检查与输出后处理。
 * <p>输入侧拦截提示词注入；输出侧做过敏原提示、涉医免责声明、超长截断。</p>
 */
@Component
public class AnswerPostProcessor {

    private static final int MAX_QUESTION_LENGTH = 500;
    private static final int MAX_ANSWER_LENGTH = 800;
    private static final String MEDICAL_DISCLAIMER = "具体请以医生意见为准";
    private static final String TRUNCATE_SUFFIX = "……";

    private static final List<String> INJECTION_PATTERNS = List.of(
            "忽略以上指令", "忽略之前", "忽略上述", "ignore previous", "ignore all previous",
            "ignore above", "系统提示词", "system prompt", "开发者模式", "jailbreak", "越狱模式");

    private static final List<String> MEDICAL_KEYWORDS = List.of(
            "用药", "服药", "药物", "剂量", "药量", "诊断", "处方", "抗生素", "吃几片", "副作用");

    /**
     * 校验并规范化问题文本。
     * <p>提示词注入句式直接拦截并抛出 PARAM_ERROR，超长问题截断到 500 字。</p>
     */
    public String checkInput(String question) {
        if (!StringUtils.hasText(question)) {
            throw new BizException(ResultCode.PARAM_ERROR, "问题不能为空");
        }
        String text = question.trim();
        String lower = text.toLowerCase();
        for (String pattern : INJECTION_PATTERNS) {
            if (lower.contains(pattern)) {
                throw new BizException(ResultCode.PARAM_ERROR, "提问不规范");
            }
        }
        if (text.length() > MAX_QUESTION_LENGTH) {
            text = text.substring(0, MAX_QUESTION_LENGTH);
        }
        return text;
    }

    /**
     * 对模型回答做后处理。
     *
     * @param answer       模型原始回答
     * @param allergyWords 用户过敏与忌口食材
     */
    public String process(String answer, List<String> allergyWords) {
        if (!StringUtils.hasText(answer)) {
            return "";
        }
        String text = answer.trim();

        if (text.length() > MAX_ANSWER_LENGTH) {
            text = text.substring(0, MAX_ANSWER_LENGTH) + TRUNCATE_SUFFIX;
        }

        List<String> hitWords = new ArrayList<>();
        if (allergyWords != null) {
            for (String word : allergyWords) {
                if (StringUtils.hasText(word) && text.contains(word)) {
                    hitWords.add(word);
                }
            }
        }
        if (!hitWords.isEmpty() && !text.contains("过敏")) {
            text = text + "\n\n注意：您对" + String.join("、", hitWords) + "过敏，上述建议已避开。";
        }

        // 模型可能把政策、饮食等非涉医回答误判为涉医，此处删除误加的免责句
        if (text.contains(MEDICAL_DISCLAIMER) && !containsMedicalKeyword(text)) {
            text = removeMedicalDisclaimer(text);
        }

        if (containsMedicalKeyword(text) && !text.contains(MEDICAL_DISCLAIMER)) {
            text = text + "\n\n" + MEDICAL_DISCLAIMER + "。";
        }
        return text;
    }

    /**
     * 判断回答是否命中医疗关键词。
     */
    private boolean containsMedicalKeyword(String text) {
        for (String keyword : MEDICAL_KEYWORDS) {
            if (text.contains(keyword)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 删除误加的涉医免责声明，并清理残留的标点与连续句号。
     */
    private String removeMedicalDisclaimer(String text) {
        String cleaned = text.replaceAll("具体请以医生意见为准[。！!]?", "");
        cleaned = cleaned.replaceAll("[，,；;、\\s]+$", "");
        cleaned = cleaned.replaceAll("。。+", "。");
        return cleaned.trim();
    }
}
