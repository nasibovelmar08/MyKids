package az.elmnas.mykids.security

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Хранение PIN: PBKDF2-HMAC-SHA256 с солью, формат «v1:итерации:соль:хеш» (Base64).
 * Сам PIN нигде не сохраняется.
 */
object PinHasher {
    const val MIN_LENGTH = 4
    const val MAX_LENGTH = 6
    private const val ITERATIONS = 120_000
    private const val KEY_BITS = 256

    fun isValidPin(pin: String): Boolean = pin.length in MIN_LENGTH..MAX_LENGTH && pin.all { it in '0'..'9' }

    fun hash(pin: String, iterations: Int = ITERATIONS): String {
        require(isValidPin(pin)) { "PIN — от $MIN_LENGTH до $MAX_LENGTH цифр" }
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val b64 = Base64.getEncoder()
        return "v1:$iterations:${b64.encodeToString(salt)}:${b64.encodeToString(derive(pin, salt, iterations))}"
    }

    fun verify(pin: String, stored: String): Boolean {
        val parts = stored.split(":")
        if (parts.size != 4 || parts[0] != "v1") return false
        val iterations = parts[1].toIntOrNull()?.takeIf { it in 1..10_000_000 } ?: return false
        val dec = Base64.getDecoder()
        val salt = runCatching { dec.decode(parts[2]) }.getOrNull() ?: return false
        val expected = runCatching { dec.decode(parts[3]) }.getOrNull() ?: return false
        if (!isValidPin(pin)) return false
        return MessageDigest.isEqual(derive(pin, salt, iterations), expected)
    }

    /**
     * Пауза после неверных попыток: первые 4 — без паузы, затем 30 с, 1, 2, 4… минут, не больше часа.
     * Возвращает миллисекунды ожидания после [fails] неудач подряд.
     */
    fun backoffMillis(fails: Int): Long {
        if (fails < 5) return 0
        val step = (fails - 5).coerceAtMost(7)
        return (30_000L shl step).coerceAtMost(3_600_000L)
    }

    private fun derive(pin: String, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, iterations, KEY_BITS)
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }
}
