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

## 🚀 Phase 1 - Basic Operations (Current)

### Available Tools

| Tool Name | Description |
|-----------|-------------|
| `get_solana_balance` | Get SOL balance for a wallet address |
| `get_solana_account_info` | Get detailed account information |
| `get_solana_transaction_history` | Get recent transaction history |
| `get_solana_network_status` | Get Solana network health and status |

## 🔧 Running the Server

```bash
./gradlew bootRun
```

Server starts on: `http://localhost:8090`

## 🔌 MCP Endpoints

- **SSE Endpoint**: `http://localhost:8090/sse`
- **Message Endpoint**: `http://localhost:8090/mcp/messages`

## 🧪 Testing with Roo Code / Cline

Add this to your MCP settings configuration:

### For Roo Code (VS Code)

1. Open Roo Code settings
2. Go to MCP Servers configuration
3. Add a new server with:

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

## 💬 Example Prompts to Test

Once connected, try these prompts:

1. **Check Balance**:
   > "What is the SOL balance for wallet 7xKXtg2CW87d97TXJSDpbD5jBkheTqA83TZRuJosgAsU?"

2. **Network Status**:
   > "What's the current status of the Solana network?"

3. **Transaction History**:
   > "Show me the last 5 transactions for wallet 7xKXtg2CW87d97TXJSDpbD5jBkheTqA83TZRuJosgAsU"

4. **Account Info**:
   > "Get account details for this Solana address: 7xKXtg2CW87d97TXJSDpbD5jBkheTqA83TZRuJosgAsU"

## 📋 Roadmap

### Phase 2 - Price & Token Operations
- [ ] Get SOL price in USD
- [ ] Get token balances (SPL tokens)
- [ ] Get token price/info

### Phase 3 - Transaction Operations
- [ ] Transfer SOL
- [ ] Send SPL tokens
- [ ] Airdrop (devnet only)

### Phase 4 - Advanced Features
- [ ] Latest token launches
- [ ] Token holder info
- [ ] Stake account info
- [ ] NFT operations

## ⚙️ Configuration

Edit `src/main/resources/application.yaml`:

```yaml
solana:
  rpc:
    url: https://api.mainnet-beta.solana.com
    # For testing: https://api.devnet.solana.com
```

## 🏗️ Tech Stack

- Spring Boot 3.5.9
- Spring AI MCP Server
- Java 21
- Solana JSON-RPC API
