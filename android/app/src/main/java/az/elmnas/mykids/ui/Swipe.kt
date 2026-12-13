package az.elmnas.mykids.ui

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.abs

/** Быстрый бросок пальцем (пикселей в секунду) переключает, даже если протянули недалеко. */
private const val FLING_VELOCITY = 600f

/** Какую долю ширины протянуть, чтобы при отпускании открылась соседняя вкладка. */
private const val SWITCH_FRACTION = 0.2f

/**
 * Горизонтальный жест, который не отдаёт палец вертикальному списку.
 *
 * Пока палец не ушёл вбок дальше порога, смотрим события ПОСЛЕ вложенных элементов:
 * если их взял ряд, листающийся вбок (фильтры, таблица, заголовок месяца), или список начал
 * прокрутку вверх-вниз — жест не наш. Как только движение явно горизонтальное, дальнейшие
 * события перехватываются ДО вложенных элементов, и список уже не может забрать палец
 * на полпути (иначе на длинной Главной любой неровный свайп превращался в прокрутку).
 */
private suspend fun PointerInputScope.horizontalSwipe(
    onDrag: (dx: Float) -> Unit,
    onEnd: (velocityX: Float) -> Unit,
    onCancel: () -> Unit,
) {
    val slop = viewConfiguration.touchSlop
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        val tracker = VelocityTracker()
        tracker.addPosition(down.uptimeMillis, down.position)
        var total = Offset.Zero
        // 1. Решаем, чей жест: смотрим после вложенных элементов (проход Main)
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Main)
            val change = event.changes.firstOrNull { it.id == down.id } ?: return@awaitEachGesture
            if (change.changedToUpIgnoreConsumed() || change.isConsumed) return@awaitEachGesture
            total += change.positionChange()
            tracker.addPosition(change.uptimeMillis, change.position)
            if (abs(total.y) > slop && abs(total.y) >= abs(total.x)) return@awaitEachGesture // вертикаль — списку
            if (abs(total.x) > slop && abs(total.x) > abs(total.y)) {
                change.consume()
                onDrag(total.x)
                break
            }
        }
        // 2. Жест наш: забираем события раньше вложенных элементов (проход Initial)
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            val change = event.changes.firstOrNull { it.id == down.id }
            if (change == null) { onCancel(); return@awaitEachGesture }
            tracker.addPosition(change.uptimeMillis, change.position)
            if (change.changedToUpIgnoreConsumed()) {
                change.consume()
                onEnd(tracker.calculateVelocity().x)
                return@awaitEachGesture
            }
            val dx = change.positionChange().x
            change.consume()
            if (dx != 0f) onDrag(dx)
        }
    }
}

/**
 * Свайп между вкладками нижней панели. Экран едет за пальцем ([offset] — сдвиг в пикселях,
 * его применяет graphicsLayer снаружи). Отпустили дальше трети ширины или бросили быстро —
 * [onGo] с направлением (+1 следующая, −1 предыдущая), иначе экран возвращается на место.
 * Где [canGo] даёт false (крайняя вкладка), экран тянется туго и с щелчком возвращается.
 */
@Composable
fun Modifier.tabSwipe(
    enabled: Boolean,
    offset: MutableFloatState,
    canGo: (Int) -> Boolean,
    onGo: (Int) -> Unit,
): Modifier {
    val canGoNow by rememberUpdatedState(canGo)
    val onGoNow by rememberUpdatedState(onGo)
    val scope = rememberCoroutineScope()
    val view = LocalView.current
    if (!enabled) return this
    return this.pointerInput(Unit) {
        // Палец прошёл порог переключения — щелчок, чтобы было понятно: отпустишь — откроется
        var armed = false
        fun settle(to: Float, then: () -> Unit = {}) {
            scope.launch {
                animate(offset.floatValue, to, animationSpec = spring(stiffness = 600f)) { v, _ -> offset.floatValue = v }
                then()
            }
        }
        horizontalSwipe(
            onDrag = { dx ->
                val next = offset.floatValue + dx
                val dir = if (next < 0) 1 else -1
                // На краю тянется вчетверо туже — видно, что дальше вкладок нет
                val can = canGoNow(dir)
                offset.floatValue = if (can) next else offset.floatValue + dx / 4
                val past = can && abs(offset.floatValue) > size.width * SWITCH_FRACTION
                if (past && !armed) Haptics.tick(view)
                armed = past
            },
            onEnd = { v ->
                armed = false
                val width = size.width.toFloat().coerceAtLeast(1f)
                val x = offset.floatValue
                // Палец влево (x < 0) — следующая вкладка: протянули на 20% ширины или смахнули
                val dir = when {
                    x < -width * SWITCH_FRACTION || (v < -FLING_VELOCITY && x < 0) -> 1
                    x > width * SWITCH_FRACTION || (v > FLING_VELOCITY && x > 0) -> -1
                    else -> 0
                }
                when {
                    // Дальше ведёт вызывающий: новый экран въезжает вплотную к старому, без пустого промежутка
                    dir != 0 && canGoNow(dir) -> onGoNow(dir)
                    dir != 0 -> { Haptics.tick(view); settle(0f) } // упёрлись в край
                    else -> settle(0f)
                }
            },
            onCancel = { armed = false; settle(0f) },
        )
    }
}

/**
 * Свайп по полоске (заголовок месяца, года) или по экрану справки: влево — [onNext], вправо — [onPrev].
 * Жест забирается себе, поэтому вкладка при этом не переключается.
 */
@Composable
fun Modifier.stripSwipe(onPrev: () -> Unit, onNext: () -> Unit): Modifier {
    val prev by rememberUpdatedState(onPrev)
    val next by rememberUpdatedState(onNext)
    val view = LocalView.current
    return this.pointerInput(Unit) {
        val threshold = 48.dp.toPx()
        var total = 0f
        horizontalSwipe(
            onDrag = { dx -> total += dx },
            onEnd = {
                if (abs(total) >= threshold) {
                    Haptics.tick(view)
                    if (total < 0) next() else prev()
                }
                total = 0f
            },
            onCancel = { total = 0f },
        )
    }
}
