package com.ruoyi.mixun.util.arithmetic;


import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RelateDTO {
    /** 用户id */
    private Long userId;
    /** 商品id */
    private Long talkId;
    /** 指数 */
    private Integer index;

}