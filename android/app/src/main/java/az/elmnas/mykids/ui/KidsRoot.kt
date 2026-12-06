package az.elmnas.mykids.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Vaccines
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import az.elmnas.mykids.R

enum class Tab { HOME, GROWTH, VACCINES, MOMENTS }
enum class Page { VISITS, ILLNESSES, SETTINGS }

@Composable
fun KidsRoot(vm: MainViewModel = viewModel()) {
    val children by vm.children.collectAsStateWithLifecycle()
    val child by vm.child.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableStateOf(Tab.HOME) }
    var page by rememberSaveable { mutableStateOf<Page?>(null) }
    var editor by remember { mutableStateOf<Editor?>(null) }
    var quickAdd by remember { mutableStateOf(false) }

    val list = children ?: return // ещё загружается

    BackHandler(enabled = page != null) { page = null }
    BackHandler(enabled = page == null && tab != Tab.HOME) { tab = Tab.HOME }

    val current = child
    if (list.isEmpty() || current == null) {
        if (page == Page.SETTINGS) SettingsScreen { page = null }
        else Welcome(onAdd = { editor = Editor.ChildE(null) }, onSettings = { page = Page.SETTINGS })
    } else {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (page == null) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainer) {
                        NavItem(tab == Tab.HOME, Icons.Filled.Home, stringResource(R.string.tab_home)) { tab = Tab.HOME }
                        NavItem(tab == Tab.GROWTH, Icons.AutoMirrored.Filled.ShowChart, stringResource(R.string.tab_growth)) { tab = Tab.GROWTH }
                        NavItem(tab == Tab.VACCINES, Icons.Filled.Vaccines, stringResource(R.string.tab_vaccines)) { tab = Tab.VACCINES }
                        NavItem(tab == Tab.MOMENTS, Icons.Filled.PhotoLibrary, stringResource(R.string.tab_moments)) { tab = Tab.MOMENTS }
                    }
                }
            },
            floatingActionButton = {
                if (page != Page.SETTINGS) {
                    FloatingActionButton(
                        onClick = {
                            when (page) {
                                Page.VISITS -> editor = Editor.VisitE(null)
                                Page.ILLNESSES -> editor = Editor.IllnessE(null)
                                else -> when (tab) {
                                    Tab.HOME -> quickAdd = true
                                    Tab.GROWTH -> editor = Editor.MeasurementE(null)
                                    Tab.VACCINES -> editor = Editor.VaccineE(null)
                                    Tab.MOMENTS -> editor = Editor.MomentE(null)
                                }
                            }
                        },
                        containerColor = BrandBlue,
                        contentColor = Color.White,
                        shape = RoundedCornerShape(18.dp),
                    ) { Icon(Icons.Filled.Add, stringResource(R.string.add)) }
                }
            },
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding)) {
                when (page) {
                    Page.VISITS -> VisitsScreen(vm, current, { page = null }) { editor = it }
                    Page.ILLNESSES -> IllnessesScreen(vm, current, { page = null }) { editor = it }
                    Page.SETTINGS -> SettingsScreen { page = null }
                    null -> when (tab) {
                        Tab.HOME -> HomeScreen(vm, list, current, { editor = it }, { tab = it }, { page = it })
                        Tab.GROWTH -> GrowthScreen(vm, current) { editor = it }
                        Tab.VACCINES -> VaccinesScreen(vm, current) { editor = it }
                        Tab.MOMENTS -> MomentsScreen(vm, current) { editor = it }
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
                        R.string.qa_measurement to Editor.MeasurementE(null),
                        R.string.qa_vaccine to Editor.VaccineE(null),
                        R.string.qa_visit to Editor.VisitE(null),
                        R.string.qa_illness to Editor.IllnessE(null),
                        R.string.qa_moment to Editor.MomentE(null),
                    ).forEach { (res, e) ->
                        TextButton(onClick = { quickAdd = false; editor = e }, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(res), modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { quickAdd = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }

    editor?.let { e -> EditorHost(e, current, vm) { editor = null } }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.NavItem(
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    NavigationBarItem(selected = selected, onClick = onClick, icon = { Icon(icon, null) }, label = { Text(label) })
}

@Composable
private fun Welcome(onAdd: () -> Unit, onSettings: () -> Unit) {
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
        TextButton(onClick = onSettings) { Text(stringResource(R.string.welcome_restore)) }
    }
}
