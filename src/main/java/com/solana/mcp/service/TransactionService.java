package com.solana.mcp.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * Service for generating wallet-compatible transaction requests.
 * Uses Solana Pay protocol and wallet deep links - NO private keys handled.
 */
@Service
public class TransactionService {

    private static final Logger logger = LoggerFactory.getLogger(TransactionService.class);
    private static final BigDecimal LAMPORTS_PER_SOL = new BigDecimal("1000000000");

    // Wallet deep link prefixes
    private static final Map<String, WalletConfig> WALLETS = new HashMap<>();

    static {
        WALLETS.put("PHANTOM", new WalletConfig(
                "Phantom",
                "https://phantom.app/ul/v1/",
                "phantom://",
                "https://phantom.app"
        ));
        WALLETS.put("SOLFLARE", new WalletConfig(
                "Solflare",
                "https://solflare.com/ul/v1/",
                "solflare://",
                "https://solflare.com"
        ));
        WALLETS.put("BACKPACK", new WalletConfig(
                "Backpack",
                "https://backpack.app/ul/v1/",
                "backpack://",
                "https://backpack.app"
        ));
    }

    /**
     * Generate a Solana Pay URL for SOL transfer.
     * This URL can be opened in any Solana Pay compatible wallet.
     */
    public String generateSolanaPayUrl(String recipientAddress, BigDecimal amountSol, String label, String message) {
        try {
            StringBuilder url = new StringBuilder();
            url.append("solana:").append(recipientAddress);
            
            // Add amount if specified
            if (amountSol != null && amountSol.compareTo(BigDecimal.ZERO) > 0) {
                url.append("?amount=").append(amountSol.stripTrailingZeros().toPlainString());
            }
            
            // Add optional label
            if (label != null && !label.isBlank()) {
                url.append(url.toString().contains("?") ? "&" : "?");
                url.append("label=").append(URLEncoder.encode(label, StandardCharsets.UTF_8));
            }
            
            // Add optional message/memo
            if (message != null && !message.isBlank()) {
                url.append(url.toString().contains("?") ? "&" : "?");
                url.append("message=").append(URLEncoder.encode(message, StandardCharsets.UTF_8));
            }

            return url.toString();

        } catch (Exception e) {
            logger.error("Failed to generate Solana Pay URL", e);
            return "Error generating URL: " + e.getMessage();
        }
    }

    /**
     * Generate a Solana Pay URL for SPL token transfer.
     */
    public String generateTokenPayUrl(String recipientAddress, String tokenMint, BigDecimal amount, String label, String message) {
        try {
            StringBuilder url = new StringBuilder();
            url.append("solana:").append(recipientAddress);
            url.append("?spl-token=").append(tokenMint);
            
            if (amount != null && amount.compareTo(BigDecimal.ZERO) > 0) {
                url.append("&amount=").append(amount.stripTrailingZeros().toPlainString());
            }
            
            if (label != null && !label.isBlank()) {
                url.append("&label=").append(URLEncoder.encode(label, StandardCharsets.UTF_8));
            }
            
            if (message != null && !message.isBlank()) {
                url.append("&message=").append(URLEncoder.encode(message, StandardCharsets.UTF_8));
            }

            return url.toString();

        } catch (Exception e) {
            logger.error("Failed to generate token pay URL", e);
            return "Error generating URL: " + e.getMessage();
        }
    }

    /**
     * Generate a comprehensive transfer request with multiple wallet options.
     */
    public String generateTransferRequest(String recipientAddress, BigDecimal amountSol, String memo) {
        try {
            String solanaPayUrl = generateSolanaPayUrl(recipientAddress, amountSol, "Transfer", memo);
            
            StringBuilder result = new StringBuilder();
            result.append("💸 SOL Transfer Request\n");
            result.append("═".repeat(50)).append("\n\n");
            
            result.append("📤 To: ").append(recipientAddress).append("\n");
            result.append("💰 Amount: ").append(amountSol.stripTrailingZeros().toPlainString()).append(" SOL\n");
            if (memo != null && !memo.isBlank()) {
                result.append("📝 Memo: ").append(memo).append("\n");
            }
            result.append("\n");
            
            // Solana Pay URL (universal)
            result.append("🔗 Solana Pay URL (works with any compatible wallet):\n");
            result.append(solanaPayUrl).append("\n\n");
            
            // Wallet-specific deep links
            result.append("📱 Wallet Deep Links:\n\n");
            
            // Phantom
            result.append("👻 Phantom:\n");
            result.append(generatePhantomBrowseLink(solanaPayUrl)).append("\n\n");
            
            // Solflare
            result.append("☀️ Solflare:\n");
            result.append(generateSolflareBrowseLink(solanaPayUrl)).append("\n\n");
            
            result.append("───────────────────────────────────────────────────\n");
            result.append("📋 Instructions:\n");
            result.append("1. Copy the Solana Pay URL or click a wallet link\n");
            result.append("2. Your wallet will open with the transaction details\n");
            result.append("3. Review and confirm the transaction in your wallet\n");
            result.append("4. The transaction will be signed and sent by your wallet\n");

            return result.toString();

        } catch (Exception e) {
            logger.error("Failed to generate transfer request", e);
            return "Error: " + e.getMessage();
        }
    }

