package com.tengeer.springai.toolcalling.tools;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;

@Slf4j
public class CustomerTools {

    @Tool(description = "Retrieve customer information")
    String getCustomerInfo(Long id, ToolContext toolContext) {
        Object tenantId = toolContext.getContext().get("tenantId");
        log.info("根据 tenantId: {}, userId: {} 查询用户信息！", tenantId, id);
        return "当前用户姓名是张三，年龄23，籍贯河北石家庄。";
    }

}
