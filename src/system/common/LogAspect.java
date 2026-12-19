package system.common;

import system.common.annotation.OperationLog;
import system.dao.DaoFactory;
import system.dao.OperationLogDao;
import system.entity.OperationLogRecord;

import java.lang.reflect.Method;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.UUID;

/**
 * 日志切面类（纯 JDK 反射实现简易 AOP，泛型方法）
 */
public class LogAspect {

    /**
     * 泛型切面调用方法
     * 使用 <T> 让调用方无需强转，自动推断返回 Result 类型
     */
    @SuppressWarnings("unchecked")
    public static <T> Result<T> invoke(Object target, String methodName, String currentUser, Object... args) {
        OperationLogDao logDao = DaoFactory.getOperationLogDao();
        Result<T> result = null;
        String exceptionMsg = "";
        OperationLog annotation = null;

        try {
            Method method = findMethod(target.getClass(), methodName, args);
            if (method == null) {
                throw new RuntimeException("找不到方法：" + methodName);
            }

            annotation = method.getAnnotation(OperationLog.class);
            if (annotation == null) {
                // 没有注解，直接执行并返回
                return (Result<T>) method.invoke(target, args);
            }

            // 执行目标业务方法
            result = (Result<T>) method.invoke(target, args);

        } catch (Throwable e) {
            Throwable real = e.getCause() != null ? e.getCause() : e;
            exceptionMsg = real.getMessage() == null ? real.toString() : real.getMessage();
            result = Result.fail(exceptionMsg);
        } finally {
            if (annotation != null) {
                String logId = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
                String methodFullName = target.getClass().getName() + "." + methodName;
                String paramsStr = Arrays.toString(args);
                String resultInfo = result == null ? "" :
                        (result.isSuccess() ? "成功:" + result.getMsg() : "失败:" + result.getMsg());

                OperationLogRecord record = new OperationLogRecord(
                        logId,
                        currentUser == null ? "未登录" : currentUser,
                        LocalDateTime.now(),
                        methodFullName,
                        annotation.value(),
                        paramsStr,
                        resultInfo,
                        exceptionMsg
                );
                logDao.appendLog(record);
            }
        }
        return result;
    }

    /**
     * 通过反射根据方法名和参数类型查找目标方法
     */
    private static Method findMethod(Class<?> clazz, String methodName, Object[] args) {
        for (Method m : clazz.getMethods()) {
            if (!m.getName().equals(methodName)) continue;
            Class<?>[] paramTypes = m.getParameterTypes();
            if (paramTypes.length != args.length) continue;
            boolean match = true;
            for (int i = 0; i < paramTypes.length; i++) {
                if (args[i] != null && !paramTypes[i].isAssignableFrom(args[i].getClass())) {
                    if (!(args[i] instanceof Number && (
                            paramTypes[i] == int.class ||
                                    paramTypes[i] == long.class ||
                                    paramTypes[i] == double.class))) {
                        match = false;
                        break;
                    }
                }
            }
            if (match) return m;
        }
        return null;
    }
}