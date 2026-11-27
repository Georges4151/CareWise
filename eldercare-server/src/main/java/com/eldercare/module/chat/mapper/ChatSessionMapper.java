package com.eldercare.module.chat.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.eldercare.module.chat.entity.ChatSession;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface ChatSessionMapper extends BaseMapper<ChatSession> {
}
