package com.ruoyi.medical.legacy.medical.controller;


import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import com.ruoyi.medical.legacy.model.vo.SysMovieQueryVo;
import com.ruoyi.medical.legacy.system.common.Result;

import com.ruoyi.medical.legacy.medical.entity.Movie;
import com.ruoyi.medical.legacy.medical.service.IMovieService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;

/**
 * <p>
 * 前端控制器
 * </p>
 *
 * @author xiejie
 * @since 2024-03-14
 */
@Api(tags = "影视管理控制器")
@RestController
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(prefix="medical", name="enabled", havingValue="true")
@org.springframework.security.access.prepost.PreAuthorize("@ss.hasPermi('medical:legacy:manage')")
@RequestMapping("/medical/legacy/system/sysMovie")
public class MovieController {
    @Autowired
    private IMovieService MovieService;

    


    @ApiOperation("根据id获取播放凭证")
    @GetMapping("/getPlayAuth/{id}")
    public Result getPlayAuth(@PathVariable Long id) throws Exception {
        return Result.fail().message("视频点播凭证尚未接入新的受管配置，未调用外部服务");
    }




//    ---> 普通方法

    @GetMapping("/findMovieById/{id}")
    public Result findMovieById(@PathVariable Long id){
        Movie movie = this.MovieService.getById(id);
        return Result.ok(movie);
    }

    @ApiOperation("获取全部影视信息")
    @GetMapping("/findAll")
    public Result findAll() {
        List<Movie> list = this.MovieService.list();
        return Result.ok(list);
    }


    @GetMapping("/{page}/{limit}")
    public Result findMovieByPageQuery(@PathVariable Long page,
                                       @PathVariable Long limit,
                                       SysMovieQueryVo sysMovieQueryVo) {

        IPage<Movie> p1 = new Page<Movie>(page, limit);
        p1 = this.MovieService.selectPage(p1, sysMovieQueryVo);
        return Result.ok(p1);

    }


    @PostMapping("/addMovie")
    public Result addMovie(@RequestBody Movie movie) {
        boolean b = this.MovieService.save(movie);
        if (b) {
            return Result.ok();
        } else {
            return Result.fail();
        }
    }


    @PostMapping("/updateMovie")
    public Result updateMovie(@RequestBody Movie movie) {
        boolean b = this.MovieService.updateById(movie);
        if (b) {
            return Result.ok();
        } else {
            return Result.fail();
        }
    }


    @ApiOperation("根据id去删除一个影视")
    @DeleteMapping("/removeMovie/{id}")
    public Result removeMovie(@PathVariable Long id) {
        boolean b = this.MovieService.removeById(id);
        if (b) {
            return Result.ok();
        } else {
            return Result.fail();
        }
    }


    @DeleteMapping("/removeMovieByIds")
    public Result removeMovieByIds(@RequestBody List<Long> ids) {
        boolean b = this.MovieService.removeByIds(ids);
        if (b) {
            return Result.ok();
        } else {
            return Result.fail();
        }
    }
}

