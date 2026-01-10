package com.solana.mcp.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

/**
 * Service for fetching SPL token information from Solana blockchain.
 */
@Service
public class TokenService {

    private static final Logger logger = LoggerFactory.getLogger(TokenService.class);
    
    // Well-known SPL token mints on Solana mainnet
    private static final Map<String, TokenInfo> KNOWN_TOKENS = new HashMap<>();
    
    static {
        KNOWN_TOKENS.put("EPjFWdd5AufqSSqeM2qN1xzybapC8G4wEGGkZwyTDt1v", new TokenInfo("USDC", "USD Coin", 6));
        KNOWN_TOKENS.put("Es9vMFrzaCERmJfrF4H2FYD4KCoNkY11McCe8BenwNYB", new TokenInfo("USDT", "Tether USD", 6));
        KNOWN_TOKENS.put("So11111111111111111111111111111111111111112", new TokenInfo("wSOL", "Wrapped SOL", 9));
        KNOWN_TOKENS.put("DezXAZ8z7PnrnRJjz3wXBoRgixCa6xjnB7YaB1pPB263", new TokenInfo("BONK", "Bonk", 5));
        KNOWN_TOKENS.put("EKpQGSJtjMFqKZ9KQanSqYXRcF8fBopzLHYxdM65zcjm", new TokenInfo("WIF", "dogwifhat", 6));
        KNOWN_TOKENS.put("JUPyiwrYJFskUPiHa7hkeR8VUtAeFoSYbKedZNsDvCN", new TokenInfo("JUP", "Jupiter", 6));
        KNOWN_TOKENS.put("jtojtomepa8beP8AuQc6eXt5FriJwfFMwQx2v2f9mCL", new TokenInfo("JTO", "Jito", 9));
        KNOWN_TOKENS.put("HZ1JovNiVvGrGNiiYvEozEVgZ58xaU3RKwX8eACQBCt3", new TokenInfo("PYTH", "Pyth Network", 6));
        KNOWN_TOKENS.put("4k3Dyjzvzp8eMZWUXbBCjEvwSkkk59S5iCNLY3QrkX6R", new TokenInfo("RAY", "Raydium", 6));
        KNOWN_TOKENS.put("orcaEKTdK7LKz57vaAYr9QeNsVEPfiu6QeMU1kektZE", new TokenInfo("ORCA", "Orca", 6));
        KNOWN_TOKENS.put("mSoLzYCxHdYgdzU16g5QSh3i5K3z3KZK7ytfqcJm7So", new TokenInfo("mSOL", "Marinade Staked SOL", 9));
    }

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private final String rpcUrl;

    public TokenService(@Value("${solana.rpc.url}") String rpcUrl) {
        this.restTemplate = new RestTemplate();
        this.objectMapper = new ObjectMapper();
        this.rpcUrl = rpcUrl;
    }

