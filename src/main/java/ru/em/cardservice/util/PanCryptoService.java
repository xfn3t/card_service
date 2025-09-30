package ru.em.cardservice.util;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import javax.crypto.*;
import javax.crypto.spec.*;
import java.security.SecureRandom;
import java.util.Arrays;
import org.apache.commons.codec.digest.DigestUtils;

@Component
public class PanCryptoService {

	private final SecretKey key;

	public PanCryptoService(@Value("${app.encryption.master-key}") String master) {
		byte[] b = Arrays.copyOf(master.getBytes(), 32);
		this.key = new SecretKeySpec(b, "AES");
	}

	public byte[] encrypt(String pan) {
		try {

			Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
			byte[] iv = new byte[12];

			SecureRandom.getInstanceStrong().nextBytes(iv);
			GCMParameterSpec parameterSpec = new GCMParameterSpec(128, iv);
			cipher.init(Cipher.ENCRYPT_MODE, key, parameterSpec);

			byte[] cipherText = cipher.doFinal(pan.getBytes());
			byte[] output = new byte[iv.length + cipherText.length];

			System.arraycopy(iv, 0, output, 0, iv.length);
			System.arraycopy(cipherText, 0, output, iv.length, cipherText.length);

			return output;
		} catch (Exception exception) {
			throw new RuntimeException(exception);
		}
	}

	public String decrypt(byte[] stored) {
		try {
			Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");

			byte[] iv = Arrays.copyOfRange(stored, 0, 12);
			byte[] cipherText = Arrays.copyOfRange(stored, 12, stored.length);

			GCMParameterSpec parameterSpec = new GCMParameterSpec(128, iv);

			cipher.init(Cipher.DECRYPT_MODE, key, parameterSpec);

			byte[] plainText = cipher.doFinal(cipherText);
			return new String(plainText);
		} catch (Exception exception) {
			throw new RuntimeException(exception);
		}
	}

	public String hashPan(String pan) {
		return DigestUtils.sha256Hex(pan);
	}

	public String mask(String pan) {
		if (pan == null || pan.length() < 4) return "****";
		return "**** **** **** " + pan.substring(pan.length() - 4);
	}

	public boolean isValidLuhn(String pan) {
		String cleanedPan = pan.replaceAll("\\s+", "");
		if (!cleanedPan.matches("\\d+")) {
			return false;
		}

		int luhnSum = calculateLuhnSum(cleanedPan, false);
		return luhnSum % 10 == 0;
	}

	public String generateValidCardNumber(int length) {
		if (length < 12 || length > 19) {
			throw new IllegalArgumentException("The card number must be between 12 and 19 digits long.");
		}

		SecureRandom random = new SecureRandom();
		StringBuilder sb = new StringBuilder();

		for (int i = 0; i < length - 1; i++) {
			sb.append(random.nextInt(10));
		}

		String partialPan = sb.toString();
		int checkDigit = calculateCheckDigit(partialPan);
		sb.append(checkDigit);

		return sb.toString();
	}

	public String generateValidCardNumber() {
		return generateValidCardNumber(12);
	}


	private int calculateCheckDigit(String partialPan) {
		int luhnSum = calculateLuhnSum(partialPan + "0", true);
		return (10 - (luhnSum % 10)) % 10;
	}

	private int calculateLuhnSum(String digits, boolean isCalculationMode) {
		int sum = 0;
		boolean alternate = isCalculationMode;

		for (int i = digits.length() - 1; i >= 0; i--) {
			int digit = Character.getNumericValue(digits.charAt(i));

			if (alternate) {
				digit *= 2;
				if (digit > 9) {
					digit = digit - 9;
				}
			}

			sum += digit;
			alternate = !alternate;
		}

		return sum;
	}
}