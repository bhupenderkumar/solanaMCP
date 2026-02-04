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

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Service for managing local Solana validator and network switching.
 */
@Service
public class LocalValidatorService {

    private static final Logger logger = LoggerFactory.getLogger(LocalValidatorService.class);

    private static final String LOCAL_RPC = "http://127.0.0.1:8899";
    private static final String DEVNET_RPC = "https://api.devnet.solana.com";
    private static final String MAINNET_RPC = "https://api.mainnet-beta.solana.com";

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    
    // Current active network
    private final AtomicReference<String> currentNetwork = new AtomicReference<>("devnet");
    private final AtomicReference<String> currentRpcUrl = new AtomicReference<>(DEVNET_RPC);

    @Value("${solana.rpc.url}")
    private String configuredRpcUrl;

    public LocalValidatorService() {
        this.restTemplate = new RestTemplate();
        this.objectMapper = new ObjectMapper();
    }

    /**
     * Get guide for setting up and running local Solana validator.
     */
    public String getLocalValidatorSetupGuide() {
        return """
                🖥️ LOCAL SOLANA VALIDATOR SETUP GUIDE
                ═══════════════════════════════════════════════════════════════════
                
                The local validator (solana-test-validator) is a lightweight, single-node
                Solana cluster for local development and testing.
                
                ⚠️ IMPORTANT: Local validator does NOT sync with devnet/mainnet!
                   It's a completely separate blockchain for testing.
                
                📦 INSTALLATION
                ───────────────────────────────────────────────────────────────────
                
                # Install Solana CLI (includes test-validator)
                sh -c "$(curl -sSfL https://release.anza.xyz/stable/install)"
                
                # Add to PATH (add to ~/.zshrc or ~/.bashrc)
                export PATH="$HOME/.local/share/solana/install/active_release/bin:$PATH"
                
                # Verify installation
                solana --version
                
                🚀 RUNNING THE LOCAL VALIDATOR
                ───────────────────────────────────────────────────────────────────
                
                # Basic start (fresh blockchain)
                solana-test-validator
                
                # Start with reset (clears all data)
                solana-test-validator --reset
                
                # Start and clone accounts from devnet
                solana-test-validator --clone <ACCOUNT_ADDRESS> --url devnet
                
                # Start with specific programs from devnet
                solana-test-validator \\
                    --url devnet \\
                    --clone-upgradeable-program TokenkegQfeZyiNwAJbNbGKPFXCWuBvf9Ss623VQ5DA \\
                    --clone-upgradeable-program metaqbxxUerdq28cj1RbAWkYQm3ybzjb6a8bt518x1s
                
                # Run in background
                solana-test-validator > /dev/null 2>&1 &
                
                ⚙️ CONFIGURE SOLANA CLI FOR LOCAL
                ───────────────────────────────────────────────────────────────────
                
                # Point CLI to local validator
                solana config set --url localhost
                # or
                solana config set --url http://127.0.0.1:8899
                
                # Check connection
                solana cluster-version
                
                # Create/use local wallet
                solana-keygen new --outfile ~/.config/solana/local-wallet.json
                solana config set --keypair ~/.config/solana/local-wallet.json
                
                💰 UNLIMITED FREE SOL ON LOCAL
                ───────────────────────────────────────────────────────────────────
                
                # Airdrop any amount (no rate limits!)
                solana airdrop 1000
                solana airdrop 10000 <WALLET_ADDRESS>
                
                # Check balance
                solana balance
                
                🔗 LOCAL VALIDATOR ENDPOINTS
                ───────────────────────────────────────────────────────────────────
                • RPC URL: http://127.0.0.1:8899
                • WebSocket: ws://127.0.0.1:8900
                • Faucet: http://127.0.0.1:9900
                
                📊 USEFUL COMMANDS
                ───────────────────────────────────────────────────────────────────
                
                # Check if validator is running
                solana cluster-version --url localhost
                
                # View logs
                solana logs --url localhost
                
                # Get slot
                solana slot --url localhost
                
                # Stop validator (find and kill process)
                pkill -f solana-test-validator
                
                🔄 CLONING FROM DEVNET/MAINNET
                ───────────────────────────────────────────────────────────────────
                
                You can clone specific accounts to test with real data:
                
                # Clone a wallet with its SOL balance
                solana-test-validator --clone <WALLET_ADDRESS> --url devnet
                
                # Clone a token mint
                solana-test-validator --clone <TOKEN_MINT> --url devnet
                
                # Clone multiple accounts
                solana-test-validator \\
                    --url devnet \\
                    --clone EPjFWdd5AufqSSqeM2qN1xzybapC8G4wEGGkZwyTDt1v \\
                    --clone DezXAZ8z7PnrnRJjz3wXBoRgixCa6xjnB7YaB1pPB263
                
                # Clone with programs (for testing DeFi)
                solana-test-validator \\
                    --url mainnet-beta \\
                    --clone-upgradeable-program JUPyiwrYJFskUPiHa7hkeR8VUtAeFoSYbKedZNsDvCN
                
                ✅ WHEN TO USE LOCAL VS DEVNET
                ───────────────────────────────────────────────────────────────────
                
                USE LOCAL VALIDATOR:
                • Rapid development iterations
                • Testing without rate limits
                • Unlimited SOL for testing
                • Testing program deployments
                • Offline development
                
                USE DEVNET:
                • Testing with real network conditions
                • Verifying transactions on explorer
                • Testing cross-program interactions
                • Pre-production validation
                • Integration testing
                
                💡 WORKFLOW RECOMMENDATION
                ───────────────────────────────────────────────────────────────────
                1. Develop & test on LOCAL (fast, free)
                2. Validate on DEVNET (real network)
                3. Deploy to MAINNET (production)
                """;
    }

