package com.solana.mcp.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.Map;

/**
 * Service for fetching cryptocurrency prices from CoinGecko API.
 */
@Service
public class PriceService {

    private static final Logger logger = LoggerFactory.getLogger(PriceService.class);
    private static final String COINGECKO_API_URL = "https://api.coingecko.com/api/v3";
    
    // Common token mappings to CoinGecko IDs
    private static final Map<String, String> TOKEN_ID_MAP = new HashMap<>();
    
    static {
        TOKEN_ID_MAP.put("SOL", "solana");
        TOKEN_ID_MAP.put("SOLANA", "solana");
        TOKEN_ID_MAP.put("USDC", "usd-coin");
        TOKEN_ID_MAP.put("USDT", "tether");
        TOKEN_ID_MAP.put("RAY", "raydium");
        TOKEN_ID_MAP.put("RAYDIUM", "raydium");
        TOKEN_ID_MAP.put("JUP", "jupiter-exchange-solana");
        TOKEN_ID_MAP.put("JUPITER", "jupiter-exchange-solana");
        TOKEN_ID_MAP.put("BONK", "bonk");
        TOKEN_ID_MAP.put("WIF", "dogwifcoin");
        TOKEN_ID_MAP.put("DOGWIFHAT", "dogwifcoin");
        TOKEN_ID_MAP.put("JTO", "jito-governance-token");
        TOKEN_ID_MAP.put("JITO", "jito-governance-token");
        TOKEN_ID_MAP.put("PYTH", "pyth-network");
        TOKEN_ID_MAP.put("ORCA", "orca");
        TOKEN_ID_MAP.put("MARINADE", "marinade");
        TOKEN_ID_MAP.put("MSOL", "marinade-staked-sol");
        TOKEN_ID_MAP.put("RENDER", "render-token");
        TOKEN_ID_MAP.put("RNDR", "render-token");
        TOKEN_ID_MAP.put("HNT", "helium");
        TOKEN_ID_MAP.put("HELIUM", "helium");
    }

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    public PriceService() {
        this.restTemplate = new RestTemplate();
        this.objectMapper = new ObjectMapper();
    }

    /**
     * Get SOL price in specified currency (default USD).
     */
    public String getSolPrice(String currency) {
        return getTokenPrice("SOL", currency);
    }

