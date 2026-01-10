package com.solana.mcp.config;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * Filter to add headers for SSE compatibility with proxies like Hugging Face.
 * This disables response buffering which is required for SSE to work properly.
 */
@Component
@Order(1)
public class SseProxyFilter implements Filter {

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;
        
        String path = httpRequest.getRequestURI();
        String accept = httpRequest.getHeader("Accept");
        
        // Add headers for SSE endpoints to disable proxy buffering
        if (path.contains("/sse") || path.contains("/mcp") || 
            (accept != null && accept.contains("text/event-stream"))) {
            
            // Disable nginx/proxy buffering
            httpResponse.setHeader("X-Accel-Buffering", "no");
            // Disable caching
            httpResponse.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
            httpResponse.setHeader("Pragma", "no-cache");
            httpResponse.setHeader("Expires", "0");
            // Connection keep-alive
            httpResponse.setHeader("Connection", "keep-alive");
        }
        
        chain.doFilter(request, response);
    }
}