    /**
     * Get all SPL token balances for a wallet.
     */
    public String getTokenBalances(String walletAddress) {
        try {
            Map<String, Object> config = new HashMap<>();
            config.put("encoding", "jsonParsed");
            
            Map<String, Object> filter = new HashMap<>();
            filter.put("programId", "TokenkegQfeZyiNwAJbNbGKPFXCWuBvf9Ss623VQ5DA");
            
            Map<String, Object> request = createRpcRequest("getTokenAccountsByOwner", 
                    List.of(walletAddress, filter, config));
            
            JsonNode response = sendRpcRequest(request);

            if (response.has("error")) {
                return "Error: " + response.get("error").get("message").asText();
            }

            JsonNode accounts = response.get("result").get("value");
            if (accounts == null || accounts.isEmpty()) {
                return String.format("No SPL tokens found for wallet: %s", walletAddress);
            }

            StringBuilder result = new StringBuilder();
            result.append(String.format("🪙 Token Balances for: %s\n", walletAddress));
            result.append("═".repeat(60)).append("\n\n");

            List<TokenBalance> balances = new ArrayList<>();
            
            for (JsonNode account : accounts) {
                JsonNode parsed = account.get("account").get("data").get("parsed").get("info");
                String mint = parsed.get("mint").asText();
                JsonNode tokenAmount = parsed.get("tokenAmount");
                
                String amount = tokenAmount.get("uiAmountString").asText();
                int decimals = tokenAmount.get("decimals").asInt();
                
                if (new BigDecimal(amount).compareTo(BigDecimal.ZERO) > 0) {
                    TokenInfo info = KNOWN_TOKENS.getOrDefault(mint, 
                            new TokenInfo("Unknown", mint.substring(0, 8) + "...", decimals));
                    balances.add(new TokenBalance(info.symbol(), info.name(), amount, mint));
                }
            }

            if (balances.isEmpty()) {
                return String.format("No tokens with balance > 0 found for wallet: %s", walletAddress);
            }

            // Sort by symbol
            balances.sort(Comparator.comparing(TokenBalance::symbol));

            for (TokenBalance balance : balances) {
                result.append(String.format("%-10s %s\n", balance.symbol(), balance.amount()));
                result.append(String.format("           %s\n", balance.name()));
                result.append(String.format("           Mint: %s\n\n", balance.mint()));
            }

            result.append(String.format("Total: %d tokens with balance\n", balances.size()));

            return result.toString();

        } catch (Exception e) {
            logger.error("Failed to get token balances for: {}", walletAddress, e);
            return "Error fetching token balances: " + e.getMessage();
        }
    }

    /**
     * Get specific token balance for a wallet.
     */
    public String getSpecificTokenBalance(String walletAddress, String tokenMint) {
        try {
            Map<String, Object> config = new HashMap<>();
            config.put("encoding", "jsonParsed");
            
            Map<String, Object> filter = new HashMap<>();
            filter.put("mint", tokenMint);
            
            Map<String, Object> request = createRpcRequest("getTokenAccountsByOwner", 
                    List.of(walletAddress, filter, config));
            
            JsonNode response = sendRpcRequest(request);

            if (response.has("error")) {
                return "Error: " + response.get("error").get("message").asText();
            }

            JsonNode accounts = response.get("result").get("value");
            if (accounts == null || accounts.isEmpty()) {
                TokenInfo info = KNOWN_TOKENS.getOrDefault(tokenMint, new TokenInfo("Token", tokenMint, 0));
                return String.format("No %s balance found for wallet: %s", info.symbol(), walletAddress);
            }

            JsonNode account = accounts.get(0);
            JsonNode parsed = account.get("account").get("data").get("parsed").get("info");
            JsonNode tokenAmount = parsed.get("tokenAmount");
            
            String amount = tokenAmount.get("uiAmountString").asText();
            TokenInfo info = KNOWN_TOKENS.getOrDefault(tokenMint, 
                    new TokenInfo("Unknown", "Token", tokenAmount.get("decimals").asInt()));

            return String.format("🪙 %s Balance\n\nWallet: %s\nBalance: %s %s\nMint: %s",
                    info.symbol(), walletAddress, amount, info.symbol(), tokenMint);

        } catch (Exception e) {
            logger.error("Failed to get token balance for: {} token: {}", walletAddress, tokenMint, e);
            return "Error fetching token balance: " + e.getMessage();
        }
    }

    /**
     * Get token supply information.
     */
    public String getTokenSupply(String tokenMint) {
        try {
            Map<String, Object> request = createRpcRequest("getTokenSupply", List.of(tokenMint));
            JsonNode response = sendRpcRequest(request);

            if (response.has("error")) {
                return "Error: " + response.get("error").get("message").asText();
            }

            JsonNode result = response.get("result").get("value");
            String amount = result.get("uiAmountString").asText();
            int decimals = result.get("decimals").asInt();
            
            TokenInfo info = KNOWN_TOKENS.getOrDefault(tokenMint, new TokenInfo("Token", tokenMint, decimals));

            return String.format("📊 %s Token Supply\n\nMint: %s\nTotal Supply: %s\nDecimals: %d",
                    info.symbol(), tokenMint, formatLargeNumber(new BigDecimal(amount)), decimals);

        } catch (Exception e) {
            logger.error("Failed to get token supply for: {}", tokenMint, e);
            return "Error fetching token supply: " + e.getMessage();
        }
    }