    /**
     * Check if local validator is running.
     */
    public String checkLocalValidatorStatus() {
        try {
            Map<String, Object> request = new HashMap<>();
            request.put("jsonrpc", "2.0");
            request.put("id", 1);
            request.put("method", "getHealth");
            request.put("params", List.of());

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            String requestBody = objectMapper.writeValueAsString(request);
            HttpEntity<String> entity = new HttpEntity<>(requestBody, headers);

            String response = restTemplate.postForObject(LOCAL_RPC, entity, String.class);
            JsonNode json = objectMapper.readTree(response);

            if (json.has("result") && "ok".equals(json.get("result").asText())) {
                // Get version info
                request.put("method", "getVersion");
                requestBody = objectMapper.writeValueAsString(request);
                entity = new HttpEntity<>(requestBody, headers);
                response = restTemplate.postForObject(LOCAL_RPC, entity, String.class);
                json = objectMapper.readTree(response);
                
                String version = json.has("result") ? 
                        json.get("result").get("solana-core").asText() : "unknown";

                return String.format("""
                        ✅ LOCAL VALIDATOR STATUS: RUNNING
                        ═══════════════════════════════════════════════════════════════════
                        
                        🟢 Status: Healthy
                        📍 RPC URL: %s
                        📌 Version: %s
                        
                        You can now use 'switch_network' tool to switch to 'local' network.
                        
                        💰 Get unlimited SOL:
                        solana airdrop 1000 <YOUR_WALLET_ADDRESS> --url localhost
                        """, LOCAL_RPC, version);
            }
            
            return "❌ Local validator returned unexpected response";
            
        } catch (Exception e) {
            logger.debug("Local validator check failed: {}", e.getMessage());
            return String.format("""
                    ❌ LOCAL VALIDATOR STATUS: NOT RUNNING
                    ═══════════════════════════════════════════════════════════════════
                    
                    The local Solana validator is not running at %s
                    
                    🚀 To start it, run in terminal:
                    ───────────────────────────────────────────────────────────────────
                    solana-test-validator
                    
                    Or with reset:
                    solana-test-validator --reset
                    
                    💡 Use 'get_local_validator_guide' for complete setup instructions.
                    """, LOCAL_RPC);
        }
    }

    /**
     * Switch the active network.
     */
    public String switchNetwork(String network) {
        String normalizedNetwork = network.toLowerCase().trim();
        String newRpcUrl;
        String networkName;

        switch (normalizedNetwork) {
            case "local", "localhost", "localnet" -> {
                newRpcUrl = LOCAL_RPC;
                networkName = "local";
            }
            case "devnet", "dev" -> {
                newRpcUrl = DEVNET_RPC;
                networkName = "devnet";
            }
            case "mainnet", "mainnet-beta", "main" -> {
                newRpcUrl = MAINNET_RPC;
                networkName = "mainnet";
            }
            default -> {
                return String.format("""
                        ❌ Unknown network: %s
                        
                        Available networks:
                        • local (localhost) - http://127.0.0.1:8899
                        • devnet - https://api.devnet.solana.com
                        • mainnet - https://api.mainnet-beta.solana.com
                        """, network);
            }
        }

        // Check if network is accessible
        try {
            Map<String, Object> request = new HashMap<>();
            request.put("jsonrpc", "2.0");
            request.put("id", 1);
            request.put("method", "getHealth");
            request.put("params", List.of());

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            String requestBody = objectMapper.writeValueAsString(request);
            HttpEntity<String> entity = new HttpEntity<>(requestBody, headers);

            restTemplate.postForObject(newRpcUrl, entity, String.class);
            
        } catch (Exception e) {
            if ("local".equals(networkName)) {
                return String.format("""
                        ❌ Cannot connect to local validator
                        
                        The local validator is not running at %s
                        
                        Start it with:
                        solana-test-validator
                        
                        Then try switching again.
                        """, LOCAL_RPC);
            }
            return String.format("❌ Cannot connect to %s: %s", networkName, e.getMessage());
        }

        String previousNetwork = currentNetwork.get();
        currentNetwork.set(networkName);
        currentRpcUrl.set(newRpcUrl);

        return String.format("""
                ✅ NETWORK SWITCHED SUCCESSFULLY
                ═══════════════════════════════════════════════════════════════════
                
                📍 Previous: %s
                📍 Current:  %s
                🔗 RPC URL:  %s
                
                %s
                
                All subsequent operations will use the %s network.
                """, 
                previousNetwork, 
                networkName, 
                newRpcUrl,
                getNetworkNotes(networkName),
                networkName);
    }

