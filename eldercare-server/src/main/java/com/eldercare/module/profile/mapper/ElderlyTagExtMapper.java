package com.eldercare.module.profile.mapper;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Collection;

/**
 * 画像标签扩展 Mapper。
 * <p>elderly_tag 存在唯一键 (elderly_id, tag_type, tag_value)，逻辑删除后原行仍占用唯一键，
 * 因此重新写入同一标签前需要物理清理历史行，避免唯一键冲突。</p>
 */
@Mapper
public interface ElderlyTagExtMapper {

    /**
     * 物理删除指定老人、类型、标签值的历史行（含已逻辑删除）。
     */
    @Delete("DELETE FROM elderly_tag WHERE elderly_id = #{elderlyId} AND tag_type = #{tagType} AND tag_value = #{tagValue}")
    int deletePhysically(@Param("elderlyId") Long elderlyId,
                         @Param("tagType") Integer tagType,
                         @Param("tagValue") String tagValue);

    /**
     * 物理删除指定老人若干标签类型的全部行（含已逻辑删除），用于饮食偏好整体替换。
     */
    @Delete("<script>DELETE FROM elderly_tag WHERE elderly_id = #{elderlyId} AND tag_type IN "
            + "<foreach collection='tagTypes' item='tagType' open='(' separator=',' close=')'>#{tagType}</foreach>"
            + "</script>")
    int deleteByTagTypes(@Param("elderlyId") Long elderlyId,
                         @Param("tagTypes") Collection<Integer> tagTypes);
}
