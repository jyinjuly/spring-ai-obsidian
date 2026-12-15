package com.tengeer.springai.common.config.springdoc;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.Paths;
import io.swagger.v3.oas.models.tags.Tag;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.beans.BeansException;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.bind.annotation.RestController;

import java.util.*;

/**
 * SpringDoc / Swagger UI 通用排序配置
 *
 * <p>
 * 通过 {@link ApiSort} 注解实现 Controller（Tag）和 Method（Operation）两级排序。
 * </p>
 *
 * <h3>排序规则</h3>
 * <ul>
 *   <li><b>Tag 顺序：</b>读取所有 {@code @RestController} 类上的 {@link ApiSort}，
 *       按 {@code value} 升序排列（小 → 前）；未标注的排最后</li>
 *   <li><b>Operation 顺序：</b>读取方法上的 {@link ApiSort}，
 *       按 {@code value} 升序排列；未标注的排最后</li>
 * </ul>
 */
@Configuration
public class SpringDocConfig implements ApplicationContextAware {

    private ApplicationContext applicationContext;

    @Override
    public void setApplicationContext(ApplicationContext applicationContext) throws BeansException {
        this.applicationContext = applicationContext;
    }

    /**
     * 步骤 1：将 {@link ApiSort} 注解值注入到每个 Operation 的扩展属性中。
     * <p>
     * {@link OperationCustomizer} 持有 {@code HandlerMethod}，可以直接拿到
     * Controller 类和方法上的注解，这是连接"注解"和"OpenAPI 模型"的桥梁。
     * </p>
     */
    @Bean
    public OperationCustomizer apiSortOperationCustomizer() {
        return (operation, handlerMethod) -> {
            // 方法级排序值
            ApiSort methodSort = handlerMethod.getMethodAnnotation(ApiSort.class);
            if (methodSort != null) {
                operation.addExtension("x-sort-order", methodSort.value());
            }

            // 类级排序值（用于 Tag 排序）
            Class<?> beanType = handlerMethod.getBeanType();
            ApiSort classSort = beanType.getAnnotation(ApiSort.class);
            if (classSort != null) {
                operation.addExtension("x-tag-sort-order", classSort.value());
            }

            // Tag name（用于将 Operation 归属到正确的分组）
            io.swagger.v3.oas.annotations.tags.Tag classTag =
                    beanType.getAnnotation(io.swagger.v3.oas.annotations.tags.Tag.class);
            if (classTag != null) {
                operation.addExtension("x-tag-name", classTag.name());
            }

            return operation;
        };
    }

    /**
     * 步骤 2：根据扩展属性重新排列 Tags 和 Paths。
     */
    @Bean
    public OpenApiCustomizer apiSortOpenApiCustomizer() {
        return openApi -> {
            sortTags(openApi);
            sortPaths(openApi);
        };
    }

    /**
     * 排序全局 Tags 列表（Swagger UI 侧边栏的 Tag 顺序）。
     */
    private void sortTags(OpenAPI openApi) {
        List<Tag> tags = openApi.getTags();
        if (tags == null || tags.isEmpty()) {
            return;
        }

        Map<String, Integer> tagOrderMap = buildTagOrderMap();

        tags.sort(Comparator.comparingInt(
                (Tag t) -> tagOrderMap.getOrDefault(t.getName(), Integer.MAX_VALUE)));
    }

    /**
     * 排序 Paths（每个 Tag 内部的 Operation 顺序）。
     * <p>
     * 先按 Tag 分组，组内按 {@code x-sort-order} 排序，
     * 最后重建 Paths（{@link LinkedHashMap} 保证插入顺序）。
     * </p>
     */
    private void sortPaths(OpenAPI openApi) {
        Paths paths = openApi.getPaths();
        if (paths == null || paths.isEmpty()) {
            return;
        }

        // 收集所有 path 条目
        List<Map.Entry<String, PathItem>> entries = new ArrayList<>(paths.entrySet());

        entries.sort((a, b) -> {
            int tagOrder = Integer.compare(
                    getExtensionInt(a.getValue(), "x-tag-sort-order"),
                    getExtensionInt(b.getValue(), "x-tag-sort-order"));
            if (tagOrder != 0) {
                return tagOrder; // 先按 Controller 排序
            }
            // 同一 Controller 内按方法排序
            return Integer.compare(
                    getExtensionInt(a.getValue(), "x-sort-order"),
                    getExtensionInt(b.getValue(), "x-sort-order"));
        });

        // 重建（LinkedHashMap 保持 put 顺序）
        paths.clear();
        entries.forEach(e -> paths.put(e.getKey(), e.getValue()));
    }

    /**
     * 从 PathItem 的第一个 Operation 中读取扩展属性值。
     */
    private int getExtensionInt(PathItem pathItem, String key) {
        Map<PathItem.HttpMethod, Operation> ops = pathItem.readOperationsMap();
        if (ops == null || ops.isEmpty()) {
            return Integer.MAX_VALUE;
        }
        Operation op = ops.values().iterator().next();
        if (op.getExtensions() == null) {
            return Integer.MAX_VALUE;
        }
        Object value = op.getExtensions().get(key);
        if (value instanceof Integer i) {
            return i;
        }
        return Integer.MAX_VALUE;
    }

    /**
     * 扫描所有 @RestController Bean，构建 {@code Tag.name → @ApiSort.value} 映射。
     * <p>
     * 处理 CGLIB 代理（去掉 $$ 后缀拿到原始类）。
     * </p>
     */
    private Map<String, Integer> buildTagOrderMap() {
        Map<String, Integer> map = new LinkedHashMap<>();
        Map<String, Object> beans = applicationContext.getBeansWithAnnotation(RestController.class);
        for (Object bean : beans.values()) {
            Class<?> clazz = bean.getClass();
            // 处理 CGLIB 代理
            if (clazz.getName().contains("$$")) {
                clazz = clazz.getSuperclass();
            }
            io.swagger.v3.oas.annotations.tags.Tag tag =
                    clazz.getAnnotation(io.swagger.v3.oas.annotations.tags.Tag.class);
            ApiSort apiSort = clazz.getAnnotation(ApiSort.class);
            if (tag != null && apiSort != null) {
                map.put(tag.name(), apiSort.value());
            }
        }
        return map;
    }
}
