package com.ruoyi.mixun.util.arithmetic;

import cn.hutool.core.collection.CollectionUtil;
import lombok.extern.slf4j.Slf4j;


import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
public class UserCF {

    /**
     * 方法描述: 推荐商品id列表
     *
     * @param userId 当前用户
     * @param list   用户商品评分数据
     * @return {@link List<Integer>}
     */
    public static List<Long> recommend(Long userId, List<RelateDTO> list) {
        // 按用户分组
        Map<Long, List<RelateDTO>> userMap = list.stream().collect(Collectors.groupingBy(RelateDTO::getUserId));
        // 获取其他用户与当前用户的关系值
        Map<Long, Double> userDisMap = CoreMath.computeNeighbor(userId, userMap, 0);
        if (CollectionUtil.isEmpty(userDisMap)) {
            return Collections.emptyList();
        }
        // 获取关系最近的用户
        double maxValue = Collections.max(userDisMap.values());
        Set<Long> userIds = userDisMap.entrySet().stream().filter(e -> e.getValue() == maxValue).map(Map.Entry::getKey).collect(Collectors.toSet());
        log.info("当前用户与最近邻用户关系值:{}", userDisMap);
        // 取关系最近的用户
        Long nearestUserId = userIds.stream().findAny().orElse(null);
        if (nearestUserId == null) {
            return Collections.emptyList();
        }
        // 最近邻用户看过商品列表
        List<Long> neighborItems = userMap.get(nearestUserId).stream().map(RelateDTO::getTalkId).collect(Collectors.toList());
        log.info("最近邻用户说说列表:{}", neighborItems);
        // 指定用户看过商品列表
        List<Long> userItems = userMap.get(userId).stream().map(RelateDTO::getTalkId).collect(Collectors.toList());
        log.info("当前用户说说列表:{}", userItems);
        // 找到最近邻看过，但是该用户没看过的商品
        neighborItems.removeAll(userItems);
        return neighborItems;
    }

}
