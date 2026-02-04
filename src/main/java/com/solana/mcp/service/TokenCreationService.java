package com.solana.mcp.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * Service for creating SPL tokens (meme coins) on Solana.
 * Provides CLI commands and guides for token creation since on-chain 
 * token creation requires transaction signing.
 */
@Service
public class TokenCreationService {

    private static final Logger logger = LoggerFactory.getLogger(TokenCreationService.class);

    // Metaplex Token Metadata Program
    private static final String TOKEN_METADATA_PROGRAM = "metaqbxxUerdq28cj1RbAWkYQm3ybzjb6a8bt518x1s";
    private static final String TOKEN_PROGRAM = "TokenkegQfeZyiNwAJbNbGKPFXCWuBvf9Ss623VQ5DA";
    private static final String TOKEN_2022_PROGRAM = "TokenzQdBNbLqP5VEhdkAS6EPFLC1PHnBqCXEpPxuEb";

    /**
     * Generate complete guide and CLI commands to create a meme coin on Solana.
     */
    public String generateMemeCoinCreationGuide(String tokenName, String tokenSymbol, 
            String description, BigDecimal totalSupply, int decimals, 
            String imageUrl, String creatorWallet, boolean revokeMintAuthority) {
        
        // Validate inputs
        if (tokenName == null || tokenName.isBlank()) {
            return "❌ Error: Token name is required";
        }
        if (tokenSymbol == null || tokenSymbol.isBlank()) {
            return "❌ Error: Token symbol is required";
        }
        if (totalSupply == null || totalSupply.compareTo(BigDecimal.ZERO) <= 0) {
            return "❌ Error: Total supply must be greater than 0";
        }
        if (decimals < 0 || decimals > 9) {
            return "❌ Error: Decimals must be between 0 and 9";
        }

        // Calculate raw amount with decimals
        BigInteger rawSupply = totalSupply.multiply(BigDecimal.TEN.pow(decimals)).toBigInteger();
        
        StringBuilder guide = new StringBuilder();
        
        guide.append(String.format("""
                🚀 MEME COIN CREATION GUIDE: $%s
                ═══════════════════════════════════════════════════════════════════
                
                📋 Token Details:
                ───────────────────────────────────────────────────────────────────
                • Name: %s
                • Symbol: %s
                • Decimals: %d
                • Total Supply: %s %s
                • Raw Supply (with decimals): %s
                %s%s
                
                """, 
                tokenSymbol.toUpperCase(),
                tokenName, 
                tokenSymbol.toUpperCase(), 
                decimals,
                formatNumber(totalSupply), tokenSymbol.toUpperCase(),
                rawSupply.toString(),
                description != null ? "• Description: " + description + "\n" : "",
                imageUrl != null ? "• Image: " + imageUrl + "\n" : ""));

        // Method 1: Solana CLI
        guide.append(generateCliCommands(tokenName, tokenSymbol, description, 
                totalSupply, decimals, imageUrl, creatorWallet, revokeMintAuthority, rawSupply));

        // Method 2: Using tools (pump.fun, etc)
        guide.append(generateNoCodeOptions(tokenName, tokenSymbol, description, imageUrl));

        // Method 3: Programmatic approach
        guide.append(generateProgrammaticGuide(tokenName, tokenSymbol, decimals));

        // Important tips
        guide.append(generateTips(revokeMintAuthority));

        return guide.toString();
    }

