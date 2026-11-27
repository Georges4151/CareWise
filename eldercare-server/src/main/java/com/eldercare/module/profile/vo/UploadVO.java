package com.eldercare.module.profile.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 文件上传结果。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UploadVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 可访问的相对地址，如 /uploads/202611/xxx.png */
    private String url;

    /** 原始文件名 */
    private String name;
}
