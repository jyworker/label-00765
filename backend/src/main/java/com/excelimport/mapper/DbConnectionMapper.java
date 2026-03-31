package com.excelimport.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.excelimport.entity.DbConnection;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface DbConnectionMapper extends BaseMapper<DbConnection> {
}
