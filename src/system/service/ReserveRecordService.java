package system.service;

import system.common.*;
import system.dao.*;
import system.entity.*;
import system.enums.ReserveStatus;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;
import system.common.annotation.OperationLog;


/**
 * 预约业务逻辑类（饿汉单例 + 状态机 + V4.1 高阶 Stream 统计）
 */
@SuppressWarnings("unused")
public class ReserveRecordService {

    // 饿汉单例
    private static final ReserveRecordService INSTANCE = new ReserveRecordService();
    private ReserveRecordService() {}
    public static ReserveRecordService getInstance() {
        return INSTANCE;
    }

    // 工厂获取 DAO
    private final ReserveRecordDao reserveDao = DaoFactory.getReserveRecordDao();
    private final ResourceDao resourceDao = DaoFactory.getResourceDao();


    /** 提交预约申请 */
    @OperationLog("提交预约申请")
    public Result<Void> submitReserve(String resourceId, String username,
                                      LocalDateTime start, LocalDateTime end, String remark) {
        List<CampusResource> resList = resourceDao.findAllResources();
        CampusResource res = resList.stream().filter(r -> r.getId().equals(resourceId)).findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("资源不存在！"));
        if (!"AVAILABLE".equals(res.getStatus())){
            throw new BusinessException("该资源当前不可预约！");
        }
        if (start.isAfter(end)) {
            throw new BusinessException("开始时间不能晚于结束时间！");
        }
        if (end.isBefore(LocalDateTime.now())) {
            throw new BusinessException("结束时间不能早于当前时间！");
        }

        List<ReserveRecord> records = reserveDao.findAllReserves();
        boolean conflict = records.stream()
                .filter(r -> r.getResourceId().equals(resourceId))
                .filter(r -> r.getStatus() == ReserveStatus.PASS)
                .anyMatch(r -> start.isBefore(r.getReserveEndTime()) && r.getReserveStartTime().isBefore(end));
        if (conflict){
            throw new BusinessException("预约失败：该时间段已被占用！");
        }

