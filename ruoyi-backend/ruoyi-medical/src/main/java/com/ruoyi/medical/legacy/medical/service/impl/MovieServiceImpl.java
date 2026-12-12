package com.ruoyi.medical.legacy.medical.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.ruoyi.medical.legacy.model.vo.SysMovieQueryVo;
import com.ruoyi.medical.legacy.medical.entity.Movie;
import com.ruoyi.medical.legacy.medical.mapper.MovieMapper;
import com.ruoyi.medical.legacy.medical.service.IMovieService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author xiejie
 * @since 2024-03-27
 */
@Service
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(prefix="medical", name="enabled", havingValue="true")
public class MovieServiceImpl extends ServiceImpl<MovieMapper, Movie> implements IMovieService {

    @Override
    public IPage<Movie> selectPage(IPage<Movie> p1, SysMovieQueryVo sysMovieQueryVo) {
        return this.baseMapper.selectPage(p1, sysMovieQueryVo);
    }
}
