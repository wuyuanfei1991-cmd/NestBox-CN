package app.nestbox.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import app.nestbox.BuildConfig
import app.nestbox.settings.AppSettings
import app.nestbox.settings.NavButtons
import app.nestbox.settings.ScreenFit
import app.nestbox.ui.AppViewModel
import app.nestbox.ui.Routes
import app.nestbox.ui.components.BackBar
import app.nestbox.ui.components.CardRows
import app.nestbox.ui.components.InfoRow
import app.nestbox.ui.components.NbIcon
import app.nestbox.ui.components.NbIcons
import app.nestbox.ui.components.NbToggle
import app.nestbox.ui.components.SectionLabel
import app.nestbox.ui.components.SelectCard
import app.nestbox.ui.theme.Nb
import app.nestbox.ui.theme.mono
import app.nestbox.ui.theme.ui
import app.nestbox.host.HostInfo
import app.nestbox.vm.Catalog

/** One option in a choice dialog. */
private data class Option(val key: String, val label: String, val description: String)

private sealed interface Item {
    data class Switch(val icon: ImageVector, val title: String, val sub: String, val on: (AppSettings) -> Boolean, val flip: (AppSettings) -> AppSettings) : Item
    data class Choice(val icon: ImageVector, val title: String, val options: List<Option>, val selected: (AppSettings) -> String, val pick: (AppSettings, String) -> AppSettings) : Item
    data class Link(val icon: ImageVector, val title: String, val sub: String, val onClick: () -> Unit) : Item
    data class Info(val icon: ImageVector, val title: String, val sub: String) : Item
}

/**
 * App settings: Wayondroid's settings merged into the Nestbox design.
 * Kept from Wayondroid: keep screen on, on-screen buttons, screen fit, cutout, guest internet, GPU, technical info.
 * Mapped: Wayondroid's RAM and CPU sliders became the default preset, Shizuku became Xiaomi setup.
 */
@Composable
fun SettingsScreen(vm: AppViewModel, nav: NavHostController) {
    val s by vm.settings.collectAsStateWithLifecycle()
    var dialog by remember { mutableStateOf<Item.Choice?>(null) }

    val sections = listOf(
        "虚拟机默认设置" to listOf(
            Item.Choice(
                NbIcons.Balance, "默认性能档",
                Catalog.presets.map { Option(it.id, it.name, it.sub) }, { it.defaultPreset }, { a, k -> a.copy(defaultPreset = k) },
            ),
            Item.Switch(NbIcons.Screen, "保持屏幕常亮", "虚拟机在前台时不让手机休眠", { it.keepScreenOn }) { it.copy(keepScreenOn = !it.keepScreenOn) },
        ),
        "显示" to listOf(
            Item.Choice(
                NbIcons.Touch, "屏幕按键",
                NavButtons.entries.map { Option(it.name, it.label, it.description) }, { it.navButtons.name },
                { a, k -> a.copy(navButtons = NavButtons.valueOf(k)) },
            ),
            Item.Choice(
                NbIcons.Fullscreen, "屏幕适配",
                ScreenFit.entries.map { Option(it.name, it.label, it.description) }, { it.screenFit.name },
                { a, k -> a.copy(screenFit = ScreenFit.valueOf(k)) },
            ),
            Item.Switch(NbIcons.Phone, "避开摄像头挖孔", "让虚拟机画面显示在摄像头挖孔下方", { it.avoidCutout }) { it.copy(avoidCutout = !it.avoidCutout) },
        ),
        "引擎" to listOf(
            Item.Switch(
                NbIcons.Speed, "GPU 加速",
                "用手机 GPU 渲染虚拟机。这颗芯片上软件渲染会闪退，下次启动生效",
                { it.gpuAcceleration },
            ) { it.copy(gpuAcceleration = !it.gpuAcceleration) },
            Item.Switch(NbIcons.Internet, "虚拟机联网", "让虚拟机通过手机的网络上网（私有网络）", { it.guestInternet }) { it.copy(guestInternet = !it.guestInternet) },
            Item.Switch(
                NbIcons.Memory, "低内存模式",
                "Android Go 设置，减小应用堆内存、减少 Modern 虚拟机里的后台应用，下次启动生效",
                { it.lowMemory },
            ) { it.copy(lowMemory = !it.lowMemory) },
            Item.Switch(NbIcons.Bug, "保存启动日志", "虚拟机启动失败时把日志复制到 /sdcard/Nestbox/logs", { it.saveBootLogs }) { it.copy(saveBootLogs = !it.saveBootLogs) },
            Item.Switch(NbIcons.Terminal, "显示技术信息", "在虚拟机卡片上显示内核、ABI 和引擎信息", { it.technicalInfo }) { it.copy(technicalInfo = !it.technicalInfo) },
        ),
        "手机" to listOf(
            Item.Link(NbIcons.Tune, "小米设置", "自启动、电池、悬浮窗、进程限制") { nav.navigate(Routes.Setup) },
            Item.Info(NbIcons.Memory, vm.host.deviceName, "${vm.host.socName} · ${vm.host.gpu} · ${vm.host.ramGb} GB · ${vm.host.osVersion}"),
        ),
        "关于" to listOf(
            Item.Info(NbIcons.Info, "Nestbox", "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})"),
            Item.Info(
                NbIcons.Memory, "引擎",
                if (HostInfo.realEngines) "Wayondroid (GPL-3.0) · tawcroot (MIT)" else "演示引擎（这台设备不是 arm64）",
            ),
        ),
    )

    Column(
        Modifier.fillMaxSize().systemBarsPadding().verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        BackBar(title = "设置") { nav.popBackStack() }
        sections.forEach { (title, items) ->
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionLabel(title)
                CardRows(items) { item ->
                    when (item) {
                        is Item.Switch -> InfoRow(item.icon, item.title, item.sub, onClick = { vm.updateSettings(item.flip) }) {
                            NbToggle(item.on(s))
                        }
                        is Item.Choice -> InfoRow(item.icon, item.title, onClick = { dialog = item }) {
                            val sel = item.options.firstOrNull { it.key == item.selected(s) }
                            Text(sel?.label.orEmpty(), style = mono(Nb.T12, 400, Nb.Text2))
                        }
                        is Item.Link -> InfoRow(item.icon, item.title, item.sub, onClick = item.onClick)
                        is Item.Info -> InfoRow(item.icon, item.title, item.sub, titleWeight = 400)
                    }
                }
                if (title == "显示") {
                    Text(
                        "屏幕适配在虚拟机下次启动时生效。",
                        style = ui(Nb.T12, 400, Nb.Text3), modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }
            }
        }
    }

    dialog?.let { d ->
        Dialog(onDismissRequest = { dialog = null }) {
            Column(
                Modifier.widthIn(max = 420.dp).fillMaxWidth().clip(RoundedCornerShape(Nb.R24)).background(Nb.Bg).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(d.title, style = ui(Nb.T16, 600), modifier = Modifier.padding(start = 4.dp, bottom = 4.dp))
                d.options.forEach { o ->
                    val sel = o.key == d.selected(s)
                    SelectCard(sel, {
                        vm.updateSettings { d.pick(it, o.key) }
                        dialog = null
                    }) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(o.label, style = ui(Nb.T15, 500))
                            Text(o.description, style = ui(Nb.T12, 400, Nb.Text3).copy(lineHeight = Nb.T12 * 1.4))
                        }
                        if (sel) NbIcon(NbIcons.CheckCircle, 22.dp, Nb.Accent)
                    }
                }
            }
        }
    }
}
