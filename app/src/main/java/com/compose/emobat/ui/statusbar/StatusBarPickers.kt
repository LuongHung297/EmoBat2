package com.compose.emobat.ui.statusbar

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.compose.emobat.R
import com.compose.emobat.data.ShowMedia
import com.compose.emobat.data.StatusBarBackground
import com.compose.emobat.data.TrollFrame
import com.compose.emobat.ui.premium.ProLockDialog
import com.compose.emobat.ui.premium.rememberProLock
import com.compose.emobat.data.TrollPack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val PackColumns = 4
private const val BackgroundColumns = 3

/**
 * Danh sách nhân vật đầy đủ, mở từ "See More" ở khối EMOJI.
 *
 * Chọn xong là đóng luôn và trả id pack về màn Status Bar — không có nút xác nhận, vì bản
 * nháp bên kia vẫn chưa ghi xuống thật cho tới lúc bấm Apply.
 */
@Composable
fun EmojiPickerScreen(
    modifier: Modifier = Modifier,
    onOpenPro: () -> Unit = {},
    selected: String = "",
    onBack: () -> Unit = {},
    onPick: (String) -> Unit = {},
) {
    TrollPickerScreen(
        title = stringResource(R.string.status_section_emoji),
        kind = TrollFrame.Emoji,
        selected = selected,
        modifier = modifier,
        onBack = onBack,
        onPick = onPick,
        onOpenPro = onOpenPro,
    )
}

/** Danh sách icon pin đầy đủ, mở từ "See More" ở khối PIN. */
@Composable
fun PinPackPickerScreen(
    modifier: Modifier = Modifier,
    onOpenPro: () -> Unit = {},
    selectedId: String = "",
    onBack: () -> Unit = {},
    onPick: (String) -> Unit = {},
) {
    TrollPickerScreen(
        title = stringResource(R.string.status_section_pin),
        kind = TrollFrame.Battery,
        selected = selectedId,
        modifier = modifier,
        onBack = onBack,
        onPick = onPick,
        onOpenPro = onOpenPro,
    )
}

/**
 * Khối EMOJI và khối PIN chọn trên cùng bộ pack, chỉ khác bộ ảnh xem trước ([kind]) —
 * nên dùng chung 1 màn.
 */
@Composable
private fun TrollPickerScreen(
    title: String,
    kind: TrollFrame,
    selected: String,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    onPick: (String) -> Unit = {},
    onOpenPro: () -> Unit = {},
) {
    val packs = rememberTrollPacks()
    val lock = rememberProLock()

    PickerScaffold(title = title, onBack = onBack, modifier = modifier) {
        // Ô cuối = không dùng, luôn đứng cuối lưới.
        val cells: List<TrollPack?> = packs + listOf(null)
        gridRows(cells, PackColumns) { pack, cellModifier ->
            // Ô "tắt" (pack null) không khoá gì.
            val lockId = "pack:" + pack?.id.orEmpty()
            val locked = lock.state.locked(lockId, pack?.isPro == true)
            TrollCell(
                pack = pack,
                kind = kind,
                selected = pack?.id.orEmpty() == selected,
                locked = locked,
                onClick = {
                    if (locked) lock.state.request(lockId) else onPick(pack?.id.orEmpty())
                },
                modifier = cellModifier,
            )
        }
    }

    ProLockDialog(holder = lock, onOpenPremium = onOpenPro)
}

/**
 * Danh sách nền đầy đủ, mở từ "See More" ở khối INTERFACE.
 *
 * Ô "Custom" mở luôn photo picker ở đây; ảnh được chép vào bộ nhớ riêng rồi mới trả uri về,
 * vì uri của photo picker hết hiệu lực sau khi máy khởi động lại.
 */
@Composable
fun BackgroundPickerScreen(
    backgrounds: List<StatusBarBackground>,
    modifier: Modifier = Modifier,
    selectedId: String? = null,
    onBack: () -> Unit = {},
    onPick: (String) -> Unit = {},
    onPickImage: (String) -> Unit = {},
    onOpenPro: () -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lock = rememberProLock()

    val pickImage = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val local = withContext(Dispatchers.IO) {
                ShowMedia.importToLocal(
                    context = context,
                    source = uri,
                    prefix = "statusbg",
                    stamp = System.currentTimeMillis(),
                    dir = ShowMedia.STATUS_DIR,
                )
            } ?: return@launch
            onPickImage(local.toString())
        }
    }

    PickerScaffold(
        title = stringResource(R.string.status_background_theme),
        onBack = onBack,
        modifier = modifier,
    ) {
        val cells: List<StatusBarBackground?> = backgrounds + listOf(null)
        gridRows(cells, BackgroundColumns) { background, cellModifier ->
            if (background == null) {
                CustomCell(
                    label = stringResource(R.string.battery_custom),
                    selected = false,
                    onClick = {
                        pickImage.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                        )
                    },
                    modifier = cellModifier,
                )
            } else {
                val lockId = "statusbg:" + background.id
                val locked = lock.state.locked(lockId, background.isPro)
                BackgroundCell(
                    background = background,
                    selected = background.id == selectedId,
                    locked = locked,
                    onClick = {
                        if (locked) lock.state.request(lockId) else onPick(background.id)
                    },
                    modifier = cellModifier,
                )
            }
        }
    }

    ProLockDialog(holder = lock, onOpenPremium = onOpenPro)
}
