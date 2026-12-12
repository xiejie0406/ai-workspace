package com.ruoyi.medical.legacy.uniapp.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * <p>
 *
 * </p>
 *
 * @author xiejie
 * @since 2024-04-05
 */
@Getter
@Setter
@TableName("article_detail")
@ApiModel(value = "ArticleDetail对象", description = "")
public class ArticleDetail {


    private Long id;

    private String title;

    private String author;

    private LocalDateTime posttime;

    private String content;


}
