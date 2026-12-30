package com.chenqian.desk.shop;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;

@Data
@TableName("kf_product")
public class Product {
    private Long id;
    private String name;
    private String model;
    private BigDecimal price;
    private Integer warrantyMonths;
    private String intro;
}
