package com.chenqian.desk.user;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("kf_user")
public class User {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String username;
    private String passwordHash;
    private String nickname;
    /** customer 顾客，agent 客服，admin 管理员 */
    private String role;
    /** 1 正常，0 停用 */
    private Integer status;
    private LocalDateTime createdAt;
}
