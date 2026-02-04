package com.solana.mcp.tools;

import com.solana.mcp.service.LocalValidatorService;
import com.solana.mcp.service.PriceService;
import com.solana.mcp.service.SolanaService;
import com.solana.mcp.service.TokenCreationService;
import com.solana.mcp.service.TokenService;
import com.solana.mcp.service.TransactionService;
import com.solana.mcp.service.WalletGeneratorService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * MCP Tools for Solana blockchain operations.
 * These tools are exposed via the MCP server for LLM interactions.
 */
@Component
public class SolanaMcpTools {

    private static final Logger logger = LoggerFactory.getLogger(SolanaMcpTools.class);

    private final SolanaService solanaService;
    private final PriceService priceService;
    private final TokenService tokenService;
    private final TokenCreationService tokenCreationService;
    private final TransactionService transactionService;
    private final WalletGeneratorService walletGeneratorService;
    private final LocalValidatorService localValidatorService;

    public SolanaMcpTools(SolanaService solanaService, PriceService priceService,
                          TokenService tokenService, TokenCreationService tokenCreationService,
                          TransactionService transactionService,
                          WalletGeneratorService walletGeneratorService,
                          LocalValidatorService localValidatorService) {
        this.solanaService = solanaService;
        this.priceService = priceService;
        this.tokenService = tokenService;
        this.tokenCreationService = tokenCreationService;
        this.transactionService = transactionService;
        this.walletGeneratorService = walletGeneratorService;
        this.localValidatorService = localValidatorService;
    }

    // ==================== WALLET GENERATION TOOLS ====================

    @Tool(name = "create_solana_wallet", description = "Create a new Solana wallet address with a secret recovery phrase (mnemonic). Returns the public address and the 12 or 24-word recovery phrase that can be used to import the wallet into Phantom, Solflare, or Backpack. WARNING: The recovery phrase must be stored securely - anyone with it can access the funds!")
    public String createSolanaWallet(
            @ToolParam(description = "Number of words in the recovery phrase: 12 (standard) or 24 (extra security). Default is 12.")
            Integer wordCount) {
        int words = (wordCount != null && wordCount == 24) ? 24 : 12;
        logger.info("🔧 Tool called: create_solana_wallet with {} words", words);
        String result = walletGeneratorService.generateWallet(words);
        logger.info("✅ New Solana wallet created");
        return result;
    }

    // ==================== WALLET & ACCOUNT TOOLS ====================

    @Tool(name = "get_solana_balance", description = "Get the SOL balance for a Solana wallet address. Returns the balance in SOL and lamports.")
    public String getBalance(
            @ToolParam(description = "The Solana wallet address (public key) to check balance for. Example: 7xKXtg2CW87d97TXJSDpbD5jBkheTqA83TZRuJosgAsU")
            String walletAddress) {
        logger.info("🔧 Tool called: get_solana_balance for wallet: {}", walletAddress);
        String result = solanaService.getBalance(walletAddress);
        logger.info("✅ Balance retrieved for wallet: {}", walletAddress);
        return result;
    }

    @Tool(name = "get_solana_account_info", description = "Get detailed account information for a Solana wallet address including owner program, executable status, and rent epoch.")
    public String getAccountInfo(
            @ToolParam(description = "The Solana wallet address (public key) to get account info for")
            String walletAddress) {
        logger.info("🔧 Tool called: get_solana_account_info for wallet: {}", walletAddress);
        String result = solanaService.getAccountInfo(walletAddress);
        logger.info("✅ Account info retrieved for wallet: {}", walletAddress);
        return result;
    }

    @Tool(name = "get_solana_transaction_history", description = "Get recent transaction history for a Solana wallet address. Shows transaction signatures, status, and timestamps.")
    public String getTransactionHistory(
            @ToolParam(description = "The Solana wallet address (public key) to get transaction history for")
            String walletAddress,
            @ToolParam(description = "Number of recent transactions to fetch (default: 10, max: 1000)")
            Integer limit) {
        int txLimit = (limit != null && limit > 0) ? limit : 10;
        logger.info("🔧 Tool called: get_solana_transaction_history for wallet: {}, limit: {}", walletAddress, txLimit);
        String result = solanaService.getTransactionHistory(walletAddress, txLimit);
        logger.info("✅ Transaction history retrieved for wallet: {}", walletAddress);
        return result;
    }