    private String getNetworkNotes(String network) {
        return switch (network) {
            case "local" -> """
                    💡 Local Network Notes:
                    • Unlimited free SOL via airdrop
                    • Fast block times
                    • No rate limits
                    • Data is NOT persistent (resets on restart unless configured)
                    • Does NOT sync with devnet/mainnet
                    """;
            case "devnet" -> """
                    💡 Devnet Notes:
                    • Free SOL via faucet (rate limited)
                    • Real network conditions
                    • Transactions visible on explorer
                    • Good for integration testing
                    """;
            case "mainnet" -> """
                    ⚠️ MAINNET WARNING:
                    • Real SOL with real value!
                    • Transactions are irreversible
                    • Be careful with all operations
                    • Double-check addresses before sending
                    """;
            default -> "";
        };
    }

    /**
     * Get current network info.
     */
    public String getCurrentNetworkInfo() {
        return String.format("""
                🌐 CURRENT NETWORK CONFIGURATION
                ═══════════════════════════════════════════════════════════════════
                
                📍 Active Network: %s
                🔗 RPC URL: %s
                
                Available Networks:
                ───────────────────────────────────────────────────────────────────
                • local    → http://127.0.0.1:8899 (requires solana-test-validator)
                • devnet   → https://api.devnet.solana.com
                • mainnet  → https://api.mainnet-beta.solana.com
                
                Use 'switch_network' tool to change networks.
                Use 'check_local_validator' to verify local validator status.
                """, currentNetwork.get(), currentRpcUrl.get());
    }

    /**
     * Get command to clone accounts from devnet to local.
     */
    public String getCloneAccountsCommand(String accounts, boolean includePrograms) {
        if (accounts == null || accounts.isBlank()) {
            return """
                    🔄 CLONE ACCOUNTS TO LOCAL VALIDATOR
                    ═══════════════════════════════════════════════════════════════════
                    
                    To clone accounts from devnet to your local validator:
                    
                    # Clone single account
                    solana-test-validator --clone <ACCOUNT_ADDRESS> --url devnet
                    
                    # Clone multiple accounts
                    solana-test-validator \\
                        --url devnet \\
                        --clone <ACCOUNT_1> \\
                        --clone <ACCOUNT_2>
                    
                    # Common accounts to clone:
                    • USDC Mint: EPjFWdd5AufqSSqeM2qN1xzybapC8G4wEGGkZwyTDt1v
                    • BONK Mint: DezXAZ8z7PnrnRJjz3wXBoRgixCa6xjnB7YaB1pPB263
                    
                    Provide account addresses to get specific clone commands.
                    """;
        }

        String[] accountList = accounts.split("[,\\s]+");
        StringBuilder cmd = new StringBuilder("solana-test-validator \\\n    --url devnet \\\n    --reset");
        
        for (String account : accountList) {
            if (!account.isBlank()) {
                cmd.append(" \\\n    --clone ").append(account.trim());
            }
        }

        if (includePrograms) {
            cmd.append("""
                     \\
                        --clone-upgradeable-program TokenkegQfeZyiNwAJbNbGKPFXCWuBvf9Ss623VQ5DA \\
                        --clone-upgradeable-program metaqbxxUerdq28cj1RbAWkYQm3ybzjb6a8bt518x1s""");
        }

        return String.format("""
                🔄 CLONE COMMAND GENERATED
                ═══════════════════════════════════════════════════════════════════
                
                Run this command to start local validator with cloned accounts:
                
                %s
                
                This will:
                • Start fresh local validator
                • Clone %d account(s) from devnet
                %s
                
                After starting, switch to local network:
                Use 'switch_network' tool with 'local'
                """, cmd.toString(), accountList.length,
                includePrograms ? "• Include Token and Metaplex programs" : "");
    }

    /**
     * Get the current RPC URL.
     */
    public String getCurrentRpcUrl() {
        return currentRpcUrl.get();
    }

    /**
     * Get the current network name.
     */
    public String getCurrentNetwork() {
        return currentNetwork.get();
    }
}