    /**
     * Generate token transfer request with wallet options.
     */
    public String generateTokenTransferRequest(String recipientAddress, String tokenMint, String tokenSymbol, BigDecimal amount, String memo) {
        try {
            String solanaPayUrl = generateTokenPayUrl(recipientAddress, tokenMint, amount, "Token Transfer", memo);
            
            StringBuilder result = new StringBuilder();
            result.append("🪙 Token Transfer Request\n");
            result.append("═".repeat(50)).append("\n\n");
            
            result.append("📤 To: ").append(recipientAddress).append("\n");
            result.append("💰 Amount: ").append(amount.stripTrailingZeros().toPlainString()).append(" ").append(tokenSymbol).append("\n");
            result.append("🏷️ Token Mint: ").append(tokenMint).append("\n");
            if (memo != null && !memo.isBlank()) {
                result.append("📝 Memo: ").append(memo).append("\n");
            }
            result.append("\n");
            
            result.append("🔗 Solana Pay URL:\n");
            result.append(solanaPayUrl).append("\n\n");
            
            result.append("📱 Wallet Deep Links:\n\n");
            result.append("👻 Phantom:\n");
            result.append(generatePhantomBrowseLink(solanaPayUrl)).append("\n\n");
            
            result.append("───────────────────────────────────────────────────\n");
            result.append("📋 Instructions:\n");
            result.append("1. Copy the Solana Pay URL or click a wallet link\n");
            result.append("2. Your wallet will open with the transaction details\n");
            result.append("3. Review and confirm the transaction in your wallet\n");

            return result.toString();

        } catch (Exception e) {
            logger.error("Failed to generate token transfer request", e);
            return "Error: " + e.getMessage();
        }
    }

    /**
     * Generate a request for SOL airdrop (devnet only).
     */
    public String generateAirdropInfo(String walletAddress) {
        StringBuilder result = new StringBuilder();
        result.append("🚰 SOL Airdrop (Devnet Only)\n");
        result.append("═".repeat(50)).append("\n\n");
        
        result.append("Wallet: ").append(walletAddress).append("\n\n");
        
        result.append("To get free SOL on devnet, use one of these options:\n\n");
        
        result.append("1️⃣ Solana CLI:\n");
        result.append("   solana airdrop 2 ").append(walletAddress).append(" --url devnet\n\n");
        
        result.append("2️⃣ Web Faucet:\n");
        result.append("   https://faucet.solana.com\n\n");
        
        result.append("3️⃣ SolFaucet:\n");
        result.append("   https://solfaucet.com\n\n");
        
        result.append("⚠️ Note: Airdrops only work on devnet/testnet, not mainnet!\n");

        return result.toString();
    }

    /**
     * List supported wallets and their features.
     */
    public String listSupportedWallets() {
        StringBuilder result = new StringBuilder();
        result.append("👛 Supported Solana Wallets\n");
        result.append("═".repeat(50)).append("\n\n");
        
        result.append("👻 Phantom\n");
        result.append("   • Browser extension & mobile app\n");
        result.append("   • Supports Solana Pay\n");
        result.append("   • https://phantom.app\n\n");
        
        result.append("☀️ Solflare\n");
        result.append("   • Browser extension & mobile app\n");
        result.append("   • Supports Solana Pay\n");
        result.append("   • https://solflare.com\n\n");
        
        result.append("🎒 Backpack\n");
        result.append("   • Browser extension & mobile app\n");
        result.append("   • Supports xNFTs\n");
        result.append("   • https://backpack.app\n\n");
        
        result.append("💼 Other Compatible Wallets:\n");
        result.append("   • Glow Wallet\n");
        result.append("   • Brave Wallet\n");
        result.append("   • Coin98\n");
        result.append("   • Trust Wallet\n\n");
        
        result.append("All these wallets support Solana Pay URLs for transactions.\n");

        return result.toString();
    }