    /**
     * Get largest token holders.
     */
    public String getLargestTokenHolders(String tokenMint, int limit) {
        try {
            Map<String, Object> request = createRpcRequest("getTokenLargestAccounts", List.of(tokenMint));
            JsonNode response = sendRpcRequest(request);

            if (response.has("error")) {
                return "Error: " + response.get("error").get("message").asText();
            }

            JsonNode accounts = response.get("result").get("value");
            TokenInfo info = KNOWN_TOKENS.getOrDefault(tokenMint, new TokenInfo("Token", tokenMint, 0));

            StringBuilder result = new StringBuilder();
            result.append(String.format("🏆 Largest %s Holders\n", info.symbol()));
            result.append("═".repeat(60)).append("\n\n");

            int count = 0;
            for (JsonNode account : accounts) {
                if (count >= limit) break;
                count++;
                
                String address = account.get("address").asText();
                String amount = account.get("uiAmountString").asText();
                
                result.append(String.format("%d. %s\n", count, address));
                result.append(String.format("   Balance: %s %s\n\n", formatLargeNumber(new BigDecimal(amount)), info.symbol()));
            }

            return result.toString();

        } catch (Exception e) {
            logger.error("Failed to get largest holders for: {}", tokenMint, e);
            return "Error fetching largest holders: " + e.getMessage();
        }
    }

    /**
     * Search for a token by name/symbol and return its mint address.
     */
    public String searchToken(String query) {
        String queryUpper = query.toUpperCase().trim();
        
        StringBuilder result = new StringBuilder();
        result.append(String.format("🔍 Search Results for: %s\n", query));
        result.append("═".repeat(50)).append("\n\n");

        boolean found = false;
        for (Map.Entry<String, TokenInfo> entry : KNOWN_TOKENS.entrySet()) {
            TokenInfo info = entry.getValue();
            if (info.symbol().toUpperCase().contains(queryUpper) || 
                info.name().toUpperCase().contains(queryUpper)) {
                found = true;
                result.append(String.format("%-8s %s\n", info.symbol(), info.name()));
                result.append(String.format("         Mint: %s\n\n", entry.getKey()));
            }
        }

        if (!found) {
            result.append("No tokens found matching your search.\n\n");
            result.append("Known tokens: USDC, USDT, wSOL, BONK, WIF, JUP, JTO, PYTH, RAY, ORCA, mSOL\n");
        }

        return result.toString();
    }

    private Map<String, Object> createRpcRequest(String method, List<?> params) {
        Map<String, Object> request = new HashMap<>();
        request.put("jsonrpc", "2.0");
        request.put("id", 1);
        request.put("method", method);
        request.put("params", params);
        return request;
    }

    private JsonNode sendRpcRequest(Map<String, Object> request) throws Exception {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        String requestBody = objectMapper.writeValueAsString(request);
        HttpEntity<String> entity = new HttpEntity<>(requestBody, headers);

        String responseBody = restTemplate.postForObject(rpcUrl, entity, String.class);
        return objectMapper.readTree(responseBody);
    }

    private String formatLargeNumber(BigDecimal number) {
        if (number.compareTo(new BigDecimal("1000000000")) >= 0) {
            return number.divide(new BigDecimal("1000000000"), 2, RoundingMode.HALF_UP) + "B";
        } else if (number.compareTo(new BigDecimal("1000000")) >= 0) {
            return number.divide(new BigDecimal("1000000"), 2, RoundingMode.HALF_UP) + "M";
        } else if (number.compareTo(new BigDecimal("1000")) >= 0) {
            return number.divide(new BigDecimal("1000"), 2, RoundingMode.HALF_UP) + "K";
        }
        return number.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    // Inner record classes
    private record TokenInfo(String symbol, String name, int decimals) {}
    private record TokenBalance(String symbol, String name, String amount, String mint) {}
}
