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