    /**
     * Generate wallet connection instructions.
     */
    public String getWalletConnectionGuide(String walletName) {
        String wallet = walletName != null ? walletName.toUpperCase().trim() : "PHANTOM";
        
        StringBuilder result = new StringBuilder();
        result.append("🔌 Wallet Connection Guide\n");
        result.append("═".repeat(50)).append("\n\n");
        
        switch (wallet) {
            case "PHANTOM" -> {
                result.append("👻 Connecting with Phantom\n\n");
                result.append("Browser Extension:\n");
                result.append("1. Install from https://phantom.app/download\n");
                result.append("2. Create or import a wallet\n");
                result.append("3. When you see a Solana Pay link, click it\n");
                result.append("4. Phantom will open and show the transaction\n");
                result.append("5. Review and approve in Phantom\n\n");
                result.append("Mobile App:\n");
                result.append("1. Download Phantom from App Store/Play Store\n");
                result.append("2. Tap Solana Pay links to open in Phantom\n");
                result.append("3. Or scan QR codes with Phantom's scanner\n");
            }
            case "SOLFLARE" -> {
                result.append("☀️ Connecting with Solflare\n\n");
                result.append("1. Install from https://solflare.com/download\n");
                result.append("2. Create or import a wallet\n");
                result.append("3. Click Solana Pay links to open transactions\n");
                result.append("4. Review and approve in Solflare\n");
            }
            case "BACKPACK" -> {
                result.append("🎒 Connecting with Backpack\n\n");
                result.append("1. Install from https://backpack.app/download\n");
                result.append("2. Create or import a wallet\n");
                result.append("3. Click Solana Pay links to open transactions\n");
                result.append("4. Review and approve in Backpack\n");
            }
            default -> {
                result.append("General Wallet Connection:\n\n");
                result.append("1. Install your preferred Solana wallet\n");
                result.append("2. Create or import a wallet\n");
                result.append("3. Use Solana Pay URLs to initiate transactions\n");
                result.append("4. The wallet will prompt you to approve\n");
            }
        }

        return result.toString();
    }

    /**
     * Generate a simple payment request with QR code URL.
     */
    public String generatePaymentRequest(String recipientAddress, BigDecimal amountSol, String label) {
        String solanaPayUrl = generateSolanaPayUrl(recipientAddress, amountSol, label, null);
        String qrCodeUrl = generateQrCodeUrl(solanaPayUrl);
        
        StringBuilder result = new StringBuilder();
        result.append("💳 Payment Request\n");
        result.append("═".repeat(50)).append("\n\n");
        
        result.append("📤 Pay to: ").append(recipientAddress).append("\n");
        if (amountSol != null) {
            result.append("💰 Amount: ").append(amountSol.stripTrailingZeros().toPlainString()).append(" SOL\n");
        }
        if (label != null) {
            result.append("🏷️ Label: ").append(label).append("\n");
        }
        result.append("\n");
        
        result.append("🔗 Payment Link:\n");
        result.append(solanaPayUrl).append("\n\n");
        
        result.append("📱 QR Code (scan with mobile wallet):\n");
        result.append(qrCodeUrl).append("\n\n");
        
        result.append("Copy the payment link or scan the QR code with your Solana wallet app.\n");

        return result.toString();
    }

    // Helper methods

    private String generatePhantomBrowseLink(String solanaPayUrl) {
        try {
            String encoded = URLEncoder.encode(solanaPayUrl, StandardCharsets.UTF_8);
            return "https://phantom.app/ul/browse/" + encoded;
        } catch (Exception e) {
            return solanaPayUrl;
        }
    }

    private String generateSolflareBrowseLink(String solanaPayUrl) {
        try {
            String encoded = URLEncoder.encode(solanaPayUrl, StandardCharsets.UTF_8);
            return "https://solflare.com/ul/v1/browse/" + encoded;
        } catch (Exception e) {
            return solanaPayUrl;
        }
    }

    private String generateQrCodeUrl(String data) {
        try {
            String encoded = URLEncoder.encode(data, StandardCharsets.UTF_8);
            // Using a public QR code API
            return "https://api.qrserver.com/v1/create-qr-code/?size=200x200&data=" + encoded;
        } catch (Exception e) {
            return "Error generating QR code URL";
        }
    }

    // Inner record for wallet configuration
    private record WalletConfig(String name, String universalLink, String deepLink, String website) {}
}
