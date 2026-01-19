package com.example.bankcards.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.Field;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@ExtendWith(MockitoExtension.class)
class AesGcmEncryptionServiceTest {

    private static final String VALID_KEY_HEX = "00112233445566778899AABBCCDDEEFF";

    private AesGcmEncryptionService createServiceWithKey(String keyHex) {
        AesGcmEncryptionService service = new AesGcmEncryptionService();
        try {
            Field keyField = AesGcmEncryptionService.class.getDeclaredField("keyHex");
            keyField.setAccessible(true);
            keyField.set(service, keyHex);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
        return service;
    }

    @Test
    @DisplayName("encrypt/decrypt с валидным ключом: расшифровка даёт исходный текст")
    void encryptDecrypt_roundTrip() {
        AesGcmEncryptionService service = createServiceWithKey(VALID_KEY_HEX);
        String plain = "Тестовая строка 123!";

        String cipher = service.encrypt(plain);
        String decrypted = service.decrypt(cipher);

        assertThat(cipher).isNotBlank();
        assertThat(decrypted).isEqualTo(plain);
    }

    @Test
    @DisplayName("Два encrypt с одинаковым текстом дают разный шифр-текст (разный IV)")
    void encrypt_samePlaintextDifferentCiphertexts() {
        AesGcmEncryptionService service = createServiceWithKey(VALID_KEY_HEX);
        String plain = "same text";

        String cipher1 = service.encrypt(plain);
        String cipher2 = service.encrypt(plain);

        assertThat(cipher1).isNotEqualTo(cipher2);
        assertThat(service.decrypt(cipher1)).isEqualTo(plain);
        assertThat(service.decrypt(cipher2)).isEqualTo(plain);
    }

    @Test
    @DisplayName("decrypt с некорректной Base64-строкой -> IllegalStateException(Ошибка расшифровки)")
    void decrypt_invalidBase64_throwsIllegalState() {
        AesGcmEncryptionService service = createServiceWithKey(VALID_KEY_HEX);

        assertThatThrownBy(() -> service.decrypt("not-a-base64"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Ошибка расшифровки");
    }

    @Test
    @DisplayName("decrypt с испорченным шифртекстом -> IllegalStateException(Ошибка расшифровки)")
    void decrypt_corruptedCipher_throwsIllegalState() {
        AesGcmEncryptionService service = createServiceWithKey(VALID_KEY_HEX);
        String cipher = service.encrypt("secret");

        char[] chars = cipher.toCharArray();
        int i = chars.length / 2;
        chars[i] = chars[i] == 'A' ? 'B' : 'A';
        String corrupted = new String(chars);

        assertThatThrownBy(() -> service.decrypt(corrupted))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Ошибка расшифровки");
    }

    @Test
    @DisplayName("hexToBytes с нечётной длиной HEX-строки -> IllegalArgumentException(Некорректная длина HEX ключа)")
    void hexToBytes_invalidLength_throwsIllegalArgument() throws Exception {
        var method = AesGcmEncryptionService.class
                .getDeclaredMethod("hexToBytes", String.class);
        method.setAccessible(true);

        assertThatThrownBy(() -> method.invoke(null, "ABC"))
                .hasCauseInstanceOf(IllegalArgumentException.class)
                .hasRootCauseMessage("Некорректная длина HEX ключа");
    }
}