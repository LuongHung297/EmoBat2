package com.compose.emobat.ui.diy

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.compose.emobat.Helper.neoBox
import com.compose.emobat.Helper.rememberSampledPainter
import com.compose.emobat.R
import android.media.MediaPlayer
import android.widget.Toast
import com.compose.emobat.data.ChargingSound
import com.compose.emobat.data.ChargingShowConfig
import com.compose.emobat.data.MAX_SOUND_PICK_MS
import com.compose.emobat.data.SOUND_PLAY_LIMIT_MS
import com.compose.emobat.data.audioDurationMs
import com.compose.emobat.data.DiyBackground
import com.compose.emobat.data.DiyCatalog
import com.compose.emobat.data.DiyEffect
import com.compose.emobat.data.EffectPlacement
import com.compose.emobat.data.EmojiCatalog
import com.compose.emobat.data.EmojiIcon
import com.compose.emobat.data.DiySound
import com.compose.emobat.data.OverlayPreferences
import com.compose.emobat.data.ShowLibrary
import com.compose.emobat.data.ShowMedia
import com.compose.emobat.ui.charging.ChargingEffect
import com.compose.emobat.ui.charging.ShowBackground
import com.compose.emobat.ui.components.BackIcon
import com.compose.emobat.ui.ads.DiyBannerAd
import com.compose.emobat.ui.components.PhonePreview
import com.compose.emobat.ui.components.UserMedia
import com.compose.emobat.ui.components.SaveCreationDialog
import com.compose.emobat.ui.components.dashedBorder
import com.compose.emobat.ui.components.noRippleClick
import com.compose.emobat.ui.components.rememberAssetImage
import com.compose.emobat.ui.home.toBackgroundBrush
import com.compose.emobat.ui.premium.ProLockBadge
import com.compose.emobat.ui.premium.ProLockDialog
import com.compose.emobat.ui.premium.ProLockState
import com.compose.emobat.ui.premium.rememberProLock
import com.compose.emobat.ui.theme.AccentGreen
import com.compose.emobat.ui.theme.ChipYellow
import com.compose.emobat.ui.theme.EmoBatTheme
import com.compose.emobat.ui.theme.Ink
import com.compose.emobat.ui.theme.SurfaceCream
import com.compose.emobat.ui.theme.ToggleGreen
import com.compose.emobat.ui.theme.TrackGrey
import androidx.core.net.toUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val MIME_GIF = "image/gif"
private const val MIME_AUDIO = "audio/*"
private const val SoundMyAudio = ChargingShowConfig.SOUND_MY_AUDIO

/** Ô "tắt emoji" — khớp id trong assets/diy_catalog.json, giống "none" bên effect. */
private const val EmojiNone = "none"
private const val DefaultShowName = "My show"

// Id preset chữ, khớp với assets/diy_catalog.json.
private const val TextShowPercent = ChargingShowConfig.TEXT_PERCENT
private const val TextTimeToFull = ChargingShowConfig.TEXT_TIME_TO_FULL
private const val TextCustomLine = ChargingShowConfig.TEXT_CUSTOM_LINE
private const val TextClock = ChargingShowConfig.TEXT_CLOCK

private val ScreenPadding = 16.dp
private val MintSelected = Color(0xFFD9F7E6)
private val CanvasGrey = Color(0xFFF1F1F4)

/** 5 tool ở dock dưới. Icon effect tên `id_tool_effect` — sai tiền tố từ file gốc. */
enum class DiyTool(
    @StringRes val label: Int,
    @DrawableRes val icon: Int,
) {
    Background(R.string.diy_tab_background, R.drawable.ic_tool_bg),
    Effect(R.string.diy_tab_effect, R.drawable.id_tool_effect),
    Emoji(R.string.diy_tab_emoji, R.drawable.ic_tool_emoji),
    Text(R.string.diy_tab_text, R.drawable.ic_tool_text),
    Sound(R.string.diy_tab_sound, R.drawable.ic_tool_sound),
}

/** Cấu hình show đang dựng. */
data class DiyDraft(
    val name: String,
    val backgroundId: String,
    val effectId: String,
    val emojiId: String,
    /** Các dòng chữ đang bật; không có trong list = ẩn khỏi màn. */
    val textPresetIds: List<String>,
    val soundId: String,
    val customLine: String = "",
    /** File nhạc người dùng chọn, chỉ có khi soundId = "my_audio". */
    val soundUri: String? = null,
    /** Ảnh/GIF từ máy; khác null thì đè lên preset tương ứng. */
    val backgroundUri: String? = null,
    val emojiUri: String? = null,
    /**
     * Ảnh giữa màn của style dựng sẵn (tên drawable). DIY không tạo ra được thứ này,
     * chỉ giữ lại khi mở 1 show có sẵn ra sửa — chọn emoji khác là mất.
     */
    val centerResName: String? = null,
)

/**
 * Draft (toàn id) -> config chạy được (màu thật, ký tự thật) để lưu xuống prefs.
 * Đổi id trong catalog sau này cũng không làm hỏng show đã apply.
 */
