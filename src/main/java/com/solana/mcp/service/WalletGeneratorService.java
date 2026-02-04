package com.solana.mcp.service;

import net.i2p.crypto.eddsa.EdDSAPrivateKey;
import net.i2p.crypto.eddsa.EdDSAPublicKey;
import net.i2p.crypto.eddsa.spec.EdDSANamedCurveTable;
import net.i2p.crypto.eddsa.spec.EdDSAParameterSpec;
import net.i2p.crypto.eddsa.spec.EdDSAPrivateKeySpec;
import net.i2p.crypto.eddsa.spec.EdDSAPublicKeySpec;
import org.bitcoinj.crypto.MnemonicCode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;

/**
 * Service for generating Solana wallet addresses with mnemonic phrases.
 * Uses BIP39 for mnemonic generation and Ed25519 for key derivation.
 */
@Service
public class WalletGeneratorService {

    private static final Logger logger = LoggerFactory.getLogger(WalletGeneratorService.class);
    private static final String ED25519_CURVE = "ed25519 seed";
    private static final EdDSAParameterSpec ED25519_SPEC = EdDSANamedCurveTable.getByName(EdDSANamedCurveTable.ED_25519);

    // Base58 alphabet used by Solana
    private static final char[] BASE58_ALPHABET = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz".toCharArray();

    /**
     * Generate a new Solana wallet with mnemonic phrase.
     *
     * @param wordCount Number of words in mnemonic (12 or 24)
     * @return Wallet information including address and mnemonic phrase
     */
    public String generateWallet(int wordCount) {
        try {
            // Validate word count
            if (wordCount != 12 && wordCount != 24) {
                return "Error: Word count must be 12 or 24. Using 12 words by default.";
            }

            // Generate entropy (128 bits for 12 words, 256 bits for 24 words)
            int entropyBits = (wordCount == 24) ? 256 : 128;
            byte[] entropy = new byte[entropyBits / 8];
            new SecureRandom().nextBytes(entropy);

            // Generate mnemonic from entropy
            List<String> mnemonicWords = MnemonicCode.INSTANCE.toMnemonic(entropy);
            String mnemonic = String.join(" ", mnemonicWords);

            // Derive seed from mnemonic (using empty passphrase like Phantom/Solflare)
            byte[] seed = MnemonicCode.toSeed(mnemonicWords, "");

            // Derive Solana keypair using BIP44 derivation path: m/44'/501'/0'/0'
            byte[] derivedKey = deriveSolanaKey(seed);

            // Create Ed25519 keypair
            EdDSAPrivateKeySpec privateKeySpec = new EdDSAPrivateKeySpec(derivedKey, ED25519_SPEC);
            EdDSAPrivateKey privateKey = new EdDSAPrivateKey(privateKeySpec);
            EdDSAPublicKeySpec publicKeySpec = new EdDSAPublicKeySpec(privateKey.getA(), ED25519_SPEC);
            EdDSAPublicKey publicKey = new EdDSAPublicKey(publicKeySpec);

            // Get public key bytes (Solana address)
            byte[] publicKeyBytes = publicKey.getAbyte();
            String address = encodeBase58(publicKeyBytes);

            // Get private key bytes for the secret key (Solana format: 64 bytes = 32 private + 32 public)
            byte[] privateKeyBytes = privateKey.getSeed();
            byte[] secretKey = new byte[64];
            System.arraycopy(privateKeyBytes, 0, secretKey, 0, 32);
            System.arraycopy(publicKeyBytes, 0, secretKey, 32, 32);

            return formatWalletResponse(address, mnemonic, secretKey, wordCount);

        } catch (Exception e) {
            logger.error("Failed to generate wallet", e);
            return "Error generating wallet: " + e.getMessage();
        }
    }

