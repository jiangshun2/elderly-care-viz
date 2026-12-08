package com.eldercare.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("sys_user")
public class SystemUser {
    @TableId
    private String id;
    private String username;
    private String displayName;
    private String passwordHash;
    private String roleKey;
    private String staffId;
    /** 审核通过后绑定的养老机构账号 */
    private String institutionId;
    /** 逗号分隔的社区 ID，* 表示全平台。老人和子女注册后应为空，不能默认给全社区。 */
    private String communityScope;
    /** 老人账号对应的档案编号。子女账号不填，改走绑定表。 */
    private String elderId;
    private Boolean enabled;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
