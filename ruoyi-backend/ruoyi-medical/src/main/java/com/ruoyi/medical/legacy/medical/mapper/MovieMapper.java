package com.ruoyi.medical.legacy.medical.mapper;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.ruoyi.medical.legacy.model.vo.SysMovieQueryVo;
import com.ruoyi.medical.legacy.medical.entity.Movie;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;

/**
 * <p>
 *  Mapper 接口
 * </p>
 *
 * @author xiejie
 * @since 2024-03-27
 */
public interface MovieMapper extends BaseMapper<Movie> {

    IPage<Movie> selectPage(IPage<Movie> p1, @Param("vo") SysMovieQueryVo sysMovieQueryVo);
}
