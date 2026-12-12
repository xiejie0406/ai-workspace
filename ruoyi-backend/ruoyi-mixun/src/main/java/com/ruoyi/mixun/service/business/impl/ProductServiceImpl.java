package com.ruoyi.mixun.service.business.impl;

import cn.hutool.core.collection.CollUtil;
import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import com.ruoyi.mixun.common.CommonParam;
import com.ruoyi.mixun.constant.ProductTypeConst;
import com.ruoyi.mixun.model.Product;
import com.ruoyi.mixun.dto.business.RechargeProductsReply;
import com.ruoyi.mixun.service.business.IProductService;
import com.ruoyi.mixun.service.business.IUserWalletBalanceService;
import com.ruoyi.mixun.service.business.ProductDao;
import com.ruoyi.mixun.util.BuilderHelper;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@com.ruoyi.mixun.integration.MixunEnabled

@Service("com.ruoyi.mixun.service.business.impl.ProductServiceImpl")
public class ProductServiceImpl implements IProductService {
    @Autowired
    private ProductDao productDao;
    @Autowired
    @Lazy
    IUserWalletBalanceService walletService;


    private final static String DEFAULT_LINK_ID = "default";

    @Override
    public Product getProductByProductId(String productId) {
        return productDao.getProductByProductId(productId);
    }

    @Override
    public RechargeProductsReply listRechargeProducts() {
        //查询默认商品信息,并组装返回
        List<Product> productList = productDao.getProductList(0);
        return toRechargeProductsReply(productList);
    }

    @Override
    public RechargeProductsReply listAppProduct(Long uid, CommonParam commonParam) {
        if (Objects.nonNull(commonParam)){
            Integer deviceType = StringUtils.isNotBlank(commonParam.getDeviceType())? Integer.valueOf(commonParam.getDeviceType()) : commonParam.getOs();
        }
        return toRechargeProductsReply(getProducts(1));
    }


    /**
     * 获得需要过滤的类型,跟剧集无关的商品列表需过滤 解锁全集类型商品
     *
     * @param movieId
     * @return
     */
    private Set<Integer> getProductTypeFilter(Long movieId) {
        Set<Integer> productTypeFilter = Sets.newHashSet();
        if (null == movieId || movieId == 0) {
            productTypeFilter.add(ProductTypeConst.UNBLOCK_MOVIE);
        }
        return productTypeFilter;
    }

    /**
     * 获得排序后的商品列表
     *
     * @return
     */
    private List<Product> getProducts(Integer osType) {
        List<Product> productList = productDao.getProductList(osType);
        return productList.stream().collect(Collectors.toList());
    }

    /**
     * 通过productList组装返回对象
     *
     * @param productList
     * @return
     */
    private RechargeProductsReply toRechargeProductsReply(List<Product> productList) {
        List<RechargeProductsReply.ProductInfo> productInfos = Lists.newArrayList();
        for (Product product : productList) {
            //组装
            productInfos.add(BuilderHelper.of(RechargeProductsReply.ProductInfo::new)
                    .with(RechargeProductsReply.ProductInfo::setVipDay, product.getVipDays())
                    .with(RechargeProductsReply.ProductInfo::setDesc, product.getDescription())
                    .with(RechargeProductsReply.ProductInfo::setCornDesc, product.getCornerDesc())
                    .with(RechargeProductsReply.ProductInfo::setProductId, product.getProductId())
                    .with(RechargeProductsReply.ProductInfo::setCoinAmount, product.getCoinAmount())
                    .with(RechargeProductsReply.ProductInfo::setProductName, product.getProductName())
                    .with(RechargeProductsReply.ProductInfo::setProductType, product.getProductType())
                    .with(RechargeProductsReply.ProductInfo::setProductPrice, product.getProductPrice())
                    .build());
        }

        //若没有选中,则把第一个设为选中
        if (CollUtil.isNotEmpty(productInfos) && !productInfos.stream().map(RechargeProductsReply.ProductInfo::getPickOn).collect(Collectors.toSet()).contains(true)) {
            productInfos.get(0).setPickOn(true);
        }

        return BuilderHelper.of(RechargeProductsReply::new).with(RechargeProductsReply::setProductInfos, productInfos).build();
    }


}
