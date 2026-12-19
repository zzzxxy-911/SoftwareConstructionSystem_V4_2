package system.common.annotation;

import java.lang.annotation.*;

/**
 * 自定义操作日志注解
 * 仅可标注在方法上，运行时保留，供反射读取
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface OperationLog {
    /** 操作描述，例如："新增校园资源"、"提交预约申请" */
    String value();
}