    @Tool(name = "get_solana_network_status", description = "Get current Solana network status including health, current slot, and epoch information.")
    public String getNetworkStatus() {
        logger.info("🔧 Tool called: get_solana_network_status");
        String result = solanaService.getNetworkStatus();
        logger.info("✅ Network status retrieved");
        return result;
    }

    // ==================== PRICE TOOLS ====================

    @Tool(name = "get_sol_price", description = "Get the current price of SOL (Solana) in USD or other currency. Includes 24h change, market cap, and volume.")
    public String getSolPrice(
            @ToolParam(description = "Currency to show price in (default: usd). Examples: usd, eur, gbp, jpy")
            String currency) {
        logger.info("🔧 Tool called: get_sol_price, currency: {}", currency);
        String result = priceService.getSolPrice(currency);
        logger.info("✅ SOL price retrieved");
        return result;
    }

    @Tool(name = "get_token_price", description = "Get the current price of any cryptocurrency/token. Supports major tokens like SOL, BONK, JUP, WIF, RAY, ORCA, PYTH, JTO, etc.")
    public String getTokenPrice(
            @ToolParam(description = "Token name or symbol. Examples: SOL, BONK, JUP, WIF, RAY, ORCA, PYTH, JTO, USDC, USDT")
            String tokenName,
            @ToolParam(description = "Currency to show price in (default: usd)")
            String currency) {
        logger.info("🔧 Tool called: get_token_price, token: {}, currency: {}", tokenName, currency);
        String result = priceService.getTokenPrice(tokenName, currency);
        logger.info("✅ Token price retrieved for: {}", tokenName);
        return result;
    }

    @Tool(name = "get_token_info", description = "Get detailed information about a cryptocurrency including price, market cap, rank, supply, all-time high/low, and description.")
    public String getTokenInfo(
            @ToolParam(description = "Token name or symbol. Examples: SOL, BONK, JUP, WIF, RAY, ORCA")
            String tokenName) {
        logger.info("🔧 Tool called: get_token_info, token: {}", tokenName);
        String result = priceService.getTokenInfo(tokenName);
        logger.info("✅ Token info retrieved for: {}", tokenName);
        return result;
    }

    @Tool(name = "convert_sol_to_usd", description = "Convert a SOL amount to its current USD value.")
    public String convertSolToUsd(
            @ToolParam(description = "Amount of SOL to convert to USD")
            Double solAmount) {
        logger.info("🔧 Tool called: convert_sol_to_usd, amount: {} SOL", solAmount);
        String result = priceService.convertSolToUsd(BigDecimal.valueOf(solAmount));
        logger.info("✅ Conversion completed");
        return result;
    }

    @Tool(name = "get_balance_in_usd", description = "Get wallet SOL balance and its current value in USD.")
    public String getBalanceInUsd(
            @ToolParam(description = "The Solana wallet address to check")
            String walletAddress) {
        logger.info("🔧 Tool called: get_balance_in_usd for wallet: {}", walletAddress);
        String balanceInfo = solanaService.getBalance(walletAddress);
        // Extract SOL amount and convert
        try {
            String[] lines = balanceInfo.split("\n");
            for (String line : lines) {
                if (line.contains("Balance:")) {
                    String solPart = line.split(":")[1].trim().split(" ")[0];
                    BigDecimal solAmount = new BigDecimal(solPart);
                    String usdConversion = priceService.convertSolToUsd(solAmount);
                    logger.info("✅ Balance in USD retrieved for wallet: {}", walletAddress);
                    return balanceInfo + "\n\n💵 USD Value: " + usdConversion;
                }
            }
        } catch (Exception e) {
            logger.warn("Failed to convert balance to USD", e);
        }
        return balanceInfo;
    }

    // ==================== TOKEN TOOLS ====================

    @Tool(name = "get_token_balances", description = "Get all SPL token balances for a Solana wallet. Shows all tokens held including USDC, USDT, BONK, JUP, etc.")
    public String getTokenBalances(
            @ToolParam(description = "The Solana wallet address to check token balances for")
            String walletAddress) {
        logger.info("🔧 Tool called: get_token_balances for wallet: {}", walletAddress);
        String result = tokenService.getTokenBalances(walletAddress);
        logger.info("✅ Token balances retrieved for wallet: {}", walletAddress);
        return result;
    }