    /**
     * Derive Solana key from BIP39 seed using SLIP-0010/BIP44 derivation.
     * Path: m/44'/501'/0'/0'
     */
    private byte[] deriveSolanaKey(byte[] seed) throws Exception {
        // Master key derivation
        byte[] masterKey = hmacSha512(ED25519_CURVE.getBytes(), seed);
        byte[] key = Arrays.copyOfRange(masterKey, 0, 32);
        byte[] chainCode = Arrays.copyOfRange(masterKey, 32, 64);

        // BIP44 derivation path for Solana: m/44'/501'/0'/0'
        int[] path = {44 | 0x80000000, 501 | 0x80000000, 0 | 0x80000000, 0 | 0x80000000};

        for (int index : path) {
            byte[] data = new byte[37];
            data[0] = 0x00;
            System.arraycopy(key, 0, data, 1, 32);
            ByteBuffer buffer = ByteBuffer.allocate(4).order(ByteOrder.BIG_ENDIAN);
            buffer.putInt(index);
            System.arraycopy(buffer.array(), 0, data, 33, 4);

            byte[] derived = hmacSha512(chainCode, data);
            key = Arrays.copyOfRange(derived, 0, 32);
            chainCode = Arrays.copyOfRange(derived, 32, 64);
        }

        return key;
    }

    private byte[] hmacSha512(byte[] key, byte[] data) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA512");
        mac.init(new SecretKeySpec(key, "HmacSHA512"));
        return mac.doFinal(data);
    }

    /**
     * Encode bytes to Base58 (Solana address format).
     */
    private String encodeBase58(byte[] input) {
        if (input.length == 0) return "";

        // Count leading zeros
        int zeros = 0;
        while (zeros < input.length && input[zeros] == 0) {
            zeros++;
        }

        // Allocate enough space in big-endian base58 representation
        byte[] temp = Arrays.copyOf(input, input.length);
        char[] encoded = new char[temp.length * 2];
        int outputStart = encoded.length;

        for (int inputStart = zeros; inputStart < temp.length; ) {
            encoded[--outputStart] = BASE58_ALPHABET[divmod(temp, inputStart, 256, 58)];
            if (temp[inputStart] == 0) {
                inputStart++;
            }
        }

        // Preserve leading zeros as '1's
        while (outputStart < encoded.length && encoded[outputStart] == BASE58_ALPHABET[0]) {
            outputStart++;
        }
        while (--zeros >= 0) {
            encoded[--outputStart] = BASE58_ALPHABET[0];
        }

        return new String(encoded, outputStart, encoded.length - outputStart);
    }

    private byte divmod(byte[] number, int firstDigit, int base, int divisor) {
        int remainder = 0;
        for (int i = firstDigit; i < number.length; i++) {
            int digit = (int) number[i] & 0xFF;
            int temp = remainder * base + digit;
            number[i] = (byte) (temp / divisor);
            remainder = temp % divisor;
        }
        return (byte) remainder;
    }

    private String formatWalletResponse(String address, String mnemonic, byte[] secretKey, int wordCount) {
        String secretKeyBase58 = encodeBase58(secretKey);
        String secretKeyArray = formatSecretKeyArray(secretKey);

        return String.format("""
                🔐 NEW SOLANA WALLET CREATED
                ═══════════════════════════════════════════════════════════════
                
                📍 PUBLIC ADDRESS (Share this to receive funds):
                %s
                
                🔑 SECRET RECOVERY PHRASE (%d words):
                ═══════════════════════════════════════════════════════════════
                %s
                ═══════════════════════════════════════════════════════════════
                
                🔒 SECRET KEY (Base58 format - for advanced users):
                %s
                
                🔒 SECRET KEY (Array format - for programmatic use):
                %s
                
                ⚠️  CRITICAL SECURITY WARNINGS:
                ═══════════════════════════════════════════════════════════════
                1. NEVER share your recovery phrase or secret key with anyone!
                2. Store your recovery phrase offline in a secure location
                3. Anyone with your recovery phrase can access ALL your funds
                4. This phrase works with Phantom, Solflare, Backpack & other Solana wallets
                5. Write down your recovery phrase NOW - it cannot be recovered!
                
                💡 TO USE THIS WALLET:
                1. Open Phantom/Solflare/Backpack wallet
                2. Select "Import Wallet" or "Restore Wallet"
                3. Enter your %d-word recovery phrase
                4. Your wallet will be ready to use!
                
                🌐 EXPLORER LINK:
                https://solscan.io/account/%s
                """,
                address,
                wordCount,
                mnemonic,
                secretKeyBase58,
                secretKeyArray,
                wordCount,
                address);
    }

    private String formatSecretKeyArray(byte[] secretKey) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < secretKey.length; i++) {
            sb.append(secretKey[i] & 0xFF);
            if (i < secretKey.length - 1) {
                sb.append(",");
            }
        }
        sb.append("]");
        return sb.toString();
    }
}
