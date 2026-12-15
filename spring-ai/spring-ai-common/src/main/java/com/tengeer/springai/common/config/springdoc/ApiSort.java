package com.tengeer.springai.common.config.springdoc;

import java.lang.annotation.*;

/**
 * Swagger UI 排序控制注解，可标注在 Controller 类上和方法上
 */
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface ApiSort {

    /**
     * 排序权重，越小越靠前
     */
    int value() default Integer.MAX_VALUE;
}
