---
title: Solana MCP Server
emoji: ⚡
colorFrom: purple
colorTo: blue
sdk: docker
app_port: 7860
pinned: false
license: mit
---

# Solana MCP Server

A Model Context Protocol (MCP) server for interacting with Solana blockchain via LLM chat interfaces.

## 🚀 Features

### Available Tools (31 Total)

| Category | Tool Name | Description |
|----------|-----------|-------------|
| **Wallet** | `create_solana_wallet` | Create new wallet with recovery phrase |
| **Wallet** | `get_solana_balance` | Get SOL balance for a wallet |
| **Wallet** | `get_solana_account_info` | Get detailed account information |
| **Wallet** | `get_solana_transaction_history` | Get recent transactions |
| **Wallet** | `get_balance_in_usd` | Get balance with USD value |
| **Network** | `get_solana_network_status` | Get network health and status |
| **Price** | `get_sol_price` | Get SOL price in any currency |
| **Price** | `get_token_price` | Get any token price |
| **Price** | `get_token_info` | Get detailed token information |
| **Price** | `convert_sol_to_usd` | Convert SOL to USD |
| **Tokens** | `get_token_balances` | Get all SPL token balances |
| **Tokens** | `get_specific_token_balance` | Get specific token balance |
| **Tokens** | `get_token_supply` | Get token supply info |
| **Tokens** | `get_largest_token_holders` | Get top token holders |
| **Tokens** | `search_token` | Search for token by name/symbol |
| **Transfers** | `create_sol_transfer` | Create SOL transfer request |
| **Transfers** | `create_token_transfer` | Create token transfer request |
| **Transfers** | `create_payment_request` | Create payment request with QR |
| **Transfers** | `get_solana_pay_url` | Generate Solana Pay URL |
| **Wallets** | `list_supported_wallets` | List supported wallets |
| **Wallets** | `get_wallet_guide` | Get wallet setup guide |
| **Airdrop** | `get_airdrop_info` | Get airdrop information |
| **Airdrop** | `request_devnet_airdrop` | Request free devnet SOL |
| **Token Creation** | `create_meme_coin` | Get meme coin creation guide |
| **Token Creation** | `get_token_creation_info` | Get token creation info |
| **Token Creation** | `create_liquidity_pool_guide` | Get LP creation guide |
| **Local Dev** | `get_local_validator_guide` | Get local validator setup |
| **Local Dev** | `check_local_validator` | Check if local validator running |
| **Local Dev** | `switch_network` | Switch between local/devnet/mainnet |
| **Local Dev** | `get_current_network` | Get current network info |
| **Local Dev** | `get_clone_accounts_command` | Get command to clone accounts |

## 🔧 Running the Server

```bash
./gradlew bootRun
```

Server starts on: `http://localhost:8090`

## 🖥️ Local Solana Validator Setup

For development and testing, you can run a local Solana validator with **unlimited free SOL** and **no rate limits**.

### Install Solana CLI

```bash
# Install Solana CLI (includes test-validator)
sh -c "$(curl -sSfL https://release.anza.xyz/stable/install)"

# Add to PATH (add to ~/.zshrc or ~/.bashrc)
export PATH="$HOME/.local/share/solana/install/active_release/bin:$PATH"

# Verify installation
solana --version
```

### Start Local Validator

```bash
# Basic start (fresh blockchain)
solana-test-validator

# Start with reset (clears all data)
solana-test-validator --reset

# Start and clone accounts from devnet
solana-test-validator --clone <ACCOUNT_ADDRESS> --url devnet

# Run in background
solana-test-validator > /dev/null 2>&1 &
```

### Configure CLI for Local

```bash
# Point CLI to local validator
solana config set --url localhost

# Check connection
solana cluster-version

# Create local wallet
solana-keygen new --outfile ~/.config/solana/local-wallet.json
solana config set --keypair ~/.config/solana/local-wallet.json
```

