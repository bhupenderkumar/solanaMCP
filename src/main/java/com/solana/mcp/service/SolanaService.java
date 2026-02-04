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
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Service class for interacting with Solana blockchain via JSON-RPC.
 */
@Service
public class SolanaService {

    private static final Logger logger = LoggerFactory.getLogger(SolanaService.class);
    private static final BigDecimal LAMPORTS_PER_SOL = new BigDecimal("1000000000");
    private static final String DEVNET_RPC_URL = "https://api.devnet.solana.com";
    
    // Multiple RPC endpoints for airdrop fallback
    private static final String[] DEVNET_RPC_ENDPOINTS = {
        "https://api.devnet.solana.com",
        "https://devnet.helius-rpc.com/?api-key=15319bf4-5b40-4958-ac8d-6313aa55eb92",  // Free tier public key
        "https://rpc.ankr.com/solana_devnet"
    };

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private final String rpcUrl;

    public SolanaService(
            @Value("${solana.rpc.url}") String rpcUrl) {
        this.restTemplate = new RestTemplate();
        this.objectMapper = new ObjectMapper();
        this.rpcUrl = rpcUrl;
    }

    /**
     * Get SOL balance for a wallet address.
     *
     * @param walletAddress The Solana wallet address (public key)
     * @return Balance information as a formatted string
     */
    public String getBalance(String walletAddress) {
        try {
            Map<String, Object> request = createRpcRequest("getBalance", List.of(walletAddress));
            JsonNode response = sendRpcRequest(request);

            if (response.has("error")) {
                return "Error: " + response.get("error").get("message").asText();
            }

            long lamports = response.get("result").get("value").asLong();
            BigDecimal solBalance = new BigDecimal(lamports).divide(LAMPORTS_PER_SOL, 9, RoundingMode.HALF_UP);

            return String.format("Wallet: %s\nBalance: %s SOL (%d lamports)",
                    walletAddress, solBalance.stripTrailingZeros().toPlainString(), lamports);

        } catch (Exception e) {
            logger.error("Failed to get balance for wallet: {}", walletAddress, e);
            return "Error fetching balance: " + e.getMessage();
        }
    }

    /**
     * Get account information including owner and data.
     *
     * @param walletAddress The Solana wallet address
     * @return Account information as a formatted string
     */
    public String getAccountInfo(String walletAddress) {
        try {
            Map<String, Object> config = new HashMap<>();
            config.put("encoding", "jsonParsed");
            
            Map<String, Object> request = createRpcRequest("getAccountInfo", 
                    List.of(walletAddress, config));
            JsonNode response = sendRpcRequest(request);

            if (response.has("error")) {
                return "Error: " + response.get("error").get("message").asText();
            }

            JsonNode result = response.get("result");
            if (result == null || result.get("value").isNull()) {
                return "Account not found or has no data. This might be a new/unfunded wallet.";
            }

            JsonNode value = result.get("value");
            long lamports = value.get("lamports").asLong();
            String owner = value.get("owner").asText();
            boolean executable = value.get("executable").asBoolean();
            BigDecimal solBalance = new BigDecimal(lamports).divide(LAMPORTS_PER_SOL, 9, RoundingMode.HALF_UP);

            return String.format("""
                    Account Info for: %s
                    Balance: %s SOL
                    Owner Program: %s
                    Executable: %s
                    Rent Epoch: %s
                    """,
                    walletAddress,
                    solBalance.stripTrailingZeros().toPlainString(),
                    owner,
                    executable,
                    value.get("rentEpoch").asText());

        } catch (Exception e) {
            logger.error("Failed to get account info for: {}", walletAddress, e);
            return "Error fetching account info: " + e.getMessage();
        }
    }

    /**
     * Get recent transaction signatures for a wallet.
     *
     * @param walletAddress The Solana wallet address
     * @param limit Number of transactions to fetch (max 1000)
     * @return Transaction history as a formatted string
     */
    public String getTransactionHistory(String walletAddress, int limit) {
        try {
            Map<String, Object> config = new HashMap<>();
            config.put("limit", Math.min(limit, 1000));
            
            Map<String, Object> request = createRpcRequest("getSignaturesForAddress", 
                    List.of(walletAddress, config));
            JsonNode response = sendRpcRequest(request);

            if (response.has("error")) {
                return "Error: " + response.get("error").get("message").asText();
            }

            JsonNode signatures = response.get("result");
            if (signatures == null || signatures.isEmpty()) {
                return "No transactions found for wallet: " + walletAddress;
            }

            StringBuilder sb = new StringBuilder();
            sb.append(String.format("Recent Transactions for: %s\n", walletAddress));
            sb.append("=".repeat(60)).append("\n\n");

            int count = 0;
            for (JsonNode sig : signatures) {
                count++;
                String signature = sig.get("signature").asText();
                long slot = sig.get("slot").asLong();
                String err = sig.has("err") && !sig.get("err").isNull() ? "Failed" : "Success";
                long blockTime = sig.has("blockTime") && !sig.get("blockTime").isNull() 
                        ? sig.get("blockTime").asLong() : 0;

                sb.append(String.format("%d. Signature: %s...%s\n", 
                        count, signature.substring(0, 20), signature.substring(signature.length() - 10)));
                sb.append(String.format("   Status: %s | Slot: %d\n", err, slot));
                if (blockTime > 0) {
                    sb.append(String.format("   Time: %s\n", 
                            java.time.Instant.ofEpochSecond(blockTime).toString()));
                }
                sb.append("\n");
            }

            return sb.toString();

        } catch (Exception e) {
            logger.error("Failed to get transaction history for: {}", walletAddress, e);
            return "Error fetching transaction history: " + e.getMessage();
        }
    }