fun DiyDraft.toChargingShowConfig(catalog: DiyCatalog): ChargingShowConfig {
    val background = catalog.backgrounds.firstOrNull { it.id == backgroundId }
        ?: catalog.backgrounds.firstOrNull()
    val emoji = catalog.emojis.firstOrNull { it.id == emojiId }
    val effect = catalog.effects.firstOrNull { it.id == effectId }
    val sound = catalog.sounds.firstOrNull { it.id == soundId }

    return ChargingShowConfig(
        name = name.ifBlank { DefaultShowName },
        backgroundColors = (background?.colors ?: listOf(Color.Black)).map { it.toArgb() },
        backgroundUri = backgroundUri,
        backgroundAsset = background?.asset,
        effectId = effectId,
        effectAsset = effect?.asset,
        effectPlacement = effect?.placement ?: EffectPlacement.Full,
        // "none" là ô tắt: chỉ có trên tile, không đưa vào show.
        centerAsset = if (emojiId == EmojiNone) null else emoji?.asset,
        emojiUri = emojiUri,
        // Ảnh style chỉ còn giá trị khi chưa có emoji/ảnh nào thế chỗ nó.
        centerResName = centerResName.takeIf { emojiUri == null && emojiId == EmojiNone },
        textPresetIds = textPresetIds,
        customLine = customLine,
        soundId = soundId,
        soundAsset = sound?.asset,
        soundUri = soundUri,
    )
}

/**
 * Chiều ngược lại: show đã lưu -> draft để mở ra sửa tiếp.
 *
 * Config giữ giá trị đã "nướng" (màu, đường dẫn asset) chứ không giữ id catalog, nên phải
 * dò ngược: nền theo asset rồi tới màu, icon theo tên file. Không khớp cái nào thì rơi về
 * lựa chọn đầu tiên — thà lệch 1 ô còn hơn mở ra màn trắng.
 */
fun ChargingShowConfig.toDiyDraft(catalog: DiyCatalog): DiyDraft {
    val background = catalog.backgrounds.firstOrNull { candidate ->
        if (backgroundAsset != null) {
            candidate.asset == backgroundAsset
        } else {
            candidate.asset == null && candidate.colors.map { it.toArgb() } == backgroundColors
        }
    } ?: catalog.backgrounds.first()

    // Show cũ lưu bằng ký tự emoji: bộ icon không có ký tự nào nên coi như tắt.
    val emojiId = catalog.emojis.firstOrNull { it.asset == centerAsset }?.id ?: EmojiNone

    return DiyDraft(
        name = name,
        backgroundId = background.id,
        effectId = catalog.effects.firstOrNull { it.id == effectId }?.id
            ?: catalog.effects.first().id,
        emojiId = emojiId,
        textPresetIds = textPresetIds,
        soundId = catalog.sounds.firstOrNull { it.id == soundId }?.id
            ?: catalog.sounds.first().id,
        customLine = customLine,
        soundUri = soundUri,
        backgroundUri = backgroundUri,
        emojiUri = emojiUri,
        centerResName = centerResName,
    )
}

/** Bản đọc catalog thật từ assets; cũng là chỗ ghi show xuống prefs khi bấm Save. */
@Composable
fun DiyStudioRoute(
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    onApplyRequested: () -> Unit = {},
    /** Mở màn bán gói Pro — từ hộp thoại mở khoá và từ ghi chú trong hộp thoại lưu. */
    onOpenPro: () -> Unit = {},
    /** Show mở ra sửa tiếp; null = dựng mới từ đầu. */
    initial: ChargingShowConfig? = null,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val catalog by produceState(initialValue = DiyCatalog.Fallback, context) {
        value = withContext(Dispatchers.IO) { DiyCatalog.load(context) }
    }

    DiyStudioScreen(
        catalog = catalog,
        modifier = modifier,
        initial = initial,
        onBack = onBack,
        onOpenPro = onOpenPro,
        onSave = { draft ->
            scope.launch {
                val stamp = System.currentTimeMillis()
                val config = withContext(Dispatchers.IO) {
                    val saved = draft.persist(context, catalog, stamp)
                    // Apply cũng vào thư viện: không thì sửa xong là mất bản cũ.
                    ShowLibrary.save(context, saved, stamp)
                    OverlayPreferences.get(context).activeShow = saved
                    ShowMedia.pruneOrphans(context)
                    saved
                }
                // Lưu trước, xin quyền sau: qua được cổng quyền là bật được ngay.
                onApplyRequested()
            }
        },
        onSaveToLibrary = { draft ->
            scope.launch {
                withContext(Dispatchers.IO) {
                    val stamp = System.currentTimeMillis()
                    ShowLibrary.save(context, draft.persist(context, catalog, stamp), stamp)
                    ShowMedia.pruneOrphans(context)
                }
                onBack()
            }
        },
    )
}

/** Chép ảnh/GIF vào bộ nhớ app rồi dựng config. Gọi ngoài main thread (đụng file). */
private fun DiyDraft.persist(
    context: Context,
    catalog: DiyCatalog,
    stamp: Long,
): ChargingShowConfig {
    val localBackground = backgroundUri
        ?.let { ShowMedia.importToLocal(context, it.toUri(), "bg", stamp)?.toString() }
    val localEmoji = emojiUri
        ?.let { ShowMedia.importToLocal(context, it.toUri(), "emoji", stamp)?.toString() }
    // Nhạc cũng chép vào app: giữ nguyên uri gốc thì user xoá file là mất tiếng,
    // im lặng không báo. Clip đã bị chặn 10 giây nên file rất nhẹ.
    val localSound = soundUri
        ?.let { ShowMedia.importToLocal(context, it.toUri(), "sound", stamp)?.toString() }

    return copy(
        backgroundUri = localBackground ?: backgroundUri,
        emojiUri = localEmoji ?: emojiUri,
        soundUri = localSound ?: soundUri,
    ).toChargingShowConfig(catalog)
}

