package com.ruoyi.medical.legacy.uniapp.service.impl;

import com.ruoyi.medical.legacy.uniapp.entity.Voucher;
import com.ruoyi.medical.legacy.medical.mapper.VoucherMapper;
import com.ruoyi.medical.legacy.uniapp.service.IVoucherService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author xiejie
 * @since 2024-04-03
 */
@Service
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(prefix="medical", name="enabled", havingValue="true")
public class VoucherServiceImpl extends ServiceImpl<VoucherMapper, Voucher> implements IVoucherService {

}