    @Tool(name = "get_specific_token_balance", description = "Get balance of a specific SPL token for a wallet using the token's mint address.")
    public String getSpecificTokenBalance(
            @ToolParam(description = "The Solana wallet address")
            String walletAddress,
            @ToolParam(description = "The token mint address. Example for USDC: EPjFWdd5AufqSSqeM2qN1xzybapC8G4wEGGkZwyTDt1v")
            String tokenMint) {
        logger.info("🔧 Tool called: get_specific_token_balance for wallet: {}, token: {}", walletAddress, tokenMint);
        String result = tokenService.getSpecificTokenBalance(walletAddress, tokenMint);
        logger.info("✅ Specific token balance retrieved");
        return result;
    }

    @Tool(name = "get_token_supply", description = "Get total supply information for a SPL token.")
    public String getTokenSupply(
            @ToolParam(description = "The token mint address")
            String tokenMint) {
        logger.info("🔧 Tool called: get_token_supply for token: {}", tokenMint);
        String result = tokenService.getTokenSupply(tokenMint);
        logger.info("✅ Token supply retrieved");
        return result;
    }

    @Tool(name = "get_largest_token_holders", description = "Get the largest holders of a specific SPL token.")
    public String getLargestTokenHolders(
            @ToolParam(description = "The token mint address")
            String tokenMint,
            @ToolParam(description = "Number of top holders to show (default: 10, max: 20)")
            Integer limit) {
        int holdersLimit = (limit != null && limit > 0) ? Math.min(limit, 20) : 10;
        logger.info("🔧 Tool called: get_largest_token_holders for token: {}, limit: {}", tokenMint, holdersLimit);
        String result = tokenService.getLargestTokenHolders(tokenMint, holdersLimit);
        logger.info("✅ Largest token holders retrieved");
        return result;
    }

    @Tool(name = "search_token", description = "Search for a token by name or symbol to find its mint address. Useful when you need the mint address for other operations.")
    public String searchToken(
            @ToolParam(description = "Token name or symbol to search for. Examples: USDC, BONK, JUP, WIF")
            String query) {
        logger.info("🔧 Tool called: search_token for query: {}", query);
        String result = tokenService.searchToken(query);
        logger.info("✅ Token search completed for: {}", query);
        return result;
    }

    // ==================== TRANSACTION TOOLS (Wallet-Based, No Private Keys) ====================

    @Tool(name = "create_sol_transfer", description = "Create a SOL transfer request that can be opened in any Solana wallet (Phantom, Solflare, Backpack). Returns Solana Pay URL and wallet deep links. NO private keys needed - your wallet handles signing.")
    public String createSolTransfer(
            @ToolParam(description = "Recipient wallet address to send SOL to")
            String recipientAddress,
            @ToolParam(description = "Amount of SOL to send")
            Double amount,
            @ToolParam(description = "Optional memo/note for the transaction")
            String memo) {
        logger.info("🔧 Tool called: create_sol_transfer to: {}, amount: {} SOL", recipientAddress, amount);
        String result = transactionService.generateTransferRequest(recipientAddress, BigDecimal.valueOf(amount), memo);
        logger.info("✅ SOL transfer request created");
        return result;
    }

    @Tool(name = "create_token_transfer", description = "Create a SPL token transfer request that can be opened in any Solana wallet. Returns Solana Pay URL. NO private keys needed.")
    public String createTokenTransfer(
            @ToolParam(description = "Recipient wallet address")
            String recipientAddress,
            @ToolParam(description = "Token mint address (use search_token to find it)")
            String tokenMint,
            @ToolParam(description = "Token symbol for display (e.g., USDC, BONK)")
            String tokenSymbol,
            @ToolParam(description = "Amount of tokens to send")
            Double amount,
            @ToolParam(description = "Optional memo/note")
            String memo) {
        logger.info("🔧 Tool called: create_token_transfer to: {}, token: {}, amount: {}", recipientAddress, tokenSymbol, amount);
        String result = transactionService.generateTokenTransferRequest(recipientAddress, tokenMint, tokenSymbol, BigDecimal.valueOf(amount), memo);
        logger.info("✅ Token transfer request created");
        return result;
    }

    @Tool(name = "create_payment_request", description = "Create a payment request with QR code that can be scanned by any Solana wallet. Great for receiving payments.")
    public String createPaymentRequest(
            @ToolParam(description = "Your wallet address to receive payment")
            String recipientAddress,
            @ToolParam(description = "Amount of SOL to request (optional, leave null for any amount)")
            Double amount,
            @ToolParam(description = "Label/description for the payment")
            String label) {
        logger.info("🔧 Tool called: create_payment_request for: {}, amount: {} SOL", recipientAddress, amount);
        BigDecimal amountBd = amount != null ? BigDecimal.valueOf(amount) : null;
        String result = transactionService.generatePaymentRequest(recipientAddress, amountBd, label);
        logger.info("✅ Payment request created");
        return result;
    }