@Composable
fun DiyStudioScreen(
    catalog: DiyCatalog,
    modifier: Modifier = Modifier,
    /** Show mở ra sửa tiếp; null = dựng mới từ đầu. */
    initial: ChargingShowConfig? = null,
    onBack: () -> Unit = {},
    onSave: (DiyDraft) -> Unit = {},
    /** Lưu vào thư viện nhưng không apply — show đang chạy giữ nguyên. */
    onSaveToLibrary: (DiyDraft) -> Unit = {},
    onOpenPro: () -> Unit = {},
    onAddEmoji: () -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Nghe thử ngay khi chọn tiếng. Giữ 1 player: chọn liên tiếp thì tiếng cũ phải tắt,
    // không thì chồng lên nhau.
    val previewPlayer = remember { mutableStateOf<MediaPlayer?>(null) }
    fun previewSound(asset: String?, uri: String?) {
        previewPlayer.value?.let { runCatching { it.release() } }
        previewPlayer.value = ChargingSound.preview(context, asset, uri)
    }
    DisposableEffect(Unit) {
        onDispose { previewPlayer.value?.let { runCatching { it.release() } } }
    }

    var tool by rememberSaveable { mutableStateOf(DiyTool.Effect) }
    var backgroundId by rememberSaveable { mutableStateOf(catalog.backgrounds.first().id) }
    var effectId by rememberSaveable { mutableStateOf(catalog.effects.first().id) }
    // Không lấy icon đầu làm mặc định: catalog đọc từ thư mục nên frame đầu còn rỗng,
    // rememberSaveable chốt giá trị ngay lần đầu và sẽ kẹt lại ở đó.
    var emojiId by rememberSaveable { mutableStateOf(EmojiNone) }
    var textPresetIds by rememberSaveable {
        mutableStateOf(listOf(TextShowPercent, TextTimeToFull))
    }
    var soundId by rememberSaveable { mutableStateOf(catalog.sounds.first().id) }
    var customLine by rememberSaveable { mutableStateOf("") }
    var showSaveDialog by rememberSaveable { mutableStateOf(false) }
    // Ảnh/GIF người dùng chọn từ máy; khác null thì đè lên preset.
    var backgroundUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    var emojiUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    var audioUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    // Ảnh giữa màn của style dựng sẵn — DIY chỉ chở nó qua, không tạo được.
    var centerResName by rememberSaveable { mutableStateOf<String?>(null) }

    // Nạp show cũ vào các ô. Catalog đọc từ assets nên frame đầu vẫn là Fallback:
    // nạp lại khi catalog thật về, và chỉ chốt (seeded) ở lần đó để không đè lên
    // thứ người dùng vừa chỉnh.
    var seeded by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(catalog, initial) {
        if (seeded || initial == null) return@LaunchedEffect
        val draft = initial.toDiyDraft(catalog)
        backgroundId = draft.backgroundId
        effectId = draft.effectId
        emojiId = draft.emojiId
        textPresetIds = draft.textPresetIds
        soundId = draft.soundId
        customLine = draft.customLine
        backgroundUri = draft.backgroundUri?.toUri()
        emojiUri = draft.emojiUri?.toUri()
        audioUri = draft.soundUri?.toUri()
        centerResName = draft.centerResName
        if (catalog !== DiyCatalog.Fallback) seeded = true
    }

    val pickBackground = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri -> if (uri != null) backgroundUri = uri }
    val pickEmoji = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri -> if (uri != null) emojiUri = uri }
    val pickAudio = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            // Giữ quyền đọc tới lúc bấm Save (lúc đó file mới được chép vào app).
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
            // Đọc metadata đụng I/O -> ra khỏi main thread.
            scope.launch {
                val durationMs = withContext(Dispatchers.IO) { context.audioDurationMs(uri) }
                // Quá dài thì từ chối hẳn; vừa phải thì nhận nhưng chỉ dùng 1 giây đầu.
                if (durationMs != null && durationMs > MAX_SOUND_PICK_MS) {
                    Toast.makeText(
                        context,
                        context.getString(
                            R.string.diy_sound_too_long,
                            (MAX_SOUND_PICK_MS / 1000).toInt(),
                        ),
                        Toast.LENGTH_LONG,
                    ).show()
                    return@launch
                }
                audioUri = uri
                soundId = SoundMyAudio
                if (durationMs != null && durationMs > SOUND_PLAY_LIMIT_MS) {
                    Toast.makeText(
                        context,
                        context.getString(R.string.diy_sound_trimmed),
                        Toast.LENGTH_SHORT,
                    ).show()
                }
                previewSound(asset = null, uri = uri.toString())
            }
        }
    }

    val lock = rememberProLock()
    val background = catalog.backgrounds.firstOrNull { it.id == backgroundId }
        ?: catalog.backgrounds.first()
    val emoji = catalog.emojis.firstOrNull { it.id == emojiId }
    val effect = catalog.effects.firstOrNull { it.id == effectId }

    /**
     * Món Pro chưa mở thì bấm vào chỉ hiện hộp thoại (xem quảng cáo / mua Pro), chưa chọn.
     * [id] phải kèm loại: `bg:` và `emoji:` có thể trùng id nhau.
     */
    fun pick(id: String, isPro: Boolean, select: () -> Unit) {
        if (lock.state.locked(id, isPro)) lock.state.request(id) else select()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SurfaceCream)
            .statusBarsPadding(),
    ) {
        DiyTopBar(
            onBack = onBack,
            onSave = { showSaveDialog = true },
        )

        // Canvas sống: đổi tool nào là thấy ngay trên khung máy.
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            PhonePreview(
                background = background.colors.toBackgroundBrush(),
                clock = stringResource(R.string.detail_mock_clock)
                    .takeIf { TextClock in textPresetIds },
                percent = stringResource(R.string.detail_mock_percent)
                    .takeIf { TextShowPercent in textPresetIds },
                caption = stringResource(R.string.detail_mock_status)
                    .takeIf { TextTimeToFull in textPresetIds },
                customLine = customLine.takeIf {
                    TextCustomLine in textPresetIds && customLine.isNotBlank()
                },
                // Ảnh nền + hiệu ứng hạt: xem trước đúng thứ sẽ chạy lúc cắm sạc.
                backgroundContent = {
                    // Cùng renderer với màn sạc thật -> video/GIF/ảnh xem trước đều đúng.
                    ShowBackground(
                        uri = backgroundUri?.toString(),
                        asset = background.asset,
                        modifier = Modifier.fillMaxSize(),
                    )
                    ChargingEffect(
                        effectId = effectId,
                        asset = effect?.asset,
                        placement = effect?.placement ?: EffectPlacement.Full,
                        modifier = Modifier.fillMaxSize(),
                    )
                },
                modifier = Modifier.padding(vertical = 12.dp),
            ) {
                val pickedEmoji = emojiUri
                // Ảnh của style chỉ hiện khi chưa có emoji/ảnh nào thế chỗ —
                // đúng luật mà toChargingShowConfig dùng lúc lưu.
                val styleCenter = centerResName
                    ?.takeIf { pickedEmoji == null && emojiId == EmojiNone }
                    ?.let { name -> context.resources.getIdentifier(name, "drawable", context.packageName) }
                    ?.takeIf { it != 0 }
                if (pickedEmoji != null) {
                    UserMedia(
                        uri = pickedEmoji,
                        maxSize = 96.dp,
                        modifier = Modifier.size(72.dp),
                        contentScale = ContentScale.Fit,
                    )
                } else if (emoji != null) {
                    EmojiIconImage(asset = emoji.asset, size = 72.dp)
                } else if (styleCenter != null) {
                    Image(
                        painter = rememberSampledPainter(styleCenter, maxSize = 96.dp),
                        contentDescription = null,
                        modifier = Modifier.size(72.dp),
                        contentScale = ContentScale.Fit,
                    )
                }
            }
        }
        Text(
            stringResource(R.string.choose_a_personality),
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            modifier = Modifier.padding(horizontal = ScreenPadding)
        )
        ToolPanel(
            tool = tool,
            catalog = catalog,
            lock = lock.state,
            backgroundId = backgroundId,
            effectId = effectId,
            emojiId = emojiId,
            textPresetIds = textPresetIds,
            soundId = soundId,
            customLine = customLine,
            onPickBackground = { item ->
                pick(lockIdOf(DiyLockKind.Background, item.id), item.isPro) {
                    backgroundId = item.id
                    backgroundUri = null
                }
            },
            onPickEffect = { item ->
                pick(lockIdOf(DiyLockKind.Effect, item.id), item.isPro) { effectId = item.id }
            },
            onPickEmoji = { item ->
                // Ô "tắt emoji" không có món nào để khoá.
                pick(lockIdOf(DiyLockKind.Emoji, item?.id.orEmpty()), item?.isPro == true) {
                    emojiId = item?.id ?: EmojiNone
                    emojiUri = null
                }
            },
            onToggleTextPreset = { id ->
                textPresetIds = if (id in textPresetIds) textPresetIds - id else textPresetIds + id
            },
            onPickSound = { item ->
                val soundLockId = lockIdOf(DiyLockKind.Sound, item.id)
                if (item.id == SoundMyAudio) {
                    pick(soundLockId, item.isPro) { pickAudio.launch(arrayOf(MIME_AUDIO)) }
                } else {
                    pick(soundLockId, item.isPro) {
                        soundId = item.id
                        audioUri = null
                        previewSound(asset = item.asset, uri = null)
                    }
                }
            },
            onCustomLineChange = { customLine = it },
            backgroundUri = backgroundUri,
            emojiUri = emojiUri,
            audioUri = audioUri,
            onPickBackgroundImage = {
                pickBackground.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                )
            },
            onPickBackgroundGif = {
                pickBackground.launch(
                    PickVisualMediaRequest(
                        ActivityResultContracts.PickVisualMedia.SingleMimeType(MIME_GIF),
                    ),
                )
            },
            onPickBackgroundVideo = {
                pickBackground.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly),
                )
            },
            onAddEmoji = {
                onAddEmoji()
                pickEmoji.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                )
            },
        )
        HorizontalLine()
        ToolDock(
            selected = tool,
            onSelect = { tool = it },
        )

        // Banner nằm dưới thanh công cụ, sát đáy màn — không chen vào giữa chỗ đang chỉnh.
        DiyBannerAd()
    }

    if (showSaveDialog) {
        fun draft(name: String) = DiyDraft(
            name = name,
            backgroundId = backgroundId,
            effectId = effectId,
            emojiId = emojiId,
            textPresetIds = textPresetIds,
            soundId = soundId,
            customLine = customLine,
            soundUri = audioUri?.toString(),
            backgroundUri = backgroundUri?.toString(),
            emojiUri = emojiUri?.toString(),
            centerResName = centerResName,
        )
        SaveCreationDialog(
            initialName = initial?.name ?: stringResource(R.string.save_default_name),
            onDismiss = { showSaveDialog = false },
            onSaveAndApply = { name ->
                showSaveDialog = false
                onSave(draft(name))
            },
            onSaveToLibrary = { name ->
                showSaveDialog = false
                onSaveToLibrary(draft(name))
            },
            onGoPro = onOpenPro,
        )
    }

    // Bấm món khoá ở bất kỳ tab nào cũng rơi vào hộp thoại này.
    ProLockDialog(holder = lock, onOpenPremium = onOpenPro)
}

