package com.tumorinsight.ai.config;

import java.lang.annotation.*;

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RateLimit {
    int limit() default 20;           // 每分钟请求次数
    int duration() default 60;        // 时间窗口（秒）
}