### Get Unlimited Free SOL (Local Only)

```bash
# Airdrop any amount - no rate limits!
solana airdrop 1000
solana airdrop 10000 <WALLET_ADDRESS>

# Check balance
solana balance
```

### Local Validator Endpoints

| Endpoint | URL |
|----------|-----|
| RPC | `http://127.0.0.1:8899` |
| WebSocket | `ws://127.0.0.1:8900` |
| Faucet | `http://127.0.0.1:9900` |

### Clone Accounts from Devnet

```bash
# Clone specific accounts to test with real data
solana-test-validator \
    --url devnet \
    --clone EPjFWdd5AufqSSqeM2qN1xzybapC8G4wEGGkZwyTDt1v \
    --clone DezXAZ8z7PnrnRJjz3wXBoRgixCa6xjnB7YaB1pPB263

# Clone with Token and Metaplex programs
solana-test-validator \
    --url devnet \
    --clone-upgradeable-program TokenkegQfeZyiNwAJbNbGKPFXCWuBvf9Ss623VQ5DA \
    --clone-upgradeable-program metaqbxxUerdq28cj1RbAWkYQm3ybzjb6a8bt518x1s
```

### When to Use Local vs Devnet

| Use Case | Local | Devnet |
|----------|-------|--------|
| Rapid development | ✅ | |
| Unlimited SOL | ✅ | |
| No rate limits | ✅ | |
| Offline development | ✅ | |
| Real network conditions | | ✅ |
| Verify on explorer | | ✅ |
| Integration testing | | ✅ |

## 🔌 MCP Endpoints

- **SSE Endpoint**: `http://localhost:8090/sse`
- **Message Endpoint**: `http://localhost:8090/mcp/messages`

## 🧪 Testing with Roo Code / Cline

Add this to your MCP settings configuration:

### For Roo Code (VS Code)

```json
{
  "mcpServers": {
    "solana-mcp": {
      "url": "http://localhost:8090/sse"
    }
  }
}
```

### For Claude Desktop

Add to your `claude_desktop_config.json`:

```json
{
  "mcpServers": {
    "solana-mcp": {
      "url": "http://localhost:8090/sse"
    }
  }
}
```

## 💬 Example Prompts

Once connected, try these prompts:

1. **Create Wallet**: "Create a new Solana wallet for me"

2. **Check Balance**: "What is the SOL balance for wallet 7xKXtg2CW87d97TXJSDpbD5jBkheTqA83TZRuJosgAsU?"

3. **Get Airdrop**: "Request 2 SOL airdrop for my wallet on devnet"

4. **Token Price**: "What's the current price of BONK?"

5. **Create Meme Coin**: "Help me create a meme coin called DogeCat with symbol DCAT"

6. **Switch Network**: "Switch to local validator"

7. **Local Validator**: "How do I set up a local Solana validator?"

## ⚙️ Configuration

Edit `src/main/resources/application.yaml`:

```yaml
solana:
  rpc:
    url: https://api.devnet.solana.com
    # Networks available:
    # local: http://127.0.0.1:8899
    # devnet: https://api.devnet.solana.com
    # mainnet: https://api.mainnet-beta.solana.com
```

## 🏗️ Tech Stack

- Spring Boot 3.5.9
- Spring AI MCP Server 1.1.2
- Java 21
- Solana JSON-RPC API
- BitcoinJ (for wallet generation)
- EdDSA (for Ed25519 keys)

## 📋 Roadmap

- [x] Wallet generation (BIP39 mnemonic)
- [x] Balance & account info
- [x] Transaction history
- [x] Price feeds (CoinGecko)
- [x] SPL token operations
- [x] Solana Pay integration
- [x] Devnet airdrop
- [x] Token/Meme coin creation guide
- [x] Local validator support
- [x] Network switching (local/devnet/mainnet)
- [ ] NFT operations
- [ ] Stake account info
- [ ] DeFi integrations

## 📄 License

MIT
