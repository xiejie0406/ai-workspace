package com.ruoyi.mixun.chat.utils.jiguangpushdemo;

import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;
import java.util.Base64;

public class AESDecryption {

    // Assuming key is provided as a string
    private static final String key = "mixun888mixun888"; // replace with your key

    public static String aesDecrypt(String ciphertext) throws Exception {
        // Decode the base64 encoded ciphertext
        byte[] decodedCiphertext = Base64.getDecoder().decode(ciphertext);
        
        // Create a key spec from the key string
        SecretKeySpec keySpec = new SecretKeySpec(key.getBytes("UTF-8"), "AES");

        // Create a cipher instance
        Cipher cipher = Cipher.getInstance("AES/ECB/PKCS5Padding");

        // Initialize the cipher in decrypt mode
        cipher.init(Cipher.DECRYPT_MODE, keySpec);

        // Decrypt the ciphertext
        byte[] decryptedBytes = cipher.doFinal(decodedCiphertext);

        // Convert the decrypted bytes to a string
        return new String(decryptedBytes, "UTF-8");
    }

    public static void main(String[] args) {
        try {
            String encryptedText = "vJk/g401JMU7dSv1rD/YBA=="; // replace with your encrypted text
            String decryptedText = aesDecrypt(encryptedText);
            System.out.println("Decrypted Text: " + decryptedText);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
