package az.elmnas.mykids.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.Healing
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Vaccines
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import az.elmnas.mykids.R
import az.elmnas.mykids.data.Panels
import az.elmnas.mykids.data.TopButtons
import kotlinx.coroutines.launch

/** Вкладки нижней панели — страницы одного пролистываемого экрана (как в MyWallet). */
enum class Tab(val id: String, val title: Int, val icon: ImageVector) {
    HOME(Panels.HOME, R.string.tab_home, Icons.Filled.Home),
    GROWTH(Panels.GROWTH, R.string.tab_growth, Icons.AutoMirrored.Filled.ShowChart),
    VACCINES(Panels.VACCINES, R.string.tab_vaccines, Icons.Filled.Vaccines),
    MOMENTS(Panels.MOMENTS, R.string.tab_moments, Icons.Filled.PhotoLibrary);

    companion object {
        fun of(id: String): Tab = entries.firstOrNull { it.id == id } ?: HOME
    }
}

/** Экраны поверх вкладок. */
enum class Page {
    VISITS, ILLNESSES, SETTINGS, BACKUP, ACTIVITIES, ACTIVITY,
    /** Отчёт по расходам на занятия (из экрана занятий). */
    EXPENSES,
    /** Школа: расписание уроков, домашка, оценки (1.1.0). */
    SCHOOL,
    /** Вкладки, убранные из нижней панели, открываются отдельным экраном. */
    GROWTH, VACCINES, MOMENTS,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KidsRoot(vm: MainViewModel = viewModel()) {
    val ctx = LocalContext.current
    val children by vm.children.collectAsStateWithLifecycle()
    val child by vm.child.collectAsStateWithLifecycle()
    val settings by vm.settings.flow.collectAsStateWithLifecycle()
    var page by rememberSaveable { mutableStateOf<Page?>(null) }
    var activityId by rememberSaveable { mutableLongStateOf(0L) }
    var editor by remember { mutableStateOf<Editor?>(null) }
    var quickAdd by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    var itemMenu by remember { mutableStateOf<ItemMenu?>(null) }
    val snackbar = remember { SnackbarHostState() }
    val app = ctx.applicationContext as az.elmnas.mykids.KidsApp
    val incoming by app.incomingBackup.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    // Нижняя панель — из настроек (как в MyWallet): главная первая, выключенные вкладки — в «⋮»
    val tabs = Panels.visibleTabs(settings.tabs).map { Tab.of(it) }
    val hiddenTabs = Tab.entries.filter { it != Tab.HOME && it !in tabs }
    val pager = rememberPagerState { tabs.size }

    fun snack(text: String) { scope.launch { snackbar.currentSnackbarData?.dismiss(); snackbar.showSnackbar(text) } }
    fun go(t: Tab) {
        val i = tabs.indexOf(t)
        if (i >= 0) {
            page = null
            scope.launch { pager.animateScrollToPage(i) }
        } else {
            page = when (t) {
                Tab.GROWTH -> Page.GROWTH
                Tab.VACCINES -> Page.VACCINES
                else -> Page.MOMENTS
            }
        }
    }

    val list = children ?: return // ещё загружается

    // «Что нового» — один раз после обновления; при первой установке не показываем
    LaunchedEffect(list.isEmpty()) {
        if (list.isEmpty() && settings.seenRelease < Changelog.LATEST) vm.settings.markReleaseSeen(Changelog.LATEST)
    }
    if (list.isNotEmpty() && settings.seenRelease < Changelog.LATEST) {
        WhatsNewDialog { vm.settings.markReleaseSeen(Changelog.LATEST) }
    }

    // «Назад»: экран поверх → вкладки; любая вкладка, кроме первой, → Главная, а не выход
    BackHandler(enabled = page != null) { page = if (page == Page.ACTIVITY || page == Page.EXPENSES) Page.ACTIVITIES else null }
    BackHandler(enabled = page == null && pager.currentPage != 0) { scope.launch { pager.animateScrollToPage(0) } }

    val current = child
    val tab = tabs.getOrElse(pager.currentPage) { Tab.HOME }

    CompositionLocalProvider(LocalItemMenu provides { itemMenu = it }) {
        if (list.isEmpty() || current == null) {
            Box(Modifier.fillMaxSize()) {
                if (page == Page.SETTINGS || page == Page.BACKUP) {
                    SettingsScreen(list, { page = null }, { editor = it }, ::snack, if (page == Page.BACKUP) "backup" else "")
                } else {
                    Welcome(onAdd = { editor = Editor.ChildE(null) }, onRestore = { page = Page.BACKUP })
                }
                SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter))
            }
        } else {
            Scaffold(
                // Отступы от краёв уже даёт MainActivity
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = { SnackbarHost(snackbar) },
                topBar = {
                    if (page == null) {
                        TopAppBar(
                            windowInsets = WindowInsets(0, 0, 0, 0),
                            title = {
                                Column {
                                    Text(stringResource(tab.title))
                                    if (list.size > 1 && tab != Tab.HOME) {
                                        Text(current.name, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            },
                            actions = {
                                // Как в MyWallet: до трёх значков, «⋮» — только если кнопок больше
                                // или «Настройки» убраны из значков
                                val layout = TopButtons.layout(settings.topButtons)
                                fun run(id: String) {
                                    when (id) {
                                        TopButtons.VISITS -> page = Page.VISITS
                                        TopButtons.ILLNESSES -> page = Page.ILLNESSES
                                        TopButtons.ACTIVITIES -> page = Page.ACTIVITIES
                                        TopButtons.SCHOOL -> page = Page.SCHOOL
                                        TopButtons.PDF -> scope.launch { openReport(ctx, current) }
                                        TopButtons.BACKUP -> page = Page.BACKUP
                                        else -> page = Page.SETTINGS
                                    }
                                }
                                layout.icons.filter { it != TopButtons.SETTINGS }.forEach { id ->
                                    IconButton(onClick = { run(id) }) { Icon(topIcon(id), topLabel(id)) }
                                }
                                if (layout.menu.isNotEmpty() || hiddenTabs.isNotEmpty()) {
                                    Box {
                                        IconButton(onClick = { menuOpen = true }) { Icon(Icons.Filled.MoreVert, stringResource(R.string.more)) }
                                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                            hiddenTabs.forEach { t ->
                                                MenuItem(t.icon, stringResource(t.title)) { menuOpen = false; go(t) }
                                            }
                                            layout.menu.forEach { id ->
                                                MenuItem(topIcon(id), topLabel(id)) { menuOpen = false; run(id) }
                                            }
                                        }
                                    }
                                }
                                // «Настройки» всегда самые правые
                                IconButton(onClick = { run(TopButtons.SETTINGS) }) {
                                    Icon(topIcon(TopButtons.SETTINGS), topLabel(TopButtons.SETTINGS))
                                }
                            },
                        )
                    }
                },
                bottomBar = {
                    if (page == null) {
                        NavigationBar {
                            tabs.forEach { t ->
                                NavigationBarItem(
                                    selected = tab == t,
                                    onClick = { go(t) },
                                    icon = { Icon(t.icon, null) },
                                    label = { Text(stringResource(t.title), maxLines = 1) },
                                )
                            }
                        }
                    }
                },
                floatingActionButton = {
                    if (page == null) {
                        FloatingActionButton(onClick = {
                            when (tab) {
                                Tab.HOME -> quickAdd = true
                                Tab.GROWTH -> editor = Editor.MeasurementE(null)
                                Tab.VACCINES -> editor = Editor.VaccineE(null)
                                Tab.MOMENTS -> editor = Editor.MomentE(null)
                            }
                        }) { Icon(Icons.Filled.Add, stringResource(R.string.add)) }
                    }
                },
            ) { padding ->
                Box(Modifier.fillMaxSize().padding(if (page == null) padding else PaddingValues())) {
                    val fade = tween<Float>(300)
                    AnimatedContent(page, transitionSpec = { fadeIn(fade) togetherWith fadeOut(fade) }, label = "page") { p ->
                        when (p) {
                            Page.VISITS -> VisitsScreen(vm, current, { page = null }) { editor = it }
                            Page.ILLNESSES -> IllnessesScreen(vm, current, { page = null }) { editor = it }
                            Page.ACTIVITIES -> ActivitiesScreen(vm, current, { page = null }, { activityId = it.id; page = Page.ACTIVITY }, { page = Page.EXPENSES }) { editor = it }
                            Page.EXPENSES -> ExpensesScreen(vm, list, { page = Page.ACTIVITIES }) { editor = it }
                            Page.SCHOOL -> SchoolScreen(vm, current, { page = null }) { editor = it }
                            Page.ACTIVITY -> ActivityScreen(vm, activityId, { page = Page.ACTIVITIES }) { editor = it }
                            Page.GROWTH -> TabOverlay(Tab.GROWTH, { page = null }, { editor = Editor.MeasurementE(null) }) {
                                GrowthScreen(vm, current) { editor = it }
                            }
                            Page.VACCINES -> TabOverlay(Tab.VACCINES, { page = null }, { editor = Editor.VaccineE(null) }) {
                                VaccinesScreen(vm, current) { editor = it }
                            }
                            Page.MOMENTS -> TabOverlay(Tab.MOMENTS, { page = null }, { editor = Editor.MomentE(null) }) {
                                MomentsScreen(vm, current) { editor = it }
                            }
                            Page.SETTINGS, Page.BACKUP ->
                                SettingsScreen(list, { page = null }, { editor = it }, ::snack, if (p == Page.BACKUP) "backup" else "")
                            null -> HorizontalPager(
                                state = pager,
                                modifier = Modifier.fillMaxSize(),
                                // Соседние вкладки готовы заранее — при свайпе ничего не догружается
                                beyondViewportPageCount = 1,
                                // Перелистывается уже с пятой части экрана или быстрым смахиванием
                                flingBehavior = PagerDefaults.flingBehavior(state = pager, snapPositionalThreshold = 0.2f),
                            ) { i ->
                                when (tabs.getOrElse(i) { Tab.HOME }) {
                                    Tab.HOME -> HomeScreen(vm, list, current, { editor = it }, ::go) { page = it }
                                    Tab.GROWTH -> GrowthScreen(vm, current) { editor = it }
                                    Tab.VACCINES -> VaccinesScreen(vm, current) { editor = it }
                                    Tab.MOMENTS -> MomentsScreen(vm, current) { editor = it }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (quickAdd) {
        AlertDialog(
            onDismissRequest = { quickAdd = false },
            title = { Text(stringResource(R.string.add)) },
            text = {
                Column {
                    listOf(
                        Triple(R.string.qa_measurement, Icons.AutoMirrored.Filled.ShowChart, Editor.MeasurementE(null)),
                        Triple(R.string.qa_vaccine, Icons.Filled.Vaccines, Editor.VaccineE(null)),
                        Triple(R.string.qa_visit, Icons.Filled.LocalHospital, Editor.VisitE(null)),
                        Triple(R.string.qa_illness, Icons.Filled.Healing, Editor.IllnessE(null)),
                        Triple(R.string.qa_activity, Icons.Filled.School, Editor.ActivityE(null)),
                        Triple(R.string.qa_homework, Icons.AutoMirrored.Filled.MenuBook, Editor.HomeworkE(null)),
                        Triple(R.string.qa_grade, Icons.AutoMirrored.Filled.MenuBook, Editor.GradeE(null)),
                        Triple(R.string.qa_moment, Icons.Filled.PhotoLibrary, Editor.MomentE(null)),
                    ).forEach { (res, icon, e) ->
                        androidx.compose.material3.ListItem(
                            colors = clear(),
                            modifier = Modifier.clickable { quickAdd = false; editor = e },
                            leadingContent = { Icon(icon, null, tint = MaterialTheme.colorScheme.primary) },
                            headlineContent = { Text(stringResource(res)) },
                        )
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { quickAdd = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }

    // Бэкап, открытый из WhatsApp и т.п.: спросить и восстановить
    incoming?.let { uri ->
        ConfirmDialog(
            text = stringResource(R.string.backup_restore_confirm),
            confirm = stringResource(R.string.backup_restore),
            onConfirm = {
                app.incomingBackup.value = null
                scope.launch {
                    val r = runCatching {
                        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { az.elmnas.mykids.backup.Backup.restore(ctx, uri) }
                    }
                    snack(restoreMessage(ctx, r))
                }
            },
            onDismiss = { app.incomingBackup.value = null },
        )
    }

    itemMenu?.let { m ->
        ItemMenuDialog(
            m,
            onDismiss = { itemMenu = null },
            onEdit = { editor = it },
            onDelete = { vm.delete(it); snack(ctx.getString(R.string.deleted)) },
        )
    }

    // Форма — экран поверх приложения с плавным появлением (как «Новая операция» в MyWallet)
    AnimatedContent(
        editor,
        transitionSpec = { fadeIn(tween(300)) togetherWith fadeOut(tween(300)) },
        label = "editor",
    ) { e ->
        if (e != null) EditorHost(e, current, vm) { editor = null }
    }
}

fun topIcon(id: String): ImageVector = when (id) {
    TopButtons.VISITS -> Icons.Filled.LocalHospital
    TopButtons.ILLNESSES -> Icons.Filled.Healing
    TopButtons.ACTIVITIES -> Icons.Filled.School
    TopButtons.SCHOOL -> Icons.AutoMirrored.Filled.MenuBook
    TopButtons.PDF -> Icons.Filled.PictureAsPdf
    TopButtons.BACKUP -> Icons.Filled.Backup
    else -> Icons.Filled.Settings
}

@Composable
fun topLabel(id: String): String = stringResource(
    when (id) {
        TopButtons.VISITS -> R.string.tile_doctors
        TopButtons.ILLNESSES -> R.string.tile_illness
        TopButtons.ACTIVITIES -> R.string.tile_activities
        TopButtons.SCHOOL -> R.string.school_title
        TopButtons.PDF -> R.string.pdf_button
        TopButtons.BACKUP -> R.string.set_backup
        else -> R.string.settings
    },
)

@Composable
private fun MenuItem(icon: ImageVector, text: String, onClick: () -> Unit) {
    DropdownMenuItem(text = { Text(text) }, leadingIcon = { Icon(icon, null) }, onClick = onClick)
}

@Composable
private fun Welcome(onAdd: () -> Unit, onRestore: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    ) {
        Icon(Icons.Filled.ChildCare, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(64.dp))
        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(stringResource(R.string.welcome_text), textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        Button(
            onClick = onAdd,
            colors = ButtonDefaults.buttonColors(containerColor = Lavender, contentColor = Color(0xFF101418)),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) { Text(stringResource(R.string.child_add)) }
        TextButton(onClick = onRestore) { Text(stringResource(R.string.welcome_restore)) }
    }
}

/** Вкладка, убранная из нижней панели: тот же экран, но поверх, со стрелкой «назад» и кнопкой «+». */
@Composable
private fun TabOverlay(t: Tab, onBack: () -> Unit, onAdd: () -> Unit, content: @Composable () -> Unit) {
    OverlayScreen(stringResource(t.title), onBack, floating = { AddFab(onAdd) }) { pad ->
        Box(Modifier.fillMaxSize().padding(pad)) { content() }
    }
}
