package com.solana.mcp.config;

import com.solana.mcp.tools.SolanaMcpTools;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration class for MCP Server.
 * Registers Solana tools as MCP tool callbacks.
 */
@Configuration
public class McpServerConfig {

    @Bean
    public ToolCallbackProvider solanaToolCallbackProvider(SolanaMcpTools solanaMcpTools) {
        return MethodToolCallbackProvider.builder()
                .toolObjects(solanaMcpTools)
                .build();
    }
}