        String recordId = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        records.add(new ReserveRecord(recordId, resourceId, username,
                LocalDateTime.now(), start, end, ReserveStatus.PENDING, remark));
        reserveDao.saveAllReserves(records);
        return Result.success("预约申请已提交！单号：" + recordId);
    }

    /** 查询我的预约 */
    public Result<List<ReserveRecord>> getMyReserves(String username) {
        List<ReserveRecord> list = reserveDao.findAllReserves().stream()
                .filter(r -> r.getApplicantUsername().equals(username)).collect(Collectors.toList());
        if (list.isEmpty()) {
            return Result.fail("暂无预约记录。");
        }
        return Result.success("查询成功", list);
    }

    /** 取消预约（状态机控制） */
    @OperationLog("取消预约")
    public Result<Void> cancelReserve(String recordId, String username) {
        List<ReserveRecord> records = reserveDao.findAllReserves();
        ReserveRecord record = records.stream().filter(r -> r.getRecordId().equals(recordId)).findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("找不到该预约记录！"));
        if (!record.getApplicantUsername().equals(username)) {
            throw new PermissionDeniedException("无权取消他人预约！");
        }
        if (record.getStatus() == ReserveStatus.CANCEL){
            throw new BusinessException("该预约已取消，请勿重复操作！");
        }
        if (record.getStatus() == ReserveStatus.REJECT){
            throw new BusinessException("已驳回的预约不可取消！");
        }
        if (record.getStatus() != ReserveStatus.PENDING && record.getStatus() != ReserveStatus.PASS) {
            throw new BusinessException("当前状态不可取消！");
        }
        if (record.getStatus() == ReserveStatus.PASS) {
            List<CampusResource> resList = resourceDao.findAllResources();
            resList.stream().filter(r -> r.getId().equals(record.getResourceId()))
                    .findFirst().ifPresent(r -> r.setStatus("AVAILABLE"));
            resourceDao.saveAllResources(resList);
        }
        record.setStatus(ReserveStatus.CANCEL);
        reserveDao.saveAllReserves(records);
        return Result.success("预约已取消！");
    }

    /** 审核预约（状态机控制） */
    @OperationLog("审核预约")
    public Result<Void> auditReserve(String recordId, boolean isPass, String rejectReason) {
        List<ReserveRecord> records = reserveDao.findAllReserves();
        ReserveRecord record = records.stream().filter(r -> r.getRecordId().equals(recordId)).findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("找不到该预约记录！"));
        if (record.getStatus() != ReserveStatus.PENDING) {
            throw new BusinessException("操作失败：只能审核状态为【待审核】的预约！");
        }
        record.setAuditTime(LocalDateTime.now());
        if (isPass) {
            record.setStatus(ReserveStatus.PASS);
            List<CampusResource> resList = resourceDao.findAllResources();
            resList.stream().filter(r -> r.getId().equals(record.getResourceId()))
                    .findFirst().ifPresent(r -> r.setStatus("OCCUPIED"));
            resourceDao.saveAllResources(resList);
        } else {
            record.setStatus(ReserveStatus.REJECT);
            record.setRejectReason(rejectReason);
        }
        reserveDao.saveAllReserves(records);
        return Result.success("审核完成！");
    }

    /** 获取全部预约 */
    public Result<List<ReserveRecord>> getAllReserves() {
        List<ReserveRecord> list = reserveDao.findAllReserves();
        if (list.isEmpty()) {
            return Result.fail("系统暂无预约记录。");
        }
        return Result.success("查询成功", list);
    }

    /** 条件查询预约 */
    public Result<List<ReserveRecord>> searchReserves(String username, String status) {
        List<ReserveRecord> list = reserveDao.findAllReserves().stream()
                .filter(r -> username.trim().isEmpty() || r.getApplicantUsername().contains(username))
                .filter(r -> status.trim().isEmpty() || r.getStatus().name().equals(status))
                .collect(Collectors.toList());
        if (list.isEmpty()) {
            return Result.fail("未找到匹配的预约记录。");
        }
        return Result.success("查询成功", list);
    }

    // ================= V4.1 新增：4 项高阶 Stream 统计方法 =================

    /**
     * 统计1：按资源分组统计预约数据
     * 使用 Collectors.groupingBy 分组 + 聚合计数
     */
    public Result<List<ResourceStatDTO>> calculateResourceStats() {
        List<ReserveRecord> records = reserveDao.findAllReserves();
        if (records.isEmpty()){
            return Result.fail("暂无预约数据可供统计。");
        }

        List<CampusResource> resources = resourceDao.findAllResources();

        // 按 resourceId 分组
        Map<String, List<ReserveRecord>> groupMap = records.stream()
                .collect(Collectors.groupingBy(ReserveRecord::getResourceId));

        // 流式映射并组装 DTO
        List<ResourceStatDTO> statList = groupMap.entrySet().stream()
                .map(entry -> {
                    String rid = entry.getKey();
                    List<ReserveRecord> list = entry.getValue();
                    long total = list.size();
                    long pass = list.stream().filter(r -> r.getStatus() == ReserveStatus.PASS).count();
                    long reject = list.stream().filter(r -> r.getStatus() == ReserveStatus.REJECT).count();
                    long cancel = list.stream().filter(r -> r.getStatus() == ReserveStatus.CANCEL).count();
                    double rate = total == 0 ? 0 : (double) pass / total;

                    // Optional 查找资源名称
                    String resName = resources.stream()
                            .filter(r -> r.getId().equals(rid))
                            .findFirst()
                            .map(CampusResource::getName)
                            .orElse("资源已删除");

                    return new ResourceStatDTO(rid, resName, total, pass, reject, cancel, rate);
                })
                .sorted(Comparator.comparingLong(ResourceStatDTO::getPassCount).reversed())
                .collect(Collectors.toList());

        return Result.success("资源统计成功", statList);
    }

    /**
     * 统计2：资源热度 TOP N 排行
     * 热度定义：通过次数越高，热度越高
     */
    public Result<List<ResourceStatDTO>> rankPopularResources(int topN) {
        Result<List<ResourceStatDTO>> allStats = calculateResourceStats();
        if (!allStats.isSuccess()){
            return allStats;
        }

        List<ResourceStatDTO> ranked = allStats.getData().stream()
                .sorted(Comparator.comparingLong(ResourceStatDTO::getPassCount).reversed())
                .limit(Math.max(topN, 1))
                .collect(Collectors.toList());

        return Result.success("TOP " + topN + " 热度排行查询成功", ranked);
    }

    /**
     * 统计3：按用户分组统计个人预约情况
     */
    public Result<List<String>> calculateUserStats() {
        List<ReserveRecord> records = reserveDao.findAllReserves();
        if (records.isEmpty()) {
            return Result.fail("暂无预约数据。");
        }

        Map<String, List<ReserveRecord>> userGroup = records.stream()
                .collect(Collectors.groupingBy(ReserveRecord::getApplicantUsername));

        List<String> resultList = userGroup.entrySet().stream()
                .map(entry -> {
                    String user = entry.getKey();
                    List<ReserveRecord> list = entry.getValue();
                    long total = list.size();
                    long pass = list.stream().filter(r -> r.getStatus() == ReserveStatus.PASS).count();
                    long reject = list.stream().filter(r -> r.getStatus() == ReserveStatus.REJECT).count();
                    return "用户:" + user + " | 总提交:" + total + " | 通过:" + pass + " | 驳回:" + reject;
                })
                .collect(Collectors.toList());

        return Result.success("用户统计成功", resultList);
    }

    /**
     * 统计4：全局状态概览统计
     */
    public Result<String> calculateGlobalStatusStats() {
        List<ReserveRecord> records = reserveDao.findAllReserves();
        if (records.isEmpty()) {
            return Result.fail("暂无预约数据。");
        }

        Map<ReserveStatus, Long> statusCount = records.stream()
                .collect(Collectors.groupingBy(ReserveRecord::getStatus, Collectors.counting()));

        long pending = statusCount.getOrDefault(ReserveStatus.PENDING, 0L);
        long pass = statusCount.getOrDefault(ReserveStatus.PASS, 0L);
        long reject = statusCount.getOrDefault(ReserveStatus.REJECT, 0L);
        long cancel = statusCount.getOrDefault(ReserveStatus.CANCEL, 0L);

        String summary = "全局预约汇总 -> 待审核:" + pending + " | 通过:" + pass
                + " | 驳回:" + reject + " | 取消:" + cancel
                + " | 总计:" + records.size();
        return Result.success(summary);
    }
}