    @Tool(name = "get_solana_pay_url", description = "Generate a Solana Pay URL for SOL transfer. This URL can be opened in any Solana Pay compatible wallet.")
    public String getSolanaPayUrl(
            @ToolParam(description = "Recipient wallet address")
            String recipientAddress,
            @ToolParam(description = "Amount of SOL")
            Double amount,
            @ToolParam(description = "Label for the transaction")
            String label,
            @ToolParam(description = "Message/memo")
            String message) {
        logger.info("🔧 Tool called: get_solana_pay_url for: {}, amount: {} SOL", recipientAddress, amount);
        BigDecimal amountBd = amount != null ? BigDecimal.valueOf(amount) : null;
        String result = transactionService.generateSolanaPayUrl(recipientAddress, amountBd, label, message);
        logger.info("✅ Solana Pay URL generated");
        return result;
    }

    @Tool(name = "list_supported_wallets", description = "List all supported Solana wallets that can be used for transactions (Phantom, Solflare, Backpack, etc).")
    public String listSupportedWallets() {
        logger.info("🔧 Tool called: list_supported_wallets");
        String result = transactionService.listSupportedWallets();
        logger.info("✅ Supported wallets listed");
        return result;
    }

    @Tool(name = "get_wallet_guide", description = "Get setup and connection guide for a specific wallet (Phantom, Solflare, Backpack).")
    public String getWalletGuide(
            @ToolParam(description = "Wallet name: phantom, solflare, or backpack")
            String walletName) {
        logger.info("🔧 Tool called: get_wallet_guide for: {}", walletName);
        String result = transactionService.getWalletConnectionGuide(walletName);
        logger.info("✅ Wallet guide retrieved for: {}", walletName);
        return result;
    }

    @Tool(name = "get_airdrop_info", description = "Get information on how to get free SOL on devnet/testnet for testing. Includes faucet links and CLI commands.")
    public String getAirdropInfo(
            @ToolParam(description = "Your wallet address to receive the airdrop")
            String walletAddress) {
        logger.info("🔧 Tool called: get_airdrop_info for wallet: {}", walletAddress);
        String result = transactionService.generateAirdropInfo(walletAddress);
        logger.info("✅ Airdrop info generated for wallet: {}", walletAddress);
        return result;
    }

    @Tool(name = "request_devnet_airdrop", description = "Request free SOL on Solana devnet for testing. This actually sends SOL to your wallet (max 2 SOL per request). Only works on devnet, not mainnet.")
    public String requestDevnetAirdrop(
            @ToolParam(description = "The Solana wallet address to receive the airdrop")
            String walletAddress,
            @ToolParam(description = "Amount of SOL to request (max 2 SOL per request)")
            Double amount) {
        double solAmount = (amount != null && amount > 0) ? Math.min(amount, 2.0) : 1.0;
        logger.info("🔧 Tool called: request_devnet_airdrop for wallet: {}, amount: {} SOL", walletAddress, solAmount);
        String result = solanaService.requestAirdrop(walletAddress, solAmount);
        logger.info("✅ Airdrop request completed for wallet: {}", walletAddress);
        return result;
    }

    // ==================== TOKEN/MEME COIN CREATION TOOLS ====================

    @Tool(name = "create_meme_coin", description = "Get complete guide and CLI commands to create a meme coin (SPL token) on Solana. Returns step-by-step instructions for token creation, metadata setup, and minting. Supports both CLI and no-code platforms like pump.fun.")
    public String createMemeCoin(
            @ToolParam(description = "Name of your token (e.g., 'Doge Wif Hat')")
            String tokenName,
            @ToolParam(description = "Token symbol/ticker (e.g., 'WIF', 'BONK')")
            String tokenSymbol,
            @ToolParam(description = "Description of your token")
            String description,
            @ToolParam(description = "Total supply of tokens (e.g., 1000000000 for 1 billion)")
            Double totalSupply,
            @ToolParam(description = "Number of decimal places (6-9 recommended, 6 is standard)")
            Integer decimals,
            @ToolParam(description = "URL to token logo image (400x400 PNG recommended)")
            String imageUrl,
            @ToolParam(description = "Your wallet address that will be the creator/owner")
            String creatorWallet,
            @ToolParam(description = "Whether to revoke mint authority (recommended for trust - makes supply fixed)")
            Boolean revokeMintAuthority) {
        
        logger.info("🔧 Tool called: create_meme_coin for token: {} ({})", tokenName, tokenSymbol);
        
        int dec = (decimals != null && decimals >= 0 && decimals <= 9) ? decimals : 6;
        BigDecimal supply = (totalSupply != null && totalSupply > 0) ? BigDecimal.valueOf(totalSupply) : BigDecimal.valueOf(1_000_000_000);
        boolean revoke = revokeMintAuthority != null ? revokeMintAuthority : true;
        
        String result = tokenCreationService.generateMemeCoinCreationGuide(
                tokenName, tokenSymbol, description, supply, dec, imageUrl, creatorWallet, revoke);
        
        logger.info("✅ Meme coin creation guide generated for: {}", tokenSymbol);
        return result;
    }

