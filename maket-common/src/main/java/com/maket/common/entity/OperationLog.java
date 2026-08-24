package com.maket.common.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

/**
 * 操作日志
 */
@TableName("t_operation_log")
public class OperationLog extends BaseEntity {

    private Long userId; // 操作人ID
    private String username; // 操作人用户名
    private String userRole; // 用户角色
    private String module; // 操作模块
    private String operation; // 操作类型（新增/修改/删除/查询）
    private String method; // 请求方法
    private String url; // 请求URL
    private String params; // 请求参数（JSON）
    private String result; // 返回结果（JSON）
    private Integer status; // 操作状态 0失败 1成功
    private String errorMsg; // 错误信息
    private Long duration; // 执行时长（毫秒）
    private String ip; // 客户端IP
    private String userAgent; // 用户代理

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getUserRole() { return userRole; }
    public void setUserRole(String userRole) { this.userRole = userRole; }
    public String getModule() { return module; }
    public void setModule(String module) { this.module = module; }
    public String getOperation() { return operation; }
    public void setOperation(String operation) { this.operation = operation; }
    public String getMethod() { return method; }
    public void setMethod(String method) { this.method = method; }
    public String getUrl() { return url; }
    public void setUrl(String url) { this.url = url; }
    public String getParams() { return params; }
    public void setParams(String params) { this.params = params; }
    public String getResult() { return result; }
    public void setResult(String result) { this.result = result; }
    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
    public String getErrorMsg() { return errorMsg; }
    public void setErrorMsg(String errorMsg) { this.errorMsg = errorMsg; }
    public Long getDuration() { return duration; }
    public void setDuration(Long duration) { this.duration = duration; }
    public String getIp() { return ip; }
    public void setIp(String ip) { this.ip = ip; }
    public String getUserAgent() { return userAgent; }
    public void setUserAgent(String userAgent) { this.userAgent = userAgent; }
}