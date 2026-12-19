package system.dao;

import system.entity.OperationLogRecord;
import java.io.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 日志 DAO（饿汉单例）
 * 职责：内存管理 + operation_log.txt 持久化读写
 */
public class OperationLogDao {
    private static final OperationLogDao INSTANCE = new OperationLogDao();
    private OperationLogDao() {}
    public static OperationLogDao getInstance() { return INSTANCE; }

    private static final String FILE_PATH = "operation_log.txt";
    private final List<OperationLogRecord> memoryList = new ArrayList<>();

    /** 加载所有历史日志到内存 */
    public synchronized void loadLogs() {
        memoryList.clear();
        File f = new File(FILE_PATH);
        if (!f.exists()) {
            return;
        }
        try (BufferedReader r = new BufferedReader(new FileReader(f))) {
            String line;
            while ((line = r.readLine()) != null) {
                String[] d = line.split(",", -1);
                if (d.length >= 8) {
                    memoryList.add(new OperationLogRecord(
                            d[0], d[1], LocalDateTime.parse(d[2]), d[3], d[4], d[5], d[6], d[7]
                    ));
                }
            }
        } catch (Exception e) {
            System.out.println("加载操作日志失败：" + e.getMessage());
        }
    }

    /** 追加日志：内存 + 文件 */
    public synchronized void appendLog(OperationLogRecord record) {
        memoryList.add(record);
        try (BufferedWriter w = new BufferedWriter(new FileWriter(FILE_PATH, true))) {
            String line = record.getLogId() + "," + record.getUsername() + ","
                    + record.getOperateTime() + "," + record.getMethodFullName() + ","
                    + record.getOperationDesc() + "," + record.getParams() + ","
                    + record.getResultInfo() + "," + record.getExceptionMsg();
            w.write(line);
            w.newLine();
        } catch (IOException e) {
            System.out.println("写入操作日志失败：" + e.getMessage());
        }
    }

    public List<OperationLogRecord> getMemoryLogs() {
        return memoryList;
    }
}