    @Tool(name = "get_token_creation_info", description = "Get information about creating tokens on Solana including costs, requirements, and platform comparisons.")
    public String getTokenCreationInfo() {
        logger.info("🔧 Tool called: get_token_creation_info");
        String result = tokenCreationService.getTokenCreationInfo();
        logger.info("✅ Token creation info retrieved");
        return result;
    }

    @Tool(name = "create_liquidity_pool_guide", description = "Get guide for creating a liquidity pool on Raydium or other Solana DEXs for your token.")
    public String createLiquidityPoolGuide(
            @ToolParam(description = "Your token's mint address")
            String tokenMint,
            @ToolParam(description = "Amount of your tokens to add to pool")
            String tokenAmount,
            @ToolParam(description = "Amount of SOL to pair with (e.g., '1' for 1 SOL)")
            String solAmount) {
        logger.info("🔧 Tool called: create_liquidity_pool_guide for token: {}", tokenMint);
        String result = tokenCreationService.generateLiquidityPoolGuide(tokenMint, tokenAmount, solAmount);
        logger.info("✅ Liquidity pool guide generated");
        return result;
    }

    // ==================== LOCAL VALIDATOR & NETWORK TOOLS ====================

    @Tool(name = "get_local_validator_guide", description = "Get complete guide for setting up and running a local Solana validator (solana-test-validator) for development and testing. Includes installation, commands, and best practices.")
    public String getLocalValidatorGuide() {
        logger.info("🔧 Tool called: get_local_validator_guide");
        String result = localValidatorService.getLocalValidatorSetupGuide();
        logger.info("✅ Local validator guide retrieved");
        return result;
    }

    @Tool(name = "check_local_validator", description = "Check if a local Solana validator is running at localhost:8899. Returns status and connection info.")
    public String checkLocalValidator() {
        logger.info("🔧 Tool called: check_local_validator");
        String result = localValidatorService.checkLocalValidatorStatus();
        logger.info("✅ Local validator status checked");
        return result;
    }

    @Tool(name = "switch_network", description = "Switch between Solana networks: local (localhost validator), devnet (test network), or mainnet (production). All subsequent operations will use the selected network.")
    public String switchNetwork(
            @ToolParam(description = "Network to switch to: 'local' (localhost:8899), 'devnet', or 'mainnet'")
            String network) {
        logger.info("🔧 Tool called: switch_network to: {}", network);
        String result = localValidatorService.switchNetwork(network);
        logger.info("✅ Network switch attempted: {}", network);
        return result;
    }

    @Tool(name = "get_current_network", description = "Get information about the currently active Solana network (local, devnet, or mainnet).")
    public String getCurrentNetwork() {
        logger.info("🔧 Tool called: get_current_network");
        String result = localValidatorService.getCurrentNetworkInfo();
        logger.info("✅ Current network info retrieved");
        return result;
    }

    @Tool(name = "get_clone_accounts_command", description = "Generate command to clone accounts from devnet/mainnet to your local validator. Useful for testing with real account data.")
    public String getCloneAccountsCommand(
            @ToolParam(description = "Comma-separated list of account addresses to clone from devnet")
            String accounts,
            @ToolParam(description = "Whether to also include Token and Metaplex programs (recommended for token operations)")
            Boolean includePrograms) {
        logger.info("🔧 Tool called: get_clone_accounts_command");
        boolean programs = includePrograms != null ? includePrograms : true;
        String result = localValidatorService.getCloneAccountsCommand(accounts, programs);
        logger.info("✅ Clone command generated");
        return result;
    }
}
