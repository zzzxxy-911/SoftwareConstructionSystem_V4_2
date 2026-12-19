package system.controller;

import system.common.Result;
import system.dao.OperationLogDao;
import system.entity.OperationLogRecord;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 日志查询控制器
 */
public class LogController {
    private static final LogController INSTANCE = new LogController();
    private LogController() {}
    public static LogController getInstance() {
        return INSTANCE;
    }

    private final OperationLogDao logDao = OperationLogDao.getInstance();

    public Result<List<OperationLogRecord>> handleAllLogs() {
        List<OperationLogRecord> logs = logDao.getMemoryLogs().stream()
                .sorted(Comparator.comparing(OperationLogRecord::getOperateTime).reversed())
                .collect(Collectors.toList());
        if (logs.isEmpty()) {
            return Result.fail("暂无操作日志。");
        }
        return Result.success("查询成功", logs);
    }

    public Result<List<OperationLogRecord>> handleUserLogs(String username) {
        List<OperationLogRecord> logs = logDao.getMemoryLogs().stream()
                .filter(r -> r.getUsername().equals(username))
                .sorted(Comparator.comparing(OperationLogRecord::getOperateTime).reversed())
                .collect(Collectors.toList());
        if (logs.isEmpty()) {
            return Result.fail("该用户暂无操作日志。");
        }
        return Result.success("查询成功", logs);
    }
}