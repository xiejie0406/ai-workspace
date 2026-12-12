package com.ruoyi.medical.legacy.uniapp.service.impl;

import com.ruoyi.medical.legacy.uniapp.entity.VoucherOrder;
import com.ruoyi.medical.legacy.medical.mapper.VoucherOrderMapper;
import com.ruoyi.medical.legacy.uniapp.service.IVoucherOrderService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author xiejie
 * @since 2024-04-04
 */
@Service
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(prefix="medical", name="enabled", havingValue="true")
public class VoucherOrderServiceImpl extends ServiceImpl<VoucherOrderMapper, VoucherOrder> implements IVoucherOrderService {

}