    private String generateCliCommands(String tokenName, String tokenSymbol, String description,
            BigDecimal totalSupply, int decimals, String imageUrl, String creatorWallet,
            boolean revokeMintAuthority, BigInteger rawSupply) {
        
        StringBuilder cli = new StringBuilder();
        
        cli.append("""
                
                🔧 METHOD 1: SOLANA CLI (Full Control)
                ═══════════════════════════════════════════════════════════════════
                
                📦 Prerequisites:
                ───────────────────────────────────────────────────────────────────
                # Install Solana CLI
                sh -c "$(curl -sSfL https://release.anza.xyz/stable/install)"
                
                # Install SPL Token CLI
                cargo install spl-token-cli
                
                # Install Metaboss (for metadata)
                cargo install metaboss
                
                # Set network (use devnet for testing first!)
                solana config set --url devnet
                # For mainnet: solana config set --url mainnet-beta
                
                # Check your wallet
                solana address
                solana balance
                
                """);

        cli.append(String.format("""
                📝 Step 1: Create the Token Mint
                ───────────────────────────────────────────────────────────────────
                # Create new token with %d decimals
                spl-token create-token --decimals %d
                
                # Save the MINT ADDRESS that is output (e.g., 7xKXtg2CW87d97TXJSDpbD5jBkheTqA83TZRuJosgAsU)
                # You'll need this for all following commands!
                
                """, decimals, decimals));

        cli.append(String.format("""
                📝 Step 2: Create Token Account & Mint Supply
                ───────────────────────────────────────────────────────────────────
                # Create token account for your wallet
                spl-token create-account <MINT_ADDRESS>
                
                # Mint the total supply
                spl-token mint <MINT_ADDRESS> %s
                
                # Verify balance
                spl-token balance <MINT_ADDRESS>
                
                """, totalSupply.toPlainString()));

        cli.append(String.format("""
                📝 Step 3: Add Token Metadata (Name, Symbol, Image)
                ───────────────────────────────────────────────────────────────────
                # First, create a metadata JSON file and upload to a permanent URL
                # (Use Arweave, IPFS, or a reliable host)
                
                # metadata.json content:
                {
                    "name": "%s",
                    "symbol": "%s",
                    "description": "%s",
                    "image": "%s",
                    "attributes": [],
                    "properties": {
                        "files": [{"uri": "%s", "type": "image/png"}]
                    }
                }
                
                # Upload metadata.json and get the URL, then:
                metaboss create metadata \\
                    --keypair ~/.config/solana/id.json \\
                    --mint <MINT_ADDRESS> \\
                    --name "%s" \\
                    --symbol "%s" \\
                    --uri <METADATA_JSON_URL>
                
                """, 
                tokenName, tokenSymbol.toUpperCase(), 
                description != null ? description : "A Solana meme token",
                imageUrl != null ? imageUrl : "https://your-image-url.com/token.png",
                imageUrl != null ? imageUrl : "https://your-image-url.com/token.png",
                tokenName, tokenSymbol.toUpperCase()));

        if (revokeMintAuthority) {
            cli.append("""
                📝 Step 4: Revoke Mint Authority (IMPORTANT FOR TRUST!)
                ───────────────────────────────────────────────────────────────────
                # This makes supply FIXED - no more tokens can ever be minted
                spl-token authorize <MINT_ADDRESS> mint --disable
                
                # Also revoke freeze authority (recommended)
                spl-token authorize <MINT_ADDRESS> freeze --disable
                
                # ⚠️ WARNING: This is IRREVERSIBLE! Double-check everything first.
                
                """);
        }

        return cli.toString();
    }

    private String generateNoCodeOptions(String tokenName, String tokenSymbol, 
            String description, String imageUrl) {
        
        // Create pump.fun style URL params
        String pumpParams = "";
        try {
            pumpParams = String.format("?name=%s&ticker=%s", 
                    URLEncoder.encode(tokenName, StandardCharsets.UTF_8),
                    URLEncoder.encode(tokenSymbol.toUpperCase(), StandardCharsets.UTF_8));
        } catch (Exception e) {
            pumpParams = "";
        }

        return String.format("""
                
                🎮 METHOD 2: NO-CODE PLATFORMS (Easiest)
                ═══════════════════════════════════════════════════════════════════
                
                These platforms let you create tokens with just a few clicks:
                
                🔥 Pump.fun (Most Popular for Meme Coins)
                ───────────────────────────────────────────────────────────────────
                URL: https://pump.fun%s
                
                • Instant token creation
                • Built-in bonding curve (automatic liquidity)
                • No upfront liquidity needed
                • Automatic Raydium migration at $69k market cap
                • Cost: ~0.02 SOL
                
                ⚡ Steps:
                1. Go to pump.fun
                2. Connect your Phantom/Solflare wallet
                3. Enter token name: %s
                4. Enter symbol: %s
                5. Add description and image
                6. Click "Create Coin"
                7. Done! Token is live immediately
                
                🌐 Other Platforms:
                ───────────────────────────────────────────────────────────────────
                • Cook.meme - https://cook.meme
                • Moonshot - https://moonshot.cc
                • Believe.app - https://believe.app
                • Dexlab - https://www.dexlab.space/mintinglab
                • Token Creator - https://sol-tools.tonyboyle.io/token-creator
                
                """, pumpParams, tokenName, tokenSymbol.toUpperCase());
    }

