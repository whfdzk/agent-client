package com.chenqian.desk.kb;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;
import java.util.Map;

@Mapper
public interface DocMapper extends BaseMapper<Doc> {

    @Update("UPDATE kf_doc SET hits = hits + 1 WHERE id = #{id}")
    int hit(@Param("id") long id);

    @Select("SELECT status, COUNT(*) AS cnt FROM kf_doc GROUP BY status")
    List<Map<String, Object>> countByStatus();

    @Select("SELECT id, title, hits FROM kf_doc WHERE status = 'published' AND hits > 0 ORDER BY hits DESC LIMIT 10")
    List<Map<String, Object>> hottest();
}
