package system.entity;

import java.time.LocalDateTime;

/**
 * 操作日志实体类
 * 封装单条操作日志记录，支持文件持久化
 */
@SuppressWarnings("unused")
public class OperationLogRecord {
    private String logId;               // 日志唯一编号
    private String username;            // 操作人用户名
    private LocalDateTime operateTime;  // 操作发生时间
    private String methodFullName;      // 被调用方法全限定名
    private String operationDesc;       // 操作描述（注解 value）
    private String params;              // 方法入参序列化字符串
    private String resultInfo;          // 方法返回 Result 结果信息
    private String exceptionMsg;        // 异常信息，无异常时为空字符串

    public OperationLogRecord() {}

    public OperationLogRecord(String logId, String username, LocalDateTime operateTime,
                              String methodFullName, String operationDesc,
                              String params, String resultInfo, String exceptionMsg) {
        this.logId = logId;
        this.username = username;
        this.operateTime = operateTime;
        this.methodFullName = methodFullName;
        this.operationDesc = operationDesc;
        this.params = params;
        this.resultInfo = resultInfo;
        this.exceptionMsg = exceptionMsg;
    }

    public String getLogId() {
        return logId;
    }
    public void setLogId(String logId) {
        this.logId = logId;
    }
    public String getUsername() {
        return username;
    }
    public void setUsername(String username) {
        this.username = username;
    }
    public LocalDateTime getOperateTime() {
        return operateTime;
    }
    public void setOperateTime(LocalDateTime operateTime) {
        this.operateTime = operateTime;
    }
    public String getMethodFullName() {
        return methodFullName;
    }
    public void setMethodFullName(String methodFullName) {
        this.methodFullName = methodFullName;
    }
    public String getOperationDesc() {
        return operationDesc;
    }
    public void setOperationDesc(String operationDesc) {
        this.operationDesc = operationDesc;
    }
    public String getParams() {
        return params;
    }
    public void setParams(String params) {
        this.params = params;
    }
    public String getResultInfo() {
        return resultInfo;
    }
    public void setResultInfo(String resultInfo) {
        this.resultInfo = resultInfo;
    }
    public String getExceptionMsg() {
        return exceptionMsg;
    }
    public void setExceptionMsg(String exceptionMsg) {
        this.exceptionMsg = exceptionMsg;
    }

    @Override
    public String toString() {
        return "日志ID:" + logId + " | 操作人:" + username +
                " | 时间:" + operateTime + " | 操作:" + operationDesc +
                " | 方法:" + methodFullName + " | 结果:" + resultInfo +
                " | 异常:" + exceptionMsg;
    }
}