    private String generateProgrammaticGuide(String tokenName, String tokenSymbol, int decimals) {
        return String.format("""
                
                💻 METHOD 3: PROGRAMMATIC (JavaScript/TypeScript)
                ═══════════════════════════════════════════════════════════════════
                
                # Install dependencies
                npm install @solana/web3.js @solana/spl-token @metaplex-foundation/mpl-token-metadata
                
                ```typescript
                import { 
                    Connection, Keypair, PublicKey, 
                    sendAndConfirmTransaction, Transaction 
                } from '@solana/web3.js';
                import { 
                    createMint, getOrCreateAssociatedTokenAccount, 
                    mintTo, setAuthority, AuthorityType 
                } from '@solana/spl-token';
                import { 
                    createCreateMetadataAccountV3Instruction,
                    PROGRAM_ID as TOKEN_METADATA_PROGRAM_ID
                } from '@metaplex-foundation/mpl-token-metadata';
                
                const connection = new Connection('https://api.mainnet-beta.solana.com');
                const wallet = Keypair.fromSecretKey(/* your secret key */);
                
                // 1. Create the mint
                const mint = await createMint(
                    connection,
                    wallet,           // payer
                    wallet.publicKey, // mint authority
                    wallet.publicKey, // freeze authority
                    %d                // decimals
                );
                console.log('Mint created:', mint.toBase58());
                
                // 2. Create token account
                const tokenAccount = await getOrCreateAssociatedTokenAccount(
                    connection, wallet, mint, wallet.publicKey
                );
                
                // 3. Mint tokens
                await mintTo(
                    connection, wallet, mint, 
                    tokenAccount.address, wallet,
                    1000000000 * (10 ** %d) // 1 billion tokens
                );
                
                // 4. Add metadata (see Metaplex docs for full example)
                // 5. Revoke mint authority
                await setAuthority(
                    connection, wallet, mint, wallet,
                    AuthorityType.MintTokens, null
                );
                ```
                
                📚 Full Guide: https://spl.solana.com/token
                
                """, decimals, decimals);
    }

    private String generateTips(boolean revokeMintAuthority) {
        return String.format("""
                
                💡 IMPORTANT TIPS FOR MEME COIN SUCCESS
                ═══════════════════════════════════════════════════════════════════
                
                ✅ Do's:
                • %s
                • Create an engaging image/logo (400x400 PNG recommended)
                • Build a community (Twitter/X, Telegram, Discord)
                • Start on devnet to test everything first
                • Keep some supply for marketing/airdrops
                • Be transparent about tokenomics
                
                ❌ Don'ts:
                • Don't create tokens to scam people
                • Don't promise unrealistic returns
                • Don't buy your own token to fake volume
                • Don't abandon the project (rug pull)
                
                💰 Estimated Costs (Mainnet):
                • Token creation: ~0.01-0.02 SOL
                • Metadata upload: ~0.01 SOL
                • Creating liquidity pool: ~0.5-2 SOL
                • Total minimum: ~1-3 SOL
                
                🧪 Testing Checklist:
                • [ ] Test on devnet first
                • [ ] Verify token appears in explorers
                • [ ] Test transfers work correctly
                • [ ] Confirm metadata displays properly
                • [ ] Check decimals are correct
                
                🔗 Useful Links:
                • Solana Explorer: https://explorer.solana.com
                • Solscan: https://solscan.io
                • Birdeye: https://birdeye.so
                • DexScreener: https://dexscreener.com/solana
                
                """, revokeMintAuthority ? 
                    "Revoke mint authority (you chose this ✓) - builds trust!" : 
                    "Consider revoking mint authority to build trust");
    }

