package az.elmnas.mykids.ui

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View

/**
 * Лёгкая вибрация через систему: если в телефоне отключена вибрация касаний, её не будет.
 * Разрешение VIBRATE не нужно — это обычная обратная связь интерфейса.
 */
object Haptics {
    /** Действие выполнено (сохранение операции). */
    fun confirm(view: View) {
        view.performHapticFeedback(
            if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.VIRTUAL_KEY,
        )
    }

    /** Короткий щелчок: переключение, упор в край. */
    fun tick(view: View) {
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }
}
