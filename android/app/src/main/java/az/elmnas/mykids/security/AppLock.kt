package az.elmnas.mykids.security

import az.elmnas.mykids.data.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

/** Результат ввода PIN на экране блокировки. */
sealed interface PinCheck {
    data object Ok : PinCheck
    data class Wrong(val attemptsBeforePause: Int) : PinCheck
    data class Blocked(val untilMillis: Long) : PinCheck
}

/**
 * Блокировка приложения (из MyWallet): закрыто при запуске и сразу при уходе в фон,
 * кроме открытия системного окна (выбор файла, фото, камера) — см. [allowExternalOnce].
 */
class AppLock(private val settings: Settings) {

    private val _locked = MutableStateFlow(settings.pinState().hash != null)
    val locked: StateFlow<Boolean> = _locked.asStateFlow()

    @Volatile private var externalAllowed = false

    fun allowExternalOnce() { externalAllowed = true }

    @Volatile private var stoppedAt = 0L
    @Volatile private var pendingDelayMs = -1L

    /** Уход в фон (как в MyWallet): задержка 0 — закрыть сразу, иначе — при возврате, если прошло столько секунд. */
    fun onAppStopped(now: Long = System.currentTimeMillis()) {
        if (externalAllowed) { externalAllowed = false; return }
        if (settings.pinState().hash == null) return
        val delaySec = settings.current.lockDelaySec
        if (delaySec <= 0) _locked.value = true
        else { stoppedAt = now; pendingDelayMs = delaySec * 1000L }
    }

    fun onAppStarted(now: Long = System.currentTimeMillis()) {
        externalAllowed = false
        if (pendingDelayMs >= 0 && now - stoppedAt >= pendingDelayMs) _locked.value = true
        pendingDelayMs = -1L
    }

    fun unlockedByBiometric() { _locked.value = false }

    fun pinLength(): Int = settings.pinState().length

    suspend fun check(pin: String, now: Long = System.currentTimeMillis()): PinCheck {
        val st = settings.pinState()
        val hash = st.hash ?: return PinCheck.Ok.also { _locked.value = false }
        if (st.blockedUntil > now) return PinCheck.Blocked(st.blockedUntil)
        val ok = withContext(Dispatchers.Default) { PinHasher.verify(pin, hash) }
        if (ok) {
            settings.pinOk()
            _locked.value = false
            return PinCheck.Ok
        }
        val fails = st.fails + 1
        val wait = PinHasher.backoffMillis(fails)
        settings.pinFailed(fails, if (wait > 0) now + wait else 0L)
        return if (wait > 0) PinCheck.Blocked(now + wait) else PinCheck.Wrong(5 - fails)
    }

    suspend fun setPin(pin: String) {
        val hash = withContext(Dispatchers.Default) { PinHasher.hash(pin) }
        settings.setPin(hash, pin.length)
        _locked.value = false
    }

    /** Смена или отключение PIN: сначала проверить текущий. */
    suspend fun verify(pin: String): Boolean {
        val hash = settings.pinState().hash ?: return true
        return withContext(Dispatchers.Default) { PinHasher.verify(pin, hash) }
    }

    fun disable() {
        settings.clearPin()
        _locked.value = false
    }
}
