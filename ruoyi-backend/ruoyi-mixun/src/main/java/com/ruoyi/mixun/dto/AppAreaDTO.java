package com.ruoyi.mixun.dto;

import com.ruoyi.mixun.model.AppArea;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

/**
 * 省市区街道对象 m_app_area
 *
 * @author ruoyi
 * @date 2022-05-13
 */
@Data
@NoArgsConstructor
@ToString
public class AppAreaDTO {
        private Long id;
        @ApiModelProperty(value = "省" )
        private String province;
        @ApiModelProperty(value = "市" )
        private String city;
        @ApiModelProperty(value = "区" )
        private String area;
        @ApiModelProperty(value = "街道" )
        private String street;


        public static AppAreaDTO build(AppArea appArea){
                AppAreaDTO dto = new AppAreaDTO();
                dto.province = appArea.getProvince();
                dto.city = appArea.getCity();
                dto.area = appArea.getArea();
                dto.street = appArea.getStreet();
                return dto;
        }
}
