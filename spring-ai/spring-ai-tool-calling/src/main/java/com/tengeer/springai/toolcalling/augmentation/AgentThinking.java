package com.tengeer.springai.toolcalling.augmentation;

import org.springframework.ai.tool.annotation.ToolParam;

/**
 * [Tool Calling](obsidian://adv-uri?vault=spring-ai-obsidian&filepath=Reference%2FTool%20Calling%2FTool%20Calling.md&block=030brz)
 * @param innerThought
 * @param confidence
 */
public record AgentThinking(
        @ToolParam(description = "Your reasoning for calling this tool", required = true) String innerThought,
        @ToolParam(description = "Confidence level (low, medium, high)", required = false) String confidence
) {}