    /**
     * Get quick info about token creation costs and requirements.
     */
    public String getTokenCreationInfo() {
        return """
                🪙 SOLANA TOKEN CREATION INFO
                ═══════════════════════════════════════════════════════════════════
                
                Creating a token (meme coin) on Solana requires:
                
                📋 Requirements:
                • Solana wallet with SOL for fees
                • Token name and symbol
                • Logo image (recommended: 400x400 PNG)
                • Description
                • Decide on: total supply, decimals, mint authority
                
                💰 Costs:
                ───────────────────────────────────────────────────────────────────
                Platform          | Cost        | Difficulty | Features
                ------------------|-------------|------------|------------------
                Pump.fun          | ~0.02 SOL   | Easy       | Auto liquidity
                Solana CLI        | ~0.05 SOL   | Advanced   | Full control
                Dexlab            | ~0.2 SOL    | Medium     | LP creation
                
                📊 Common Settings for Meme Coins:
                • Decimals: 6-9 (6 is standard, 9 matches SOL)
                • Supply: 1 billion - 1 trillion
                • Mint Authority: Revoked (important for trust!)
                • Freeze Authority: Revoked
                
                🔧 Use the 'create_meme_coin' tool to get detailed instructions!
                """;
    }

    /**
     * Generate commands to create liquidity pool on Raydium.
     */
    public String generateLiquidityPoolGuide(String tokenMint, String baseAmount, String quoteAmount) {
        return String.format("""
                🌊 CREATING LIQUIDITY POOL ON RAYDIUM
                ═══════════════════════════════════════════════════════════════════
                
                Token Mint: %s
                
                📋 Prerequisites:
                • Your token is created with metadata
                • You have enough tokens to provide liquidity
                • You have SOL for the paired side
                
                🔗 Raydium Pool Creation:
                ───────────────────────────────────────────────────────────────────
                1. Go to: https://raydium.io/liquidity/create-pool/
                2. Connect your wallet
                3. Select your token: %s
                4. Pair with SOL or USDC
                5. Set initial price by adjusting amounts:
                   • Token amount: %s
                   • SOL/USDC amount: %s
                6. Review and confirm transaction
                
                💡 Pricing Tips:
                • Initial price = Quote Amount / Token Amount
                • Start with reasonable liquidity (1-10 SOL minimum)
                • Lower initial price = higher potential upside
                • Consider market cap at your initial price
                
                Example: 1,000,000 tokens + 1 SOL = $0.00018/token (at $180 SOL)
                         Market cap = $180,000 fully diluted
                
                ⚠️ Warning:
                • Liquidity is locked once added
                • Initial liquidity sets the starting price
                • Low liquidity = high slippage for traders
                
                🔗 Alternative DEXs:
                • Orca: https://www.orca.so
                • Meteora: https://meteora.ag
                • OpenBook: https://www.openbook-solana.com
                """, tokenMint, tokenMint, 
                baseAmount != null ? baseAmount : "1,000,000",
                quoteAmount != null ? quoteAmount : "1 SOL");
    }

    private String formatNumber(BigDecimal number) {
        if (number.compareTo(new BigDecimal("1000000000000")) >= 0) {
            return number.divide(new BigDecimal("1000000000000"), 2, java.math.RoundingMode.HALF_UP) + " trillion";
        } else if (number.compareTo(new BigDecimal("1000000000")) >= 0) {
            return number.divide(new BigDecimal("1000000000"), 2, java.math.RoundingMode.HALF_UP) + " billion";
        } else if (number.compareTo(new BigDecimal("1000000")) >= 0) {
            return number.divide(new BigDecimal("1000000"), 2, java.math.RoundingMode.HALF_UP) + " million";
        }
        return number.toPlainString();
    }
}
