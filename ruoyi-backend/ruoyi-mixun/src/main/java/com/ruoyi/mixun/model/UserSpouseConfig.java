package com.ruoyi.mixun.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.ruoyi.mixun.Excel;
import com.ruoyi.mixun.BaseEntity;
import io.swagger.annotations.ApiModel;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

/**
 * 条件对象 userSpouseConfig
 *
 * @author ruoyi
 * @date 2022-12-13
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = false)
@ApiModel(value="UserSpouseConfig对象", description="择偶条件配置 ")
@TableName("w_user_spouse_config")
public class UserSpouseConfig
{
    private static final long serialVersionUID = 1L;

    /** 编号 */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** uid */
    @Excel(name = "uid")
    private Long uid;

    /** 城市 */
    @Excel(name = "城市")
    private String city;

    /** 性别 */
    @Excel(name = "性别")
    private String sex;

    /** 年龄 */
    @Excel(name = "年龄")
    private String age;

    /** 星座 */
    @Excel(name = "星座")
    private String constellation;

    /** 高度 */
    @Excel(name = "高度")
    private String height;

    /** 生肖 */
    @Excel(name = "生肖")
    private String zodiac;




}
