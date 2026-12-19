package system.controller;

import system.common.LogAspect;
import system.common.Result;
import system.entity.ReserveRecord;
import system.entity.ResourceStatDTO;
import system.service.ReserveRecordService;
import java.time.LocalDateTime;
import java.util.List;

public class ReserveController {
    private static final ReserveController INSTANCE = new ReserveController();
    private ReserveController() {}
    public static ReserveController getInstance() { return INSTANCE; }

    private final ReserveRecordService reserveService = ReserveRecordService.getInstance();

    public Result<Void> handleSubmitReserve(String resourceId, String username,
                                            LocalDateTime start, LocalDateTime end, String remark) {
        return LogAspect.invoke(reserveService, "submitReserve", username,
                resourceId, username, start, end, remark);
    }

    public Result<List<ReserveRecord>> handleGetMyReserves(String username) {
        return LogAspect.invoke(reserveService, "getMyReserves", username, username);
    }

    public Result<Void> handleCancelReserve(String recordId, String username) {
        return LogAspect.invoke(reserveService, "cancelReserve", username, recordId, username);
    }

    public Result<Void> handleAuditReserve(String recordId, boolean isPass, String rejectReason) {
        String currentUser = System.getProperty("currentUser", "未登录");
        return LogAspect.invoke(reserveService, "auditReserve", currentUser, recordId, isPass, rejectReason);
    }

    public Result<List<ReserveRecord>> handleGetAllReserves() {
        String currentUser = System.getProperty("currentUser", "未登录");
        return LogAspect.invoke(reserveService, "getAllReserves", currentUser);
    }

    public Result<List<ReserveRecord>> handleSearchReserves(String username, String status) {
        String currentUser = System.getProperty("currentUser", "未登录");
        return LogAspect.invoke(reserveService, "searchReserves", currentUser, username, status);
    }

    // ===== V4.1 统计转发 =====
    public Result<List<ResourceStatDTO>> handleResourceStats() {
        String currentUser = System.getProperty("currentUser", "未登录");
        return LogAspect.invoke(reserveService, "calculateResourceStats", currentUser);
    }

    public Result<List<ResourceStatDTO>> handlePopularResourceRank(int topN) {
        String currentUser = System.getProperty("currentUser", "未登录");
        return LogAspect.invoke(reserveService, "rankPopularResources", currentUser, topN);
    }

    public Result<List<String>> handleUserStats() {
        String currentUser = System.getProperty("currentUser", "未登录");
        return LogAspect.invoke(reserveService, "calculateUserStats", currentUser);
    }

    public Result<String> handleGlobalStatusStats() {
        String currentUser = System.getProperty("currentUser", "未登录");
        return LogAspect.invoke(reserveService, "calculateGlobalStatusStats", currentUser);
    }
}