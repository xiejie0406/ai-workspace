package com.ruoyi.medical.legacy.medical.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.ruoyi.medical.legacy.model.vo.SysMovieQueryVo;
import com.ruoyi.medical.legacy.medical.entity.Movie;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author xiejie
 * @since 2024-03-27
 */
public interface IMovieService extends IService<Movie> {

    IPage<Movie> selectPage(IPage<Movie> p1, SysMovieQueryVo sysMovieQueryVo);
}
