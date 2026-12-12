package com.ruoyi.medical.legacy.medical.service.impl;

import com.ruoyi.medical.legacy.medical.entity.Article;
import com.ruoyi.medical.legacy.uniapp.mapper.ArticleMapper;
import com.ruoyi.medical.legacy.medical.service.IArticleService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author xiejie
 * @since 2024-03-25
 */
@Service
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(prefix="medical", name="enabled", havingValue="true")
public class ArticleServiceImpl extends ServiceImpl<ArticleMapper, Article> implements IArticleService {

}