@Composable
private fun DiyTopBar(
    onBack: () -> Unit,
    onSave: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = ScreenPadding, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .neoBox(backgroundColor = Color.White, cornerRadius = 10.dp, shadowOffsetY = 3.dp)
                .noRippleClick(onBack),
            contentAlignment = Alignment.Center,
        ) {
            BackIcon(size = 15.dp)
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = stringResource(R.string.diy_title),
                color = Ink,
                fontSize = 23.sp,
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.Bold,

                )
            Text(
                text = stringResource(R.string.manage_your_personal_shows),
                color = Ink,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.Medium,
            )
        }

        Row(
            modifier = Modifier
                .neoBox(
                    backgroundColor = ToggleGreen,
                    cornerRadius = 10.dp,
                    shadowOffsetY = 4.dp,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                )
                .noRippleClick(onSave),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CheckGlyph(color = Color.White)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ToolPanel(
    tool: DiyTool,
    catalog: DiyCatalog,
    lock: ProLockState,
    backgroundId: String,
    effectId: String,
    emojiId: String,
    textPresetIds: List<String>,
    soundId: String,
    customLine: String,
    backgroundUri: Uri?,
    emojiUri: Uri?,
    audioUri: Uri?,
    onPickBackgroundImage: () -> Unit,
    onPickBackgroundGif: () -> Unit,
    onPickBackgroundVideo: () -> Unit,
    onPickBackground: (DiyBackground) -> Unit,
    onPickEffect: (DiyEffect) -> Unit,
    onPickEmoji: (EmojiIcon?) -> Unit,
    onToggleTextPreset: (String) -> Unit,
    onPickSound: (DiySound) -> Unit,
    onCustomLineChange: (String) -> Unit,
    onAddEmoji: () -> Unit,
) {
    // Bộ nền có 32 mẫu -> 7 hàng. Chặn ở 2 hàng rồi cho cuộn bên trong;
    // tool ít mục hơn 2 hàng vẫn tự co lại vì đây là max chứ không phải height.
    val maxPanelHeight = tool.panelMaxHeight(LocalConfiguration.current.screenWidthDp.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = maxPanelHeight)
            .background(SurfaceCream)
            .padding(horizontal = ScreenPadding, vertical = 12.dp)
            .verticalScroll(rememberScrollState()),
    ) {
        when (tool) {
            DiyTool.Background -> TileGrid(
                buildList {
                    catalog.backgrounds.forEach { item ->
                        add(
                            TileSpec(
                                colors = item.colors,
                                selected = backgroundUri == null && item.id == backgroundId,
                                locked = lock.locked(
                                    lockIdOf(DiyLockKind.Background, item.id),
                                    item.isPro,
                                ),
                                onClick = { onPickBackground(item) },
                            ),
                        )
                    }
                    // Ảnh / GIF từ máy.
                    add(
                        TileSpec(
                            addLabel = stringResource(R.string.diy_add_image),
                            selected = backgroundUri != null,
                            onClick = onPickBackgroundImage,
                        ),
                    )
                    add(
                        TileSpec(
                            addLabel = stringResource(R.string.diy_add_gif),
                            onClick = onPickBackgroundGif,
                        ),
                    )
                    add(
                        TileSpec(
                            addLabel = stringResource(R.string.diy_add_video),
                            onClick = onPickBackgroundVideo,
                        ),
                    )
                },
            )

            DiyTool.Effect -> TileGrid(
                catalog.effects.map { item ->
                    TileSpec(
                        colors = item.colors,
                        emoji = item.emoji,
                        selected = item.id == effectId,
                        locked = lock.locked(lockIdOf(DiyLockKind.Effect, item.id), item.isPro),
                        onClick = { onPickEffect(item) },
                    )
                },
            )

            DiyTool.Emoji -> TileGrid(
                buildList {
                    // Ô tắt đứng đầu — bộ icon đọc từ thư mục nên không có sẵn ô này.
                    add(
                        TileSpec(
                            colors = listOf(Color.White),
                            emoji = "✕",
                            selected = emojiUri == null && emojiId == EmojiNone,
                            onClick = { onPickEmoji(null) },
                        ),
                    )
                    catalog.emojis.forEach { item ->
                        add(
                            TileSpec(
                                colors = listOf(Color.White),
                                asset = item.asset,
                                selected = emojiUri == null && item.id == emojiId,
                                locked = lock.locked(
                                    lockIdOf(DiyLockKind.Emoji, item.id),
                                    item.isPro,
                                ),
                                onClick = { onPickEmoji(item) },
                            ),
                        )
                    }
                    add(
                        TileSpec(
                            addLabel = stringResource(R.string.diy_add_image),
                            selected = emojiUri != null,
                            onClick = onAddEmoji,
                        ),
                    )
                },
            )

            DiyTool.Text -> Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .neoBox(
                            backgroundColor = Color.White,
                            borderWidth = 1.5.dp,
                            cornerRadius = 10.dp,
                            shadowOffsetY = 3.dp,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextGlyph()
                    Spacer(Modifier.width(8.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (customLine.isEmpty()) {
                            Text(
                                text = stringResource(R.string.diy_text_hint),
                                color = Ink.copy(alpha = 0.4f),
                                fontSize = 13.sp,
                            )
                        }
                        BasicTextField(
                            value = customLine,
                            onValueChange = onCustomLineChange,
                            singleLine = true,
                            textStyle = TextStyle(color = Ink, fontSize = 13.sp),
                            cursorBrush = SolidColor(Ink),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    catalog.textPresets.forEach { preset ->
                        ChipItem(
                            label = preset.label,
                            selected = preset.id in textPresetIds,
                                onClick = { onToggleTextPreset(preset.id) },
                        )
                    }
                }
            }

            DiyTool.Sound -> Column {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    catalog.sounds.forEach { item ->
                        ChipItem(
                            label = if (item.id == SoundMyAudio && audioUri != null) {
                                audioUri.lastPathSegment?.substringAfterLast('/') ?: item.name
                            } else {
                                item.name
                            },
                            selected = item.id == soundId,
                            locked = lock.locked(lockIdOf(DiyLockKind.Sound, item.id), item.isPro),
                            leading = { SpeakerGlyph(muted = item.id == "none") },
                            dashed = item.id == SoundMyAudio,
                            onClick = { onPickSound(item) },
                        )
                    }
                }
            }
        }
    }
}

/** Số cột cố định cho lưới tile — ô co giãn theo bề ngang máy, không đặt cỡ cứng. */
private const val TileColumns = 5
private val TileGap = 10.dp

/** Panel chỉ cao bằng 2 hàng lựa chọn; dư thì cuộn trong panel. */
private const val PanelMaxRows = 2

private val ChipRowHeight = 36.dp
private val TextFieldHeight = 44.dp
private val SoundNoteHeight = 26.dp
private val PanelVerticalPadding = 24.dp

/**
 * Ô tile vuông và co giãn theo bề ngang máy, nên chiều cao 1 hàng phải suy ra từ
 * bề rộng màn chứ không đặt hằng số dp được.
 */
private fun tileSizeFor(screenWidth: Dp): Dp =
    (screenWidth - ScreenPadding * 2 - TileGap * (TileColumns - 1)) / TileColumns

private fun DiyTool.panelMaxHeight(screenWidth: Dp): Dp = when (this) {
    DiyTool.Background, DiyTool.Effect, DiyTool.Emoji ->
        tileSizeFor(screenWidth) * PanelMaxRows + TileGap + PanelVerticalPadding

    DiyTool.Text ->
        TextFieldHeight + TileGap + ChipRowHeight * PanelMaxRows + TileGap + PanelVerticalPadding

    DiyTool.Sound ->
        ChipRowHeight * PanelMaxRows + TileGap + SoundNoteHeight + PanelVerticalPadding
}

/** Cỡ dấu tích so với ô — theo tỉ lệ vì ô co giãn theo bề ngang máy. */
private const val SelectBadgeFraction = 0.42f

/** Mô tả 1 ô chọn, để [TileGrid] chia hàng được mà không cần biết nó là background hay emoji. */
private data class TileSpec(
    val colors: List<Color> = emptyList(),
    val emoji: String? = null,
    /** Icon trong `emoji/`; có thì vẽ ảnh thay cho [emoji]. */
    val asset: String? = null,
    val emojiSize: Int = 22,
    val selected: Boolean = false,
    /** Món Pro chưa mở: vẽ ổ khoá góc phải trên. */
    val locked: Boolean = false,
    /** Khác null = ô "thêm từ máy": viền đứt, dấu + và nhãn này ở dưới. */
    val addLabel: String? = null,
    val onClick: () -> Unit,
)

/**
 * Lưới [TileColumns] cột. Dùng Row + weight chứ không FlowRow: FlowRow xếp theo bề rộng
 * thật của ô nên số cột đổi theo máy, còn ở đây phải luôn đúng 5 cột.
 */
@Composable
private fun TileGrid(tiles: List<TileSpec>) {
    Column(verticalArrangement = Arrangement.spacedBy(TileGap)) {
        tiles.chunked(TileColumns).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(TileGap)) {
                row.forEach { spec ->
                    TileItem(spec = spec, modifier = Modifier.weight(1f))
                }
                // Hàng cuối lẻ ô: chèn chỗ trống để ô còn lại không giãn ra.
                repeat(TileColumns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/**
 * Đường kẻ ngang, thụt 2 bên [ScreenPadding].
 *
 * Thứ tự modifier quan trọng: `padding` phải đứng **trước** `background`. Compose đo chain
 * từ trái sang, `padding` đặt sau chỉ thụt phần nội dung bên trong — mà Spacer không có
 * nội dung, nên nền vẫn tô hết bề ngang.
 */
@Composable
 fun HorizontalLine(
    color: Color = Color.Black,
    thickness: Dp = 1.dp,
    horizontalPadding: Dp = 0.dp,
) {
    Spacer(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding)
            .height(thickness)
            .background(color),
    )
}

/** Ô "thêm từ máy": viền đứt, không nền — phân biệt hẳn với ô preset đặc màu. */
@Composable
private fun AddTile(spec: TileSpec, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .dashedBorder(color = Ink, cornerRadius = 12.dp)
            .noRippleClick(spec.onClick),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(text = "+", color = Ink, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(2.dp))
            Text(
                text = spec.addLabel.orEmpty(),
                color = Ink,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (spec.selected) {
            Image(
                painter = painterResource(R.drawable.ic_select),
                contentDescription = stringResource(R.string.diy_selected),
                modifier = Modifier.fillMaxSize(SelectBadgeFraction),
                contentScale = ContentScale.Fit,
            )
        }
    }
}

@Composable
private fun TileItem(spec: TileSpec, modifier: Modifier = Modifier) {
    if (spec.addLabel != null) {
        AddTile(spec = spec, modifier = modifier)
        return
    }
    // Box ngoài không cắt nội dung: ổ khoá nhô ra khỏi góc ô nên phải nằm ở lớp này.
    Box(modifier = modifier.aspectRatio(1f)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .neoBox(
                    backgroundBrush = spec.colors.toBackgroundBrush(),
                    borderColor = if (spec.selected) ToggleGreen else Ink,
                    borderWidth = if (spec.selected) 3.dp else 2.dp,
                    cornerRadius = 12.dp,
                    shadowOffsetY = if (spec.selected) 5.dp else 3.dp,
                )
                .noRippleClick(spec.onClick),
            contentAlignment = Alignment.Center,
        ) {
            if (spec.asset != null) {
                EmojiIconImage(asset = spec.asset, size = TileIconSize)
            } else if (spec.emoji != null) {
                Text(
                    text = spec.emoji,
                    fontSize = spec.emojiSize.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            // Dấu tích đè giữa ô: chỉ đổi màu viền thì ở lưới 5 cột rất khó nhận ra ô nào
            // đang chọn.
            if (spec.selected) {
                Image(
                    painter = painterResource(R.drawable.ic_select),
                    contentDescription = stringResource(R.string.diy_selected),
                    modifier = Modifier.fillMaxSize(SelectBadgeFraction),
                    contentScale = ContentScale.Fit,
                )
            }
        }

        if (spec.locked) {
            ProLockBadge(modifier = Modifier.align(Alignment.TopEnd))
        }
    }
}

@Composable
private fun ChipItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    locked: Boolean = false,
    leading: (@Composable () -> Unit)? = null,
    /** Chip "thêm từ máy" — viền đứt như ô custom bên tab tile. */
    dashed: Boolean = false,
) {
    Row(
        modifier = Modifier
            .then(
                if (dashed && !selected) {
                    Modifier
                        .dashedBorder(color = Ink, cornerRadius = 20.dp)
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                } else {
                    Modifier.neoBox(
                        backgroundColor = if (selected) MintSelected else Color.White,
                        borderColor = if (selected) ToggleGreen else Ink,
                        borderWidth = if (selected) 2.dp else 1.5.dp,
                        cornerRadius = 20.dp,
                        shadowOffsetY = 3.dp,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                    )
                },
            )
            .noRippleClick(onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (dashed && !selected) {
            Text(text = "+", color = Ink, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(5.dp))
        } else if (locked) {
            ProLockBadge(size = 13.dp)
            Spacer(Modifier.width(5.dp))
        } else if (leading != null) {
            leading()
            Spacer(Modifier.width(5.dp))
        }
        Text(
            text = label,
            color = if (selected) Color(0xFF12A150) else Ink,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun ToolDock(
    selected: DiyTool,
    onSelect: (DiyTool) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(SurfaceCream)
            .padding(horizontal = 10.dp, vertical = 10.dp)
            .navigationBarsPadding()
            // Cao bằng item cao nhất, khỏi so le khi glyph khác cỡ.
            .height(IntrinsicSize.Max),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        DiyTool.entries.forEach { item ->
            val isSelected = item == selected
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    // Chỉ tool đang chọn mới có khung vàng; các tool còn lại để trần
                    // trên nền dock, không viền không bóng.
                    .then(
                        if (isSelected) {
                            Modifier.neoBox(
                                backgroundColor = ChipYellow,
                                borderWidth = 2.dp,
                                cornerRadius = 12.dp,
                                shadowOffsetY = 4.dp,
                                contentPadding = PaddingValues(vertical = 10.dp),
                            )
                        } else {
                            Modifier.padding(vertical = 10.dp)
                        },
                    )
                    .noRippleClick { onSelect(item) },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Box(modifier = Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                    ToolGlyph(tool = item)
                }
                Text(
                    text = stringResource(item.label),
                    color = Ink,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun ToolGlyph(tool: DiyTool) {
    Image(
        painter = painterResource(tool.icon),
        contentDescription = stringResource(tool.label),
        modifier = Modifier.size(18.dp),
        contentScale = ContentScale.Fit,
    )
}

// ---- Glyph vẽ tay ----


@Composable
private fun CheckGlyph(color: Color) {
    Canvas(modifier = Modifier.size(14.dp)) {
        val stroke = 2.2.dp.toPx()
        drawLine(
            color,
            Offset(0f, size.height * 0.55f),
            Offset(size.width * 0.38f, size.height * 0.9f),
            stroke,
            StrokeCap.Round,
        )
        drawLine(
            color,
            Offset(size.width * 0.38f, size.height * 0.9f),
            Offset(size.width, size.height * 0.15f),
            stroke,
            StrokeCap.Round,
        )
    }
}


@Composable
private fun TextGlyph(color: Color = Ink) {
    Canvas(modifier = Modifier.size(14.dp)) {
        val stroke = 1.8.dp.toPx()
        drawLine(
            color,
            Offset(size.width * 0.1f, size.height * 0.15f),
            Offset(size.width * 0.9f, size.height * 0.15f),
            stroke,
            StrokeCap.Round,
        )
        drawLine(
            color,
            Offset(size.width / 2f, size.height * 0.15f),
            Offset(size.width / 2f, size.height * 0.9f),
            stroke,
            StrokeCap.Round,
        )
    }
}

@Composable
private fun SpeakerGlyph(
    color: Color = Ink,
    muted: Boolean = false,
    size: Int = 12,
) {
    Canvas(modifier = Modifier.size(size.dp)) {
        val stroke = 1.6.dp.toPx()
        val w = this.size.width
        val h = this.size.height
        // Thân loa.
        drawLine(
            color,
            Offset(w * 0.1f, h * 0.35f),
            Offset(w * 0.1f, h * 0.65f),
            stroke,
            StrokeCap.Round
        )
        drawLine(
            color,
            Offset(w * 0.1f, h * 0.35f),
            Offset(w * 0.35f, h * 0.35f),
            stroke,
            StrokeCap.Round
        )
        drawLine(
            color,
            Offset(w * 0.1f, h * 0.65f),
            Offset(w * 0.35f, h * 0.65f),
            stroke,
            StrokeCap.Round
        )
        drawLine(
            color,
            Offset(w * 0.35f, h * 0.35f),
            Offset(w * 0.6f, h * 0.1f),
            stroke,
            StrokeCap.Round
        )
        drawLine(
            color,
            Offset(w * 0.35f, h * 0.65f),
            Offset(w * 0.6f, h * 0.9f),
            stroke,
            StrokeCap.Round
        )
        drawLine(
            color,
            Offset(w * 0.6f, h * 0.1f),
            Offset(w * 0.6f, h * 0.9f),
            stroke,
            StrokeCap.Round
        )
        if (muted) {
            drawLine(
                color,
                Offset(w * 0.72f, h * 0.35f),
                Offset(w * 0.95f, h * 0.65f),
                stroke,
                StrokeCap.Round
            )
            drawLine(
                color,
                Offset(w * 0.95f, h * 0.35f),
                Offset(w * 0.72f, h * 0.65f),
                stroke,
                StrokeCap.Round
            )
        } else {
            drawLine(
                color,
                Offset(w * 0.75f, h * 0.3f),
                Offset(w * 0.85f, h * 0.5f),
                stroke,
                StrokeCap.Round
            )
            drawLine(
                color,
                Offset(w * 0.85f, h * 0.5f),
                Offset(w * 0.75f, h * 0.7f),
                stroke,
                StrokeCap.Round
            )
        }
    }
}

/**
 * Preview duy nhất của project — để ở đây vì DIY Studio là màn nhiều layout nhất.
 *
 * Dùng [DiyCatalog.Fallback]: preview không đọc được `assets/`, mà cũng đúng thứ hiện ra
 * khi file JSON hỏng. Effect ở preview luôn là lớp hạt (không có asset trong Fallback).
 */
@Preview(name = "DIY Studio", showBackground = true, heightDp = 780)
@Composable
private fun DiyStudioPreview() {
    EmoBatTheme {
        DiyStudioScreen(catalog = DiyCatalog.Fallback)
    }
}

/** Cỡ icon trong ô lưới 5 cột — chừa viền neo quanh mép. */
private val TileIconSize = 40.dp

/** Icon nhân vật đọc từ `emoji/`; chưa decode xong thì để trống chứ không nháy ảnh khác. */
@Composable
private fun EmojiIconImage(asset: String?, size: Dp) {
    val bitmap = rememberAssetImage(EmojiCatalog.DIR, asset, size) ?: return
    Image(
        bitmap = bitmap,
        contentDescription = null,
        modifier = Modifier.size(size),
        contentScale = ContentScale.Fit,
    )
}

/** Loại món khoá trong DIY. Đứng trước id để 2 loại trùng id không mở nhầm nhau. */
private enum class DiyLockKind(val prefix: String) {
    Background("bg"),
    Effect("fx"),
    Emoji("emoji"),
    Sound("sound"),
}

private fun lockIdOf(kind: DiyLockKind, id: String) = "${kind.prefix}:$id"