    /**
     * Get current Solana network status.
     *
     * @return Network status information
     */
    public String getNetworkStatus() {
        try {
            // Get cluster nodes count
            Map<String, Object> healthRequest = createRpcRequest("getHealth", List.of());
            JsonNode healthResponse = sendRpcRequest(healthRequest);

            // Get current slot
            Map<String, Object> slotRequest = createRpcRequest("getSlot", List.of());
            JsonNode slotResponse = sendRpcRequest(slotRequest);

            // Get epoch info
            Map<String, Object> epochRequest = createRpcRequest("getEpochInfo", List.of());
            JsonNode epochResponse = sendRpcRequest(epochRequest);

            String health = healthResponse.has("result") ? healthResponse.get("result").asText() : "unknown";
            long currentSlot = slotResponse.has("result") ? slotResponse.get("result").asLong() : 0;

            StringBuilder sb = new StringBuilder();
            sb.append("Solana Network Status\n");
            sb.append("=".repeat(40)).append("\n\n");
            sb.append(String.format("Health: %s\n", health));
            sb.append(String.format("Current Slot: %d\n", currentSlot));

            if (epochResponse.has("result")) {
                JsonNode epoch = epochResponse.get("result");
                sb.append(String.format("Epoch: %d\n", epoch.get("epoch").asLong()));
                sb.append(String.format("Slot Index: %d / %d\n", 
                        epoch.get("slotIndex").asLong(), 
                        epoch.get("slotsInEpoch").asLong()));
            }

            sb.append(String.format("\nRPC Endpoint: %s\n", rpcUrl));

            return sb.toString();

        } catch (Exception e) {
            logger.error("Failed to get network status", e);
            return "Error fetching network status: " + e.getMessage();
        }
    }

    /**
     * Request an airdrop of SOL on devnet for testing purposes.
     * Uses multiple RPC endpoints with fallback for better reliability.
     *
     * @param walletAddress The Solana wallet address to receive the airdrop
     * @param amount Amount of SOL to request (max 2 SOL per request on devnet)
     * @return Airdrop result as a formatted string
     */
    public String requestAirdrop(String walletAddress, double amount) {
        // Validate amount (devnet typically allows max 2 SOL per request)
        if (amount <= 0 || amount > 2) {
            return "Error: Amount must be between 0 and 2 SOL. Devnet allows max 2 SOL per airdrop request.";
        }

        // Convert SOL to lamports
        long lamports = (long) (amount * 1_000_000_000L);
        Map<String, Object> request = createRpcRequest("requestAirdrop", List.of(walletAddress, lamports));

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        
        String lastError = null;
        String usedEndpoint = null;

        // Try each endpoint until one succeeds
        for (String endpoint : DEVNET_RPC_ENDPOINTS) {
            try {
                logger.info("Trying airdrop via endpoint: {}", endpoint);
                
                String requestBody = objectMapper.writeValueAsString(request);
                HttpEntity<String> entity = new HttpEntity<>(requestBody, headers);

                String responseBody = restTemplate.postForObject(endpoint, entity, String.class);
                JsonNode response = objectMapper.readTree(responseBody);

                if (response.has("error")) {
                    lastError = response.get("error").get("message").asText();
                    logger.warn("Airdrop failed on {}: {}", endpoint, lastError);
                    continue; // Try next endpoint
                }

                String signature = response.get("result").asText();
                usedEndpoint = endpoint;
                
                return String.format("""
                        ✅ Airdrop Successful!
                        ═══════════════════════════════════════════════════════
                        Wallet: %s
                        Amount: %s SOL
                        Network: Devnet
                        Provider: %s
                        
                        📝 Transaction Signature:
                        %s
                        
                        🔗 View on Explorer:
                        https://explorer.solana.com/tx/%s?cluster=devnet
                        
                        ⏳ Note: It may take a few seconds for the balance to update.
                        """, walletAddress, amount, getProviderName(usedEndpoint), signature, signature);

            } catch (org.springframework.web.client.HttpClientErrorException.TooManyRequests e) {
                lastError = "Rate limited (429)";
                logger.warn("Rate limited on endpoint: {}", endpoint);
                // Continue to try next endpoint
            } catch (Exception e) {
                lastError = e.getMessage();
                logger.warn("Airdrop failed on {}: {}", endpoint, e.getMessage());
                // Continue to try next endpoint
            }
        }

        // All endpoints failed
        logger.error("All airdrop endpoints failed for wallet: {}", walletAddress);
        return String.format("""
                ⚠️ Airdrop Failed - All Providers Rate Limited
                ═══════════════════════════════════════════════════════
                Wallet: %s
                Requested: %s SOL
                Last Error: %s
                
                All devnet faucet providers are currently rate-limited.
                
                💡 Alternative options:
                1. Web Faucet: https://faucet.solana.com
                2. SolFaucet: https://solfaucet.com  
                3. QuickNode Faucet: https://faucet.quicknode.com/solana/devnet
                4. Wait 5-10 minutes and try again
                5. Use a different wallet address
                """, walletAddress, amount, lastError);
    }

    /**
     * Get a friendly name for the RPC provider.
     */
    private String getProviderName(String endpoint) {
        if (endpoint.contains("helius")) return "Helius";
        if (endpoint.contains("ankr")) return "Ankr";
        if (endpoint.contains("api.devnet.solana.com")) return "Solana Official";
        return "Unknown";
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
}