    /**
     * Get token price by name or symbol.
     */
    public String getTokenPrice(String tokenName, String currency) {
        try {
            String cur = (currency == null || currency.isBlank()) ? "usd" : currency.toLowerCase();
            String tokenUpper = tokenName.toUpperCase().trim();
            
            // Map common names to CoinGecko IDs
            String coinGeckoId = TOKEN_ID_MAP.getOrDefault(tokenUpper, tokenName.toLowerCase());

            String url = String.format("%s/simple/price?ids=%s&vs_currencies=%s&include_24hr_change=true&include_market_cap=true&include_24hr_vol=true",
                    COINGECKO_API_URL, coinGeckoId, cur);

            HttpHeaders headers = new HttpHeaders();
            headers.set("Accept", "application/json");
            HttpEntity<String> entity = new HttpEntity<>(headers);

            ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.GET, entity, String.class);
            JsonNode root = objectMapper.readTree(response.getBody());

            if (root.isEmpty() || !root.has(coinGeckoId)) {
                return String.format("Token '%s' not found. Try using the full name or check the spelling.", tokenName);
            }

            JsonNode tokenData = root.get(coinGeckoId);
            BigDecimal price = new BigDecimal(tokenData.get(cur).asText());
            
            StringBuilder result = new StringBuilder();
            result.append(String.format("💰 %s Price\n", tokenUpper));
            result.append("═".repeat(40)).append("\n\n");
            result.append(String.format("Price: $%s %s\n", formatPrice(price), cur.toUpperCase()));

            if (tokenData.has(cur + "_24h_change")) {
                double change24h = tokenData.get(cur + "_24h_change").asDouble();
                String changeEmoji = change24h >= 0 ? "📈" : "📉";
                result.append(String.format("24h Change: %s %.2f%%\n", changeEmoji, change24h));
            }

            if (tokenData.has(cur + "_market_cap")) {
                long marketCap = tokenData.get(cur + "_market_cap").asLong();
                result.append(String.format("Market Cap: $%s\n", formatLargeNumber(marketCap)));
            }

            if (tokenData.has(cur + "_24h_vol")) {
                long volume = tokenData.get(cur + "_24h_vol").asLong();
                result.append(String.format("24h Volume: $%s\n", formatLargeNumber(volume)));
            }

            return result.toString();

        } catch (Exception e) {
            logger.error("Failed to get price for token: {}", tokenName, e);
            return "Error fetching price: " + e.getMessage();
        }
    }

    /**
     * Get detailed token information from CoinGecko.
     */
    public String getTokenInfo(String tokenName) {
        try {
            String tokenUpper = tokenName.toUpperCase().trim();
            String coinGeckoId = TOKEN_ID_MAP.getOrDefault(tokenUpper, tokenName.toLowerCase());

            String url = String.format("%s/coins/%s?localization=false&tickers=false&community_data=false&developer_data=false",
                    COINGECKO_API_URL, coinGeckoId);

            HttpHeaders headers = new HttpHeaders();
            headers.set("Accept", "application/json");
            HttpEntity<String> entity = new HttpEntity<>(headers);

            ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.GET, entity, String.class);
            JsonNode root = objectMapper.readTree(response.getBody());

            if (root.has("error")) {
                return String.format("Token '%s' not found.", tokenName);
            }

            StringBuilder result = new StringBuilder();
            result.append(String.format("📊 %s (%s)\n", 
                    root.get("name").asText(), 
                    root.get("symbol").asText().toUpperCase()));
            result.append("═".repeat(50)).append("\n\n");

            // Market data
            JsonNode marketData = root.get("market_data");
            if (marketData != null) {
                if (marketData.has("current_price") && marketData.get("current_price").has("usd")) {
                    BigDecimal price = new BigDecimal(marketData.get("current_price").get("usd").asText());
                    result.append(String.format("💵 Current Price: $%s\n", formatPrice(price)));
                }

                if (marketData.has("price_change_percentage_24h")) {
                    double change = marketData.get("price_change_percentage_24h").asDouble();
                    String emoji = change >= 0 ? "📈" : "📉";
                    result.append(String.format("%s 24h Change: %.2f%%\n", emoji, change));
                }

                if (marketData.has("price_change_percentage_7d")) {
                    double change = marketData.get("price_change_percentage_7d").asDouble();
                    String emoji = change >= 0 ? "📈" : "📉";
                    result.append(String.format("%s 7d Change: %.2f%%\n", emoji, change));
                }

                if (marketData.has("market_cap") && marketData.get("market_cap").has("usd")) {
                    long marketCap = marketData.get("market_cap").get("usd").asLong();
                    result.append(String.format("🏦 Market Cap: $%s\n", formatLargeNumber(marketCap)));
                }

                if (marketData.has("market_cap_rank")) {
                    result.append(String.format("🏆 Rank: #%d\n", marketData.get("market_cap_rank").asInt()));
                }

                if (marketData.has("total_volume") && marketData.get("total_volume").has("usd")) {
                    long volume = marketData.get("total_volume").get("usd").asLong();
                    result.append(String.format("📊 24h Volume: $%s\n", formatLargeNumber(volume)));
                }

                if (marketData.has("circulating_supply")) {
                    long supply = marketData.get("circulating_supply").asLong();
                    result.append(String.format("💫 Circulating Supply: %s\n", formatLargeNumber(supply)));
                }

                if (marketData.has("ath") && marketData.get("ath").has("usd")) {
                    BigDecimal ath = new BigDecimal(marketData.get("ath").get("usd").asText());
                    result.append(String.format("🚀 All-Time High: $%s\n", formatPrice(ath)));
                }

                if (marketData.has("atl") && marketData.get("atl").has("usd")) {
                    BigDecimal atl = new BigDecimal(marketData.get("atl").get("usd").asText());
                    result.append(String.format("📉 All-Time Low: $%s\n", formatPrice(atl)));
                }
            }

            // Description
            if (root.has("description") && root.get("description").has("en")) {
                String desc = root.get("description").get("en").asText();
                if (desc != null && !desc.isBlank()) {
                    // Strip HTML and limit length
                    desc = desc.replaceAll("<[^>]*>", "").trim();
                    if (desc.length() > 300) {
                        desc = desc.substring(0, 297) + "...";
                    }
                    result.append(String.format("\n📝 About:\n%s\n", desc));
                }
            }

            return result.toString();

        } catch (Exception e) {
            logger.error("Failed to get info for token: {}", tokenName, e);
            return "Error fetching token info: " + e.getMessage();
        }
    }

    /**
     * Get prices for multiple tokens at once.
     */
    public String getMultipleTokenPrices(String[] tokens) {
        try {
            StringBuilder coinIds = new StringBuilder();
            Map<String, String> originalNames = new HashMap<>();
            
            for (String token : tokens) {
                String upper = token.toUpperCase().trim();
                String coinGeckoId = TOKEN_ID_MAP.getOrDefault(upper, token.toLowerCase());
                originalNames.put(coinGeckoId, upper);
                if (coinIds.length() > 0) coinIds.append(",");
                coinIds.append(coinGeckoId);
            }

            String url = String.format("%s/simple/price?ids=%s&vs_currencies=usd&include_24hr_change=true",
                    COINGECKO_API_URL, coinIds);

            HttpHeaders headers = new HttpHeaders();
            headers.set("Accept", "application/json");
            HttpEntity<String> entity = new HttpEntity<>(headers);

            ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.GET, entity, String.class);
            JsonNode root = objectMapper.readTree(response.getBody());

            StringBuilder result = new StringBuilder();
            result.append("💰 Token Prices\n");
            result.append("═".repeat(50)).append("\n\n");

            root.fieldNames().forEachRemaining(coinId -> {
                JsonNode data = root.get(coinId);
                String displayName = originalNames.getOrDefault(coinId, coinId.toUpperCase());
                BigDecimal price = new BigDecimal(data.get("usd").asText());
                double change = data.has("usd_24h_change") ? data.get("usd_24h_change").asDouble() : 0;
                String emoji = change >= 0 ? "📈" : "📉";
                
                result.append(String.format("%-10s $%-15s %s %.2f%%\n", 
                        displayName, formatPrice(price), emoji, change));
            });

            return result.toString();

        } catch (Exception e) {
            logger.error("Failed to get multiple token prices", e);
            return "Error fetching prices: " + e.getMessage();
        }
    }

    /**
     * Convert SOL amount to USD value.
     */
    public String convertSolToUsd(BigDecimal solAmount) {
        try {
            String url = String.format("%s/simple/price?ids=solana&vs_currencies=usd", COINGECKO_API_URL);

            HttpHeaders headers = new HttpHeaders();
            headers.set("Accept", "application/json");
            HttpEntity<String> entity = new HttpEntity<>(headers);

            ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.GET, entity, String.class);
            JsonNode root = objectMapper.readTree(response.getBody());

            BigDecimal solPrice = new BigDecimal(root.get("solana").get("usd").asText());
            BigDecimal usdValue = solAmount.multiply(solPrice).setScale(2, RoundingMode.HALF_UP);

            return String.format("%s SOL = $%s USD (@ $%s/SOL)", 
                    solAmount.stripTrailingZeros().toPlainString(),
                    usdValue.toPlainString(),
                    formatPrice(solPrice));

        } catch (Exception e) {
            logger.error("Failed to convert SOL to USD", e);
            return "Error converting: " + e.getMessage();
        }
    }

    private String formatPrice(BigDecimal price) {
        if (price.compareTo(BigDecimal.ONE) >= 0) {
            return price.setScale(2, RoundingMode.HALF_UP).toPlainString();
        } else if (price.compareTo(new BigDecimal("0.01")) >= 0) {
            return price.setScale(4, RoundingMode.HALF_UP).toPlainString();
        } else {
            return price.setScale(8, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
        }
    }

    private String formatLargeNumber(long number) {
        if (number >= 1_000_000_000) {
            return String.format("%.2fB", number / 1_000_000_000.0);
        } else if (number >= 1_000_000) {
            return String.format("%.2fM", number / 1_000_000.0);
        } else if (number >= 1_000) {
            return String.format("%.2fK", number / 1_000.0);
        }
        return String.valueOf(number);
    }
}
