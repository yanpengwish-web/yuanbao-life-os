package com.yuanbao.schedule.ui.screen.note

import android.content.Intent
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image as ComposeImage
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Redo
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.AutoFixNormal
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.ChangeHistory
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DragIndicator
import androidx.compose.material.icons.outlined.FormatBold
import androidx.compose.material.icons.outlined.FormatItalic
import androidx.compose.material.icons.outlined.FormatStrikethrough
import androidx.compose.material.icons.outlined.FormatUnderlined
import androidx.compose.material.icons.outlined.Grain
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.HorizontalRule
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.yuanbao.schedule.data.entity.NoteEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

private val noteBackgrounds = listOf(
    0xFFFFFBFE.toInt(),
    0xFFFFF2DC.toInt(),
    0xFFE7F1E7.toInt(),
    0xFFE7EEF5.toInt(),
    0xFFF3E4E8.toInt(),
    0xFFECE7F2.toInt(),
    0xFFD9DDD8.toInt(),
    0xFF9BA59A.toInt(),
    0xFF728582.toInt(),
    0xFF68758A.toInt(),
    0xFF766A78.toInt(),
    0xFF665F59.toInt()
)

private val penColors = listOf(
    0xFF2F3A45.toInt(),
    0xFFB85C56.toInt(),
    0xFFC28B2C.toInt(),
    0xFF568566.toInt(),
    0xFF4F789D.toInt(),
    0xFF796A92.toInt(),
    0xFFF3F0EA.toInt()
)

private val noteTimeFormatter = DateTimeFormatter.ofPattern("yyyy年M月d日 HH:mm")

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NoteScreen(
    notes: List<NoteEntity>,
    newRequest: Int,
    saveRequest: Int,
    batchRequest: Int,
    onSave: (NoteEntity) -> Unit,
    onDeleteNotes: (Collection<Long>) -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 2 })

    var activeNoteId by remember { mutableLongStateOf(0L) }
    var noteTitle by remember { mutableStateOf("") }
    var noteCategory by remember { mutableStateOf(NoteCategory.SQUARE) }
    var createdAt by remember { mutableStateOf(LocalDateTime.now()) }
    var content by remember { mutableStateOf(TextFieldValue("")) }
    var backgroundArgb by remember { mutableIntStateOf(noteBackgrounds.first()) }
    var images by remember { mutableStateOf<List<NoteImageItem>>(emptyList()) }
    var floatingTexts by remember { mutableStateOf<List<FloatingTextItem>>(emptyList()) }
    var strokes by remember { mutableStateOf<List<InkStroke>>(emptyList()) }
    var redoStrokes by remember { mutableStateOf<List<InkStroke>>(emptyList()) }
    var drawingMode by remember { mutableStateOf(false) }
    var eraserMode by remember { mutableStateOf(false) }
    var penArgb by remember { mutableIntStateOf(penColors.first()) }
    var penWidth by remember { mutableFloatStateOf(4f) }
    var eraserWidth by remember { mutableFloatStateOf(28f) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var hasLocalChanges by remember { mutableStateOf(false) }
    var strokeVersion by remember { mutableIntStateOf(0) }
    var imageActionId by remember { mutableStateOf<String?>(null) }
    var draggingImageId by remember { mutableStateOf<String?>(null) }
    var lockedHintId by remember { mutableStateOf<String?>(null) }
    var replaceImageId by remember { mutableStateOf<String?>(null) }
    var floatingTextMenuId by remember { mutableStateOf<String?>(null) }
    var movingFloatingTextId by remember { mutableStateOf<String?>(null) }
    var textFormatting by remember { mutableStateOf(NoteTextFormatting()) }
    var activeToolMenu by remember { mutableStateOf<NoteToolMenu?>(null) }
    var textLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }
    var initialNoteLoaded by remember { mutableStateOf(false) }

    var showSaveDialog by remember { mutableStateOf(false) }
    var showNewDialog by remember { mutableStateOf(false) }
    var showOpenDialog by remember { mutableStateOf(false) }
    var saveNameInput by remember { mutableStateOf("") }
    var saveCategoryInput by remember { mutableStateOf(NoteCategory.SQUARE) }
    var afterSaveAction by remember { mutableStateOf(AfterSaveAction.NONE) }
    var pendingOpenNoteId by remember { mutableStateOf<Long?>(null) }
    var handledNewRequest by remember { mutableIntStateOf(newRequest) }
    var handledSaveRequest by remember { mutableIntStateOf(saveRequest) }
    var handledBatchRequest by remember { mutableIntStateOf(batchRequest) }
    var noteBatchMode by remember { mutableStateOf(false) }
    var selectedNoteIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var pendingDeleteNoteIds by remember { mutableStateOf<Set<Long>>(emptySet()) }

    val textPadding = 16.dp
    val textLineHeight = 24.sp
    val textLineHeightPx = with(density) { textLineHeight.toPx() }
    val textLineHeightDp = with(density) { textLineHeightPx.toDp() }
    val textPaddingPx = with(density) { textPadding.toPx() }

    fun loadNote(note: NoteEntity) {
        activeNoteId = note.id
        noteTitle = note.title
        noteCategory = NoteCategory.fromStored(note.category)
        createdAt = note.createdAt
        content = TextFieldValue(note.content, selection = TextRange(note.content.length))
        backgroundArgb = note.backgroundArgb
        images = NoteImageCodec.decode(note.imagesJson, note.imageUri)
        floatingTexts = FloatingTextCodec.decode(note.floatingTextJson)
        strokes = InkCodec.decode(note.drawingJson)
        textFormatting = NoteTextFormattingCodec.decode(note.textStyleJson)
        redoStrokes = emptyList()
        strokeVersion++
        imageActionId = null
        lockedHintId = null
        floatingTextMenuId = null
        movingFloatingTextId = null
        hasLocalChanges = false
        initialNoteLoaded = true
    }

    fun resetDraft() {
        activeNoteId = 0L
        noteTitle = ""
        noteCategory = NoteCategory.SQUARE
        createdAt = LocalDateTime.now()
        content = TextFieldValue("")
        backgroundArgb = noteBackgrounds.first()
        images = emptyList()
        floatingTexts = emptyList()
        strokes = emptyList()
        redoStrokes = emptyList()
        textFormatting = NoteTextFormatting()
        drawingMode = false
        eraserMode = false
        activeToolMenu = null
        imageActionId = null
        lockedHintId = null
        floatingTextMenuId = null
        movingFloatingTextId = null
        strokeVersion++
        hasLocalChanges = false
        initialNoteLoaded = true
    }

    fun suggestedTitle(): String {
        return noteTitle.ifBlank {
            content.text.lineSequence().firstOrNull { it.isNotBlank() }?.trim()?.take(24)
                ?: "未命名笔记"
        }
    }

    fun snapshot(title: String, category: NoteCategory, now: LocalDateTime): NoteEntity {
        val id = if (activeNoteId == 0L) System.currentTimeMillis().coerceAtLeast(2L) else activeNoteId
        return NoteEntity(
            id = id,
            title = title.trim(),
            category = category.stored,
            content = content.text,
            backgroundArgb = backgroundArgb,
            imageUri = images.firstOrNull()?.uri,
            imagesJson = NoteImageCodec.encode(images),
            drawingJson = InkCodec.encode(strokes),
            textStyleJson = NoteTextFormattingCodec.encode(textFormatting),
            floatingTextJson = FloatingTextCodec.encode(floatingTexts),
            createdAt = createdAt,
            updatedAt = now
        )
    }

    fun saveCurrent(title: String, category: NoteCategory): NoteEntity {
        val saved = snapshot(title, category, LocalDateTime.now())
        onSave(saved)
        activeNoteId = saved.id
        noteTitle = saved.title
        noteCategory = category
        hasLocalChanges = false
        initialNoteLoaded = true
        return saved
    }

    fun openSaveDialog(action: AfterSaveAction = AfterSaveAction.NONE) {
        saveNameInput = suggestedTitle()
        saveCategoryInput = noteCategory
        afterSaveAction = action
        showSaveDialog = true
    }

    fun openNote(noteId: Long) {
        notes.firstOrNull { it.id == noteId }?.let(::loadNote)
        scope.launch { pagerState.animateScrollToPage(0) }
    }

    LaunchedEffect(notes) {
        if (!initialNoteLoaded && notes.isNotEmpty()) loadNote(notes.first())
        val availableIds = notes.mapTo(mutableSetOf()) { it.id }
        selectedNoteIds = selectedNoteIds.intersect(availableIds)
    }

    LaunchedEffect(newRequest) {
        if (newRequest != handledNewRequest) {
            handledNewRequest = newRequest
            showNewDialog = true
        }
    }

    LaunchedEffect(saveRequest) {
        if (saveRequest != handledSaveRequest) {
            handledSaveRequest = saveRequest
            openSaveDialog()
        }
    }

    LaunchedEffect(batchRequest) {
        if (batchRequest != handledBatchRequest) {
            handledBatchRequest = batchRequest
            noteBatchMode = true
            selectedNoteIds = emptySet()
            pagerState.animateScrollToPage(1)
        }
    }

    LaunchedEffect(
        content,
        backgroundArgb,
        images,
        floatingTexts,
        textFormatting,
        strokeVersion
    ) {
        if (!hasLocalChanges || activeNoteId == 0L || noteTitle.isBlank()) return@LaunchedEffect
        delay(800)
        onSave(snapshot(noteTitle, noteCategory, LocalDateTime.now()))
        hasLocalChanges = false
    }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val targetId = replaceImageId
            images = if (targetId == null) {
                val cursorIndex = content.selection.start.coerceIn(0, content.text.length)
                val cursorLine = textLayoutResult?.getLineForOffset(cursorIndex)
                    ?: content.text.take(cursorIndex).count { it == '\n' }
                val nextLineTop = textPaddingPx + (cursorLine + 1) * textLineHeightPx
                images + NoteImageItem(
                    id = UUID.randomUUID().toString(),
                    uri = uri.toString(),
                    x = 0f,
                    y = if (canvasSize.height > 0) {
                        (nextLineTop / canvasSize.height).coerceIn(0f, 0.86f)
                    } else {
                        0f
                    },
                    width = 1f,
                    layout = NoteImageLayout.ABOVE_TEXT,
                    locked = false
                )
            } else {
                images.map { item -> if (item.id == targetId) item.copy(uri = uri.toString()) else item }
            }
            replaceImageId = null
            hasLocalChanges = true
        } else {
            replaceImageId = null
        }
    }

    val backgroundColor = Color(backgroundArgb)
    val automaticWritingColor = if (backgroundColor.luminance() < 0.43f) {
        Color(0xFFF7F5F1)
    } else {
        Color(0xFF272B2E)
    }
    val writingColor = textFormatting.colorArgb?.let { Color(it) } ?: automaticWritingColor
    val textDecorations = buildList {
        if (textFormatting.underline) add(TextDecoration.Underline)
        if (textFormatting.strikethrough) add(TextDecoration.LineThrough)
    }
    val writingDecoration = if (textDecorations.isEmpty()) {
        TextDecoration.None
    } else {
        TextDecoration.combine(textDecorations)
    }

    Column(Modifier.fillMaxSize()) {
        NoteWorkspaceTabs(
            selectedPage = pagerState.currentPage,
            onSelected = { page -> scope.launch { pagerState.animateScrollToPage(page) } }
        )
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f)
        ) { page ->
            if (page == 0) {
                Column(Modifier.fillMaxSize()) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(horizontal = 10.dp),
                        color = backgroundColor,
                        shape = MaterialTheme.shapes.small
                    ) {
                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxSize()
                                .onSizeChanged { canvasSize = it }
                        ) {
                            NoteGridCanvas(
                                type = textFormatting.gridType,
                                color = automaticWritingColor.copy(alpha = 0.16f),
                                rowHeightPx = textLineHeightPx,
                                insetPx = textPaddingPx,
                                modifier = Modifier
                                    .matchParentSize()
                                    .zIndex(0f)
                            )

                            BasicTextField(
                                value = content,
                                onValueChange = {
                                    content = it
                                    hasLocalChanges = true
                                },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(textPadding)
                                    .zIndex(2f),
                                textStyle = MaterialTheme.typography.bodyLarge.copy(
                                    color = writingColor,
                                    fontSize = 16.sp,
                                    fontWeight = if (textFormatting.bold) FontWeight.Bold else FontWeight.Normal,
                                    fontStyle = if (textFormatting.italic) FontStyle.Italic else FontStyle.Normal,
                                    textDecoration = writingDecoration,
                                    lineHeight = textLineHeight
                                ),
                                cursorBrush = androidx.compose.ui.graphics.SolidColor(writingColor),
                                onTextLayout = { textLayoutResult = it },
                                readOnly = drawingMode
                            )

                            val existingLineCount = textLayoutResult?.lineCount
                                ?: (content.text.count { it == '\n' } + 1)
                            val emptyRowsTop = textPadding + textLineHeightDp * existingLineCount
                            if (!drawingMode && emptyRowsTop < maxHeight) {
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .padding(top = emptyRowsTop)
                                        .zIndex(2f)
                                        .pointerInput(content.text, existingLineCount, canvasSize) {
                                            detectTapGestures { point ->
                                                val extraRows = (point.y / textLineHeightPx).toInt().coerceAtLeast(0)
                                                val appended = content.text + "\n".repeat(extraRows + 1)
                                                content = TextFieldValue(
                                                    appended,
                                                    selection = TextRange(appended.length)
                                                )
                                                hasLocalChanges = true
                                            }
                                        }
                                )
                            }

                            images.forEach { item ->
                                key(item.id, item.uri, item.layout, item.width, item.locked) {
                                    val bitmap = rememberImageBitmap(item.uri)
                                    if (bitmap != null) {
                                        val ratio = (bitmap.width.toFloat() / bitmap.height.coerceAtLeast(1))
                                            .coerceIn(0.45f, 3.2f)
                                        val imageZ = if (drawingMode) 3f
                                        else if (item.layout == NoteImageLayout.BEHIND_TEXT) 1f else 5f
                                        val positionedImage = Modifier
                                            .offset {
                                                IntOffset(
                                                    (canvasSize.width * item.x).roundToInt(),
                                                    (canvasSize.height * item.y).roundToInt()
                                                )
                                            }
                                            .width(maxWidth * item.width)
                                            .aspectRatio(ratio)
                                        Box(
                                            modifier = positionedImage
                                                .zIndex(imageZ)
                                                .clip(MaterialTheme.shapes.extraSmall)
                                                .then(
                                                    if (imageActionId == item.id || draggingImageId == item.id) {
                                                        Modifier.border(
                                                            2.dp,
                                                            MaterialTheme.colorScheme.primary,
                                                            MaterialTheme.shapes.extraSmall
                                                        )
                                                    } else {
                                                        Modifier
                                                    }
                                                )
                                        ) {
                                            ComposeImage(
                                                bitmap = bitmap,
                                                contentDescription = "笔记图片",
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                        Box(
                                            modifier = positionedImage
                                                .zIndex(if (drawingMode) 3f else 6f)
                                                .pointerInput(
                                                    item.id,
                                                    item.locked,
                                                    item.width,
                                                    canvasSize,
                                                    drawingMode
                                                ) {
                                                    if (!drawingMode && !item.locked) {
                                                        detectDragGesturesAfterLongPress(
                                                            onDragStart = { draggingImageId = item.id },
                                                            onDragEnd = { draggingImageId = null },
                                                            onDragCancel = { draggingImageId = null },
                                                            onDrag = { change, dragAmount ->
                                                                change.consume()
                                                                if (canvasSize.width == 0 || canvasSize.height == 0) {
                                                                    return@detectDragGesturesAfterLongPress
                                                                }
                                                                images = images.map { current ->
                                                                    if (current.id != item.id) {
                                                                        current
                                                                    } else {
                                                                        current.copy(
                                                                            x = (current.x + dragAmount.x / canvasSize.width)
                                                                                .coerceIn(
                                                                                    0f,
                                                                                    (1f - current.width).coerceAtLeast(0f)
                                                                                ),
                                                                            y = (current.y + dragAmount.y / canvasSize.height)
                                                                                .coerceIn(0f, 0.88f)
                                                                        )
                                                                    }
                                                                }
                                                                hasLocalChanges = true
                                                            }
                                                        )
                                                    }
                                                }
                                                .clickable(enabled = !drawingMode) {
                                                    if (item.locked) {
                                                        lockedHintId = item.id
                                                        imageActionId = null
                                                    } else {
                                                        lockedHintId = null
                                                        imageActionId = item.id
                                                    }
                                                }
                                        ) {
                                            if (lockedHintId == item.id) {
                                                IconButton(
                                                    onClick = {
                                                        images = images.map { current ->
                                                            if (current.id == item.id) current.copy(locked = false)
                                                            else current
                                                        }
                                                        lockedHintId = null
                                                        hasLocalChanges = true
                                                    },
                                                    modifier = Modifier
                                                        .align(Alignment.Center)
                                                        .size(42.dp)
                                                        .background(
                                                            backgroundColor.copy(alpha = 0.84f),
                                                            CircleShape
                                                        )
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.Lock,
                                                        contentDescription = "点击解锁图片",
                                                        tint = automaticWritingColor,
                                                        modifier = Modifier.size(22.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            Canvas(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .zIndex(4f)
                                    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                                    .then(
                                        if (drawingMode) {
                                            Modifier.pointerInput(
                                                canvasSize,
                                                penArgb,
                                                penWidth,
                                                eraserWidth,
                                                eraserMode
                                            ) {
                                                detectDragGestures(
                                                    onDragStart = { point ->
                                                        if (canvasSize.width > 0 && canvasSize.height > 0) {
                                                            strokes = strokes + InkStroke(
                                                                points = listOf(point.normalized(canvasSize)),
                                                                colorArgb = penArgb,
                                                                width = if (eraserMode) eraserWidth else penWidth,
                                                                eraser = eraserMode
                                                            )
                                                            redoStrokes = emptyList()
                                                            strokeVersion++
                                                            hasLocalChanges = true
                                                        }
                                                    },
                                                    onDrag = { change, _ ->
                                                        change.consume()
                                                        strokes.lastOrNull()?.let { last ->
                                                            strokes = strokes.dropLast(1) + last.copy(
                                                                points = last.points + change.position.normalized(canvasSize)
                                                            )
                                                            strokeVersion++
                                                            hasLocalChanges = true
                                                        }
                                                    }
                                                )
                                            }
                                        } else {
                                            Modifier
                                        }
                                    )
                            ) {
                                strokes.forEach(::drawStroke)
                            }

                            floatingTexts.forEach { item ->
                                key(item.id) {
                                    val longestLineLength = item.text
                                        .lineSequence()
                                        .maxOfOrNull { it.length }
                                        ?: 0
                                    val columnCount = longestLineLength.coerceIn(4, 12)
                                    val floatingWidth = (columnCount * 17 + 16).dp
                                    val widthFraction = if (canvasSize.width > 0) {
                                        with(density) { floatingWidth.toPx() / canvasSize.width }
                                    } else {
                                        0.24f
                                    }
                                    val maxX = (1f - widthFraction).coerceAtLeast(0f)
                                    val isMoving = movingFloatingTextId == item.id
                                    Box(
                                        modifier = Modifier
                                            .offset {
                                                IntOffset(
                                                    (canvasSize.width * item.x.coerceIn(0f, maxX)).roundToInt(),
                                                    (canvasSize.height * item.y).roundToInt()
                                                )
                                            }
                                            .width(floatingWidth)
                                            .heightIn(min = 36.dp)
                                            .zIndex(if (drawingMode) 3f else 7f)
                                            .then(
                                                if (item.borderVisible || isMoving) {
                                                    Modifier.border(
                                                        if (isMoving) 1.2.dp else 0.7.dp,
                                                        if (isMoving) MaterialTheme.colorScheme.primary
                                                        else automaticWritingColor.copy(alpha = 0.24f),
                                                        MaterialTheme.shapes.extraSmall
                                                    )
                                                } else {
                                                    Modifier
                                                }
                                            )
                                            .pointerInput(item.id, isMoving, canvasSize, widthFraction) {
                                                if (!drawingMode && isMoving) {
                                                    detectDragGestures(
                                                        onDragEnd = { movingFloatingTextId = null },
                                                        onDragCancel = { movingFloatingTextId = null },
                                                        onDrag = { change, dragAmount ->
                                                            change.consume()
                                                            if (canvasSize.width == 0 || canvasSize.height == 0) {
                                                                return@detectDragGestures
                                                            }
                                                            floatingTexts = floatingTexts.map { current ->
                                                                if (current.id != item.id) {
                                                                    current
                                                                } else {
                                                                    current.copy(
                                                                        x = (current.x + dragAmount.x / canvasSize.width)
                                                                            .coerceIn(0f, maxX),
                                                                        y = (current.y + dragAmount.y / canvasSize.height)
                                                                            .coerceIn(0f, 0.94f)
                                                                    )
                                                                }
                                                            }
                                                            hasLocalChanges = true
                                                        }
                                                    )
                                                }
                                            }
                                            .pointerInput(item.id, isMoving, drawingMode) {
                                                if (!drawingMode && !isMoving) {
                                                    awaitEachGesture {
                                                        val down = awaitFirstDown(
                                                            requireUnconsumed = false,
                                                            pass = PointerEventPass.Initial
                                                        )
                                                        val endedBeforeLongPress = withTimeoutOrNull(
                                                            viewConfiguration.longPressTimeoutMillis
                                                        ) {
                                                            while (true) {
                                                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                                                val change = event.changes.firstOrNull { it.id == down.id }
                                                                    ?: return@withTimeoutOrNull true
                                                                if (!change.pressed) return@withTimeoutOrNull true
                                                                if (
                                                                    (change.position - down.position).getDistance() >
                                                                    viewConfiguration.touchSlop
                                                                ) {
                                                                    return@withTimeoutOrNull true
                                                                }
                                                            }
                                                        }
                                                        if (endedBeforeLongPress == null) {
                                                            floatingTextMenuId = item.id
                                                        }
                                                    }
                                                }
                                            }
                                    ) {
                                        BasicTextField(
                                            value = item.text,
                                            onValueChange = { value ->
                                                floatingTexts = floatingTexts.map { current ->
                                                    if (current.id == item.id) current.copy(text = value) else current
                                                }
                                                hasLocalChanges = true
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 8.dp, vertical = 5.dp),
                                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                                color = writingColor,
                                                fontSize = 16.sp,
                                                lineHeight = textLineHeight
                                            ),
                                            cursorBrush = androidx.compose.ui.graphics.SolidColor(writingColor),
                                            readOnly = drawingMode || isMoving || floatingTextMenuId == item.id
                                        )
                                        DropdownMenu(
                                            expanded = floatingTextMenuId == item.id,
                                            onDismissRequest = { floatingTextMenuId = null }
                                        ) {
                                            DropdownMenuItem(
                                                text = { Text("移动") },
                                                leadingIcon = {
                                                    Icon(Icons.Outlined.DragIndicator, contentDescription = null)
                                                },
                                                onClick = {
                                                    floatingTextMenuId = null
                                                    movingFloatingTextId = item.id
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text(if (item.borderVisible) "隐藏框线" else "显示框线") },
                                                leadingIcon = {
                                                    Icon(
                                                        if (item.borderVisible) Icons.Outlined.Block
                                                        else Icons.Outlined.CheckBoxOutlineBlank,
                                                        contentDescription = null
                                                    )
                                                },
                                                onClick = {
                                                    floatingTexts = floatingTexts.map { current ->
                                                        if (current.id == item.id) {
                                                            current.copy(borderVisible = !current.borderVisible)
                                                        } else {
                                                            current
                                                        }
                                                    }
                                                    floatingTextMenuId = null
                                                    hasLocalChanges = true
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("删除") },
                                                leadingIcon = {
                                                    Icon(Icons.Outlined.Delete, contentDescription = null)
                                                },
                                                onClick = {
                                                    floatingTexts = floatingTexts.filterNot { it.id == item.id }
                                                    floatingTextMenuId = null
                                                    movingFloatingTextId = null
                                                    hasLocalChanges = true
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    NoteToolbar(
                        activeToolMenu = activeToolMenu,
                        strokes = strokes,
                        redoStrokes = redoStrokes,
                        onText = {
                            drawingMode = false
                            eraserMode = false
                            activeToolMenu = if (activeToolMenu == NoteToolMenu.TEXT) null else NoteToolMenu.TEXT
                        },
                        onFloatingText = {
                            drawingMode = false
                            eraserMode = false
                            activeToolMenu = null
                            val id = UUID.randomUUID().toString()
                            floatingTexts = floatingTexts + FloatingTextItem(
                                id = id,
                                text = "",
                                x = 0.08f,
                                y = (0.1f + floatingTexts.size * 0.06f).coerceAtMost(0.74f),
                                borderVisible = true
                            )
                            hasLocalChanges = true
                        },
                        onPen = {
                            drawingMode = true
                            eraserMode = false
                            activeToolMenu = if (activeToolMenu == NoteToolMenu.PEN) null else NoteToolMenu.PEN
                        },
                        onEraser = {
                            drawingMode = true
                            eraserMode = true
                            activeToolMenu = if (activeToolMenu == NoteToolMenu.ERASER) null else NoteToolMenu.ERASER
                        },
                        onUndo = {
                            redoStrokes = redoStrokes + strokes.last()
                            strokes = strokes.dropLast(1)
                            strokeVersion++
                            hasLocalChanges = true
                        },
                        onRedo = {
                            strokes = strokes + redoStrokes.last()
                            redoStrokes = redoStrokes.dropLast(1)
                            strokeVersion++
                            hasLocalChanges = true
                        },
                        onImage = {
                            activeToolMenu = null
                            drawingMode = false
                            eraserMode = false
                            replaceImageId = null
                            imagePicker.launch(arrayOf("image/*"))
                        },
                        onGrid = {
                            drawingMode = false
                            eraserMode = false
                            activeToolMenu = if (activeToolMenu == NoteToolMenu.GRID) null else NoteToolMenu.GRID
                        },
                        onBackground = {
                            drawingMode = false
                            eraserMode = false
                            activeToolMenu = if (activeToolMenu == NoteToolMenu.BACKGROUND) {
                                null
                            } else {
                                NoteToolMenu.BACKGROUND
                            }
                        }
                    )

                    when (activeToolMenu) {
                        NoteToolMenu.TEXT -> TextFormatMenu(textFormatting) {
                            textFormatting = it
                            hasLocalChanges = true
                        }
                        NoteToolMenu.PEN -> PenToolMenu(
                            penArgb = penArgb,
                            penWidth = penWidth,
                            onColorChange = {
                                penArgb = it
                                drawingMode = true
                                eraserMode = false
                            },
                            onWidthChange = {
                                penWidth = it
                                drawingMode = true
                                eraserMode = false
                            }
                        )
                        NoteToolMenu.ERASER -> EraserToolMenu(eraserWidth) {
                            eraserWidth = it
                            drawingMode = true
                            eraserMode = true
                        }
                        NoteToolMenu.GRID -> GridToolMenu(textFormatting.gridType) {
                            textFormatting = textFormatting.copy(gridType = it)
                            hasLocalChanges = true
                        }
                        NoteToolMenu.BACKGROUND -> BackgroundToolMenu(backgroundArgb) {
                            backgroundArgb = it
                            hasLocalChanges = true
                        }
                        null -> Unit
                    }
                }
            } else {
                NoteBookPage(
                    notes = notes,
                    activeNoteId = activeNoteId,
                    batchMode = noteBatchMode,
                    selectedNoteIds = selectedNoteIds,
                    onOpen = { noteId ->
                        if (noteId == activeNoteId || !hasLocalChanges) {
                            openNote(noteId)
                        } else {
                            pendingOpenNoteId = noteId
                            showOpenDialog = true
                        }
                    },
                    onDelete = { noteId -> pendingDeleteNoteIds = setOf(noteId) },
                    onToggleSelected = { noteId ->
                        selectedNoteIds = if (noteId in selectedNoteIds) {
                            selectedNoteIds - noteId
                        } else {
                            selectedNoteIds + noteId
                        }
                    },
                    onSelectAll = {
                        selectedNoteIds = if (selectedNoteIds.size == notes.size) {
                            emptySet()
                        } else {
                            notes.mapTo(mutableSetOf()) { it.id }
                        }
                    },
                    onDeleteSelected = {
                        if (selectedNoteIds.isNotEmpty()) pendingDeleteNoteIds = selectedNoteIds
                    },
                    onExitBatch = {
                        noteBatchMode = false
                        selectedNoteIds = emptySet()
                    }
                )
            }
        }
    }

    images.firstOrNull { it.id == imageActionId }?.let { selectedImage ->
        ImageActionDialog(
            image = selectedImage,
            onUpdate = { updated ->
                images = images.map { if (it.id == updated.id) updated else it }
                hasLocalChanges = true
            },
            onLock = {
                images = images.map {
                    if (it.id == selectedImage.id) it.copy(locked = true) else it
                }
                imageActionId = null
                lockedHintId = null
                hasLocalChanges = true
            },
            onReplace = {
                replaceImageId = selectedImage.id
                imageActionId = null
                imagePicker.launch(arrayOf("image/*"))
            },
            onDelete = {
                images = images.filterNot { it.id == selectedImage.id }
                imageActionId = null
                hasLocalChanges = true
            },
            onDismiss = { imageActionId = null }
        )
    }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = {
                showSaveDialog = false
                afterSaveAction = AfterSaveAction.NONE
            },
            title = { Text(if (activeNoteId == 0L) "保存笔记" else "命名与分类") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    OutlinedTextField(
                        value = saveNameInput,
                        onValueChange = { saveNameInput = it },
                        label = { Text("笔记名") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("分类", style = MaterialTheme.typography.labelLarge)
                    NoteCategoryPicker(saveCategoryInput) { saveCategoryInput = it }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = saveNameInput.isNotBlank(),
                    onClick = {
                        saveCurrent(saveNameInput, saveCategoryInput)
                        showSaveDialog = false
                        when (afterSaveAction) {
                            AfterSaveAction.NEW -> {
                                resetDraft()
                                scope.launch { pagerState.animateScrollToPage(0) }
                            }
                            AfterSaveAction.OPEN -> pendingOpenNoteId?.let(::openNote)
                            AfterSaveAction.NONE -> Unit
                        }
                        pendingOpenNoteId = null
                        afterSaveAction = AfterSaveAction.NONE
                    }
                ) { Text("保存") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showSaveDialog = false
                    afterSaveAction = AfterSaveAction.NONE
                }) { Text("取消") }
            }
        )
    }

    if (showNewDialog) {
        AlertDialog(
            onDismissRequest = { showNewDialog = false },
            title = { Text("新建笔记") },
            text = { Text("是否先保存当前笔记？") },
            confirmButton = {
                TextButton(onClick = {
                    showNewDialog = false
                    openSaveDialog(AfterSaveAction.NEW)
                }) { Text("保存后新建") }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { showNewDialog = false }) { Text("取消") }
                    TextButton(onClick = {
                        showNewDialog = false
                        resetDraft()
                        scope.launch { pagerState.animateScrollToPage(0) }
                    }) { Text("不保存") }
                }
            }
        )
    }

    if (showOpenDialog) {
        AlertDialog(
            onDismissRequest = {
                showOpenDialog = false
                pendingOpenNoteId = null
            },
            title = { Text("打开笔记") },
            text = { Text("当前纸张有未保存修改，是否先保存？") },
            confirmButton = {
                TextButton(onClick = {
                    showOpenDialog = false
                    openSaveDialog(AfterSaveAction.OPEN)
                }) { Text("保存后打开") }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        showOpenDialog = false
                        pendingOpenNoteId = null
                    }) { Text("取消") }
                    TextButton(onClick = {
                        showOpenDialog = false
                        pendingOpenNoteId?.let(::openNote)
                        pendingOpenNoteId = null
                    }) { Text("不保存") }
                }
            }
        )
    }

    if (pendingDeleteNoteIds.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { pendingDeleteNoteIds = emptySet() },
            title = { Text(if (pendingDeleteNoteIds.size == 1) "删除纸张" else "批量删除纸张") },
            text = { Text("确定删除选中的 ${pendingDeleteNoteIds.size} 张纸吗？此操作无法撤销。") },
            confirmButton = {
                TextButton(onClick = {
                    val deletingIds = pendingDeleteNoteIds
                    onDeleteNotes(deletingIds)
                    if (activeNoteId in deletingIds) resetDraft()
                    selectedNoteIds = selectedNoteIds - deletingIds
                    pendingDeleteNoteIds = emptySet()
                    if (noteBatchMode && selectedNoteIds.isEmpty()) noteBatchMode = false
                }) { Text("删除") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteNoteIds = emptySet() }) { Text("取消") }
            }
        )
    }
}

@Composable
private fun NoteWorkspaceTabs(selectedPage: Int, onSelected: (Int) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(46.dp)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NoteWorkspaceTab("纸张", selectedPage == 0, Modifier.weight(1f)) { onSelected(0) }
        NoteWorkspaceTab("本子", selectedPage == 1, Modifier.weight(1f)) { onSelected(1) }
    }
}

@Composable
private fun NoteWorkspaceTab(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Bottom
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            color = if (selected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(9.dp))
        Box(
            Modifier
                .fillMaxWidth(0.62f)
                .height(2.dp)
                .background(
                    if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                    CircleShape
                )
        )
    }
}

@Composable
private fun NoteToolbar(
    activeToolMenu: NoteToolMenu?,
    strokes: List<InkStroke>,
    redoStrokes: List<InkStroke>,
    onText: () -> Unit,
    onFloatingText: () -> Unit,
    onPen: () -> Unit,
    onEraser: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onImage: () -> Unit,
    onGrid: () -> Unit,
    onBackground: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        IconButton(modifier = Modifier.weight(1f), onClick = onText) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .semantics { contentDescription = "正文文字" }
                    .border(
                        1.4.dp,
                        if (activeToolMenu == NoteToolMenu.TEXT) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurface,
                        MaterialTheme.shapes.extraSmall
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text("A", fontSize = 14.sp, lineHeight = 14.sp)
            }
        }
        IconButton(modifier = Modifier.weight(1f), onClick = onFloatingText) {
            Text(
                text = "[A]",
                fontSize = 15.sp,
                lineHeight = 15.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.semantics { contentDescription = "新增悬浮文本框" }
            )
        }
        IconButton(modifier = Modifier.weight(1f), onClick = onPen) {
            Icon(
                Icons.Outlined.Brush,
                contentDescription = "画笔",
                tint = if (activeToolMenu == NoteToolMenu.PEN) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        IconButton(modifier = Modifier.weight(1f), onClick = onEraser) {
            Icon(
                Icons.Outlined.AutoFixNormal,
                contentDescription = "橡皮擦",
                tint = if (activeToolMenu == NoteToolMenu.ERASER) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        IconButton(modifier = Modifier.weight(1f), enabled = strokes.isNotEmpty(), onClick = onUndo) {
            Icon(Icons.AutoMirrored.Outlined.Undo, contentDescription = "上一步")
        }
        IconButton(modifier = Modifier.weight(1f), enabled = redoStrokes.isNotEmpty(), onClick = onRedo) {
            Icon(Icons.AutoMirrored.Outlined.Redo, contentDescription = "下一步")
        }
        IconButton(modifier = Modifier.weight(1f), onClick = onImage) {
            Icon(Icons.Outlined.Image, contentDescription = "添加图片")
        }
        IconButton(modifier = Modifier.weight(1f), onClick = onGrid) {
            Icon(
                Icons.Outlined.GridOn,
                contentDescription = "网格显示",
                tint = if (activeToolMenu == NoteToolMenu.GRID) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        IconButton(modifier = Modifier.weight(1f), onClick = onBackground) {
            Icon(
                Icons.Outlined.Palette,
                contentDescription = "背景颜色",
                tint = if (activeToolMenu == NoteToolMenu.BACKGROUND) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun NoteBookPage(
    notes: List<NoteEntity>,
    activeNoteId: Long,
    batchMode: Boolean,
    selectedNoteIds: Set<Long>,
    onOpen: (Long) -> Unit,
    onDelete: (Long) -> Unit,
    onToggleSelected: (Long) -> Unit,
    onSelectAll: () -> Unit,
    onDeleteSelected: () -> Unit,
    onExitBatch: () -> Unit
) {
    Column(Modifier.fillMaxSize()) {
        if (batchMode) {
            val allSelected = notes.isNotEmpty() && selectedNoteIds.size == notes.size
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(checked = allSelected, onCheckedChange = { onSelectAll() })
                Text("全选", style = MaterialTheme.typography.labelLarge)
                Text(
                    "  ${selectedNoteIds.size}/${notes.size}",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelMedium
                )
                Spacer(Modifier.weight(1f))
                IconButton(enabled = selectedNoteIds.isNotEmpty(), onClick = onDeleteSelected) {
                    Icon(Icons.Outlined.Delete, contentDescription = "删除选中纸张")
                }
                IconButton(onClick = onExitBatch) {
                    Icon(Icons.Outlined.Close, contentDescription = "退出批量操作")
                }
            }
        }
        if (notes.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("暂无已保存笔记", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            return@Column
        }
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
        ) {
            items(notes, key = { it.id }) { note ->
                val category = NoteCategory.fromStored(note.category)
                val displayTitle = note.title.ifBlank {
                    note.content.lineSequence().firstOrNull { it.isNotBlank() }?.trim()?.take(24)
                        ?: "未命名笔记"
                }
                val excerpt = note.content.replace('\n', ' ').trim().take(42).ifBlank {
                    if (note.imagesJson != "[]") "图片笔记" else "空白纸张"
                }
                val timeText = if (note.createdAt == note.updatedAt) {
                    "创建 ${note.createdAt.format(noteTimeFormatter)}"
                } else {
                    "创建 ${note.createdAt.format(noteTimeFormatter)}  修改 ${note.updatedAt.format(noteTimeFormatter)}"
                }
                ListItem(
                    headlineContent = { Text(displayTitle, maxLines = 1) },
                    supportingContent = {
                        Column {
                            Text(excerpt, maxLines = 1, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                timeText,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    leadingContent = {
                        if (batchMode) {
                            Checkbox(
                                checked = note.id in selectedNoteIds,
                                onCheckedChange = { onToggleSelected(note.id) }
                            )
                        } else {
                            Icon(
                                imageVector = category.icon,
                                contentDescription = category.description,
                                tint = if (note.id == activeNoteId) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    trailingContent = if (batchMode) {
                        null
                    } else {
                        {
                            IconButton(onClick = { onDelete(note.id) }) {
                                Icon(Icons.Outlined.Delete, contentDescription = "删除纸张")
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (batchMode && note.id in selectedNoteIds) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                            } else if (!batchMode && note.id == activeNoteId) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                Color.Transparent
                            },
                            MaterialTheme.shapes.small
                        )
                        .clip(MaterialTheme.shapes.small)
                        .clickable {
                            if (batchMode) onToggleSelected(note.id) else onOpen(note.id)
                        }
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                )
            }
        }
    }
}

@Composable
private fun NoteCategoryPicker(selected: NoteCategory, onSelected: (NoteCategory) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        NoteCategory.entries.forEach { category ->
            IconButton(
                onClick = { onSelected(category) },
                modifier = Modifier
                    .size(48.dp)
                    .background(
                        if (selected == category) MaterialTheme.colorScheme.primaryContainer
                        else Color.Transparent,
                        MaterialTheme.shapes.small
                    )
            ) {
                Icon(
                    imageVector = category.icon,
                    contentDescription = category.description,
                    tint = if (selected == category) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ImageActionDialog(
    image: NoteImageItem,
    onUpdate: (NoteImageItem) -> Unit,
    onLock: () -> Unit,
    onReplace: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("图片设置") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("图幅", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ImageSettingChoice("全铺", image.width > 0.9f, Modifier.weight(1f)) {
                        onUpdate(image.copy(width = 1f, x = 0f))
                    }
                    ImageSettingChoice(
                        "2/3版",
                        image.width in 0.58f..0.78f,
                        Modifier.weight(1f)
                    ) {
                        onUpdate(image.copy(width = 2f / 3f, x = image.x.coerceIn(0f, 1f / 3f)))
                    }
                    ImageSettingChoice("1/2版", image.width <= 0.58f, Modifier.weight(1f)) {
                        onUpdate(image.copy(width = 0.5f, x = image.x.coerceIn(0f, 0.5f)))
                    }
                }
                Text("布局", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ImageSettingChoice(
                        "衬于文字下方",
                        image.layout == NoteImageLayout.BEHIND_TEXT,
                        Modifier.weight(1f)
                    ) { onUpdate(image.copy(layout = NoteImageLayout.BEHIND_TEXT)) }
                    ImageSettingChoice(
                        "浮于文字上方（默认）",
                        image.layout == NoteImageLayout.ABOVE_TEXT,
                        Modifier.weight(1f)
                    ) { onUpdate(image.copy(layout = NoteImageLayout.ABOVE_TEXT)) }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End
                ) {
                    Text("锁定图片", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    IconButton(onClick = onLock) {
                        Icon(Icons.Outlined.Lock, contentDescription = "锁定图片")
                    }
                }
            }
        },
        confirmButton = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onDelete) {
                    Icon(Icons.Outlined.Delete, contentDescription = "删除图片")
                }
                TextButton(onClick = onReplace) { Text("替换") }
                TextButton(onClick = onDismiss) { Text("完成") }
            }
        }
    )
}

@Composable
private fun ImageSettingChoice(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(38.dp)
            .background(
                if (selected) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceVariant,
                MaterialTheme.shapes.extraSmall
            )
            .border(
                1.dp,
                if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.outlineVariant,
                MaterialTheme.shapes.extraSmall
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private enum class AfterSaveAction { NONE, NEW, OPEN }

private enum class NoteToolMenu { TEXT, PEN, ERASER, GRID, BACKGROUND }

private enum class NoteGridType { NONE, LINES, DOTS, GRID }

private enum class NoteImageLayout { BEHIND_TEXT, ABOVE_TEXT }

private enum class NoteCategory(
    val stored: String,
    val description: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    STAR("STAR", "星标分类", Icons.Outlined.Star),
    TRIANGLE("TRIANGLE", "三角分类", Icons.Outlined.ChangeHistory),
    SQUARE("SQUARE", "方框分类", Icons.Outlined.CheckBoxOutlineBlank);

    companion object {
        fun fromStored(value: String): NoteCategory {
            return entries.firstOrNull { it.stored == value } ?: SQUARE
        }
    }
}

private data class NoteTextFormatting(
    val bold: Boolean = false,
    val italic: Boolean = false,
    val underline: Boolean = false,
    val strikethrough: Boolean = false,
    val colorArgb: Int? = null,
    val gridType: NoteGridType = NoteGridType.NONE
)

private data class NoteImageItem(
    val id: String,
    val uri: String,
    val x: Float,
    val y: Float,
    val width: Float,
    val layout: NoteImageLayout,
    val locked: Boolean
)

private data class FloatingTextItem(
    val id: String,
    val text: String,
    val x: Float,
    val y: Float,
    val borderVisible: Boolean
)

private data class InkPoint(val x: Float, val y: Float)

private data class InkStroke(
    val points: List<InkPoint>,
    val colorArgb: Int,
    val width: Float,
    val eraser: Boolean
)

@Composable
private fun GridToolMenu(selected: NoteGridType, onSelected: (NoteGridType) -> Unit) {
    val options = listOf(
        Triple(NoteGridType.NONE, Icons.Outlined.Block, "无网格"),
        Triple(NoteGridType.LINES, Icons.Outlined.HorizontalRule, "横线"),
        Triple(NoteGridType.DOTS, Icons.Outlined.Grain, "点阵"),
        Triple(NoteGridType.GRID, Icons.Outlined.GridOn, "网格")
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        options.forEach { (type, icon, description) ->
            FormatIconButton(icon, description, selected == type) { onSelected(type) }
        }
    }
}

@Composable
private fun BackgroundToolMenu(selected: Int, onSelected: (Int) -> Unit) {
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items(noteBackgrounds.size) { index ->
            val color = noteBackgrounds[index]
            ColorSwatch(color, selected == color) { onSelected(color) }
        }
    }
}

@Composable
private fun NoteGridCanvas(
    type: NoteGridType,
    color: Color,
    rowHeightPx: Float,
    insetPx: Float,
    modifier: Modifier = Modifier
) {
    if (type == NoteGridType.NONE) return
    Canvas(modifier) {
        val stroke = 1.dp.toPx()
        val dotRadius = 1.15.dp.toPx()
        val right = size.width - insetPx
        val bottom = size.height - insetPx

        if (type == NoteGridType.LINES || type == NoteGridType.GRID) {
            var y = insetPx + rowHeightPx
            while (y <= bottom) {
                drawLine(color, Offset(insetPx, y), Offset(right, y), strokeWidth = stroke)
                y += rowHeightPx
            }
        }
        if (type == NoteGridType.GRID) {
            var x = insetPx
            while (x <= right) {
                drawLine(color, Offset(x, insetPx), Offset(x, bottom), strokeWidth = stroke)
                x += rowHeightPx
            }
        }
        if (type == NoteGridType.DOTS) {
            var y = insetPx + rowHeightPx
            while (y <= bottom) {
                var x = insetPx
                while (x <= right) {
                    drawCircle(color, dotRadius, Offset(x, y))
                    x += rowHeightPx
                }
                y += rowHeightPx
            }
        }
    }
}

@Composable
private fun TextFormatMenu(
    formatting: NoteTextFormatting,
    onFormattingChange: (NoteTextFormatting) -> Unit
) {
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 3.dp),
        contentPadding = PaddingValues(horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        item {
            FormatIconButton(Icons.Outlined.FormatBold, "加粗", formatting.bold) {
                onFormattingChange(formatting.copy(bold = !formatting.bold))
            }
        }
        item {
            FormatIconButton(Icons.Outlined.FormatItalic, "倾斜", formatting.italic) {
                onFormattingChange(formatting.copy(italic = !formatting.italic))
            }
        }
        item {
            FormatIconButton(Icons.Outlined.FormatUnderlined, "下划线", formatting.underline) {
                onFormattingChange(formatting.copy(underline = !formatting.underline))
            }
        }
        item {
            FormatIconButton(
                Icons.Outlined.FormatStrikethrough,
                "中划线",
                formatting.strikethrough
            ) {
                onFormattingChange(formatting.copy(strikethrough = !formatting.strikethrough))
            }
        }
        penColors.forEach { color ->
            item {
                ColorSwatch(color, formatting.colorArgb == color) {
                    onFormattingChange(formatting.copy(colorArgb = color))
                }
            }
        }
    }
}

@Composable
private fun FormatIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    IconButton(onClick = onClick) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = if (selected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun PenToolMenu(
    penArgb: Int,
    penWidth: Float,
    onColorChange: (Int) -> Unit,
    onWidthChange: (Float) -> Unit
) {
    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 3.dp),
        contentPadding = PaddingValues(horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        penColors.forEach { color ->
            item { ColorSwatch(color, penArgb == color) { onColorChange(color) } }
        }
        item {
            Slider(
                value = penWidth,
                onValueChange = onWidthChange,
                valueRange = 1f..16f,
                modifier = Modifier.width(132.dp)
            )
        }
    }
}

@Composable
private fun EraserToolMenu(width: Float, onWidthChange: (Float) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(Icons.Outlined.AutoFixNormal, contentDescription = null)
        Slider(
            value = width,
            onValueChange = onWidthChange,
            valueRange = 8f..64f,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun ColorSwatch(color: Int, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .padding(horizontal = 2.dp)
            .size(26.dp)
            .background(Color(color), MaterialTheme.shapes.extraSmall)
            .then(
                if (selected) {
                    Modifier.border(2.dp, MaterialTheme.colorScheme.primary, MaterialTheme.shapes.extraSmall)
                } else {
                    Modifier.border(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant,
                        MaterialTheme.shapes.extraSmall
                    )
                }
            )
            .clickable(onClick = onClick)
    )
}

private object NoteTextFormattingCodec {
    fun encode(formatting: NoteTextFormatting): String {
        return JSONObject()
            .put("bold", formatting.bold)
            .put("italic", formatting.italic)
            .put("underline", formatting.underline)
            .put("strikethrough", formatting.strikethrough)
            .put("gridType", formatting.gridType.name)
            .apply { formatting.colorArgb?.let { put("color", it) } }
            .toString()
    }

    fun decode(json: String): NoteTextFormatting {
        return runCatching {
            val value = JSONObject(json)
            NoteTextFormatting(
                bold = value.optBoolean("bold", false),
                italic = value.optBoolean("italic", false),
                underline = value.optBoolean("underline", false),
                strikethrough = value.optBoolean("strikethrough", false),
                colorArgb = if (value.has("color") && !value.isNull("color")) {
                    value.getInt("color")
                } else {
                    null
                },
                gridType = value.optString("gridType")
                    .let { runCatching { NoteGridType.valueOf(it) }.getOrNull() }
                    ?: NoteGridType.NONE
            )
        }.getOrDefault(NoteTextFormatting())
    }
}

private object NoteImageCodec {
    fun encode(images: List<NoteImageItem>): String {
        val array = JSONArray()
        images.forEach { image ->
            array.put(
                JSONObject()
                    .put("id", image.id)
                    .put("uri", image.uri)
                    .put("x", image.x)
                    .put("y", image.y)
                    .put("width", image.width)
                    .put("layout", image.layout.name)
                    .put("locked", image.locked)
            )
        }
        return array.toString()
    }

    fun decode(json: String, legacyUri: String?): List<NoteImageItem> {
        val decoded = runCatching {
            val array = JSONArray(json)
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.getJSONObject(index)
                    val uri = item.optString("uri")
                    if (uri.isNotBlank()) {
                        add(
                            NoteImageItem(
                                id = item.optString("id").ifBlank { "image-$index" },
                                uri = uri,
                                x = item.optDouble("x", 0.0).toFloat().coerceIn(0f, 1f),
                                y = item.optDouble("y", 0.0).toFloat().coerceIn(0f, 0.88f),
                                width = item.optDouble("width", 1.0).toFloat().coerceIn(0.5f, 1f),
                                layout = if (item.optString("layout") == "BEHIND_TEXT") {
                                    NoteImageLayout.BEHIND_TEXT
                                } else {
                                    NoteImageLayout.ABOVE_TEXT
                                },
                                locked = item.optBoolean("locked", false)
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
        if (decoded.isNotEmpty() || legacyUri.isNullOrBlank()) return decoded
        return listOf(
            NoteImageItem(
                id = "legacy-image",
                uri = legacyUri,
                x = 0f,
                y = 0f,
                width = 1f,
                layout = NoteImageLayout.ABOVE_TEXT,
                locked = false
            )
        )
    }
}

private object FloatingTextCodec {
    fun encode(items: List<FloatingTextItem>): String {
        return JSONArray().apply {
            items.forEach { item ->
                put(
                    JSONObject()
                        .put("id", item.id)
                        .put("text", item.text)
                        .put("x", item.x)
                        .put("y", item.y)
                        .put("borderVisible", item.borderVisible)
                )
            }
        }.toString()
    }

    fun decode(json: String): List<FloatingTextItem> {
        return runCatching {
            val array = JSONArray(json)
            buildList {
                for (index in 0 until array.length()) {
                    val value = array.getJSONObject(index)
                    add(
                        FloatingTextItem(
                            id = value.optString("id").ifBlank { "floating-$index" },
                            text = value.optString("text"),
                            x = value.optDouble("x", 0.08).toFloat().coerceIn(0f, 0.9f),
                            y = value.optDouble("y", 0.1).toFloat().coerceIn(0f, 0.9f),
                            borderVisible = value.optBoolean("borderVisible", true)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}

private fun Offset.normalized(size: IntSize): InkPoint {
    return InkPoint(
        x = (x / max(size.width, 1)).coerceIn(0f, 1f),
        y = (y / max(size.height, 1)).coerceIn(0f, 1f)
    )
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawStroke(stroke: InkStroke) {
    val points = stroke.points.map { Offset(it.x * size.width, it.y * size.height) }
    val color = Color(stroke.colorArgb)
    val blendMode = if (stroke.eraser) BlendMode.Clear else BlendMode.SrcOver
    if (points.size == 1) {
        drawCircle(color, stroke.width / 2, points.first(), blendMode = blendMode)
        return
    }
    val path = Path().apply {
        moveTo(points.first().x, points.first().y)
        points.drop(1).forEach { lineTo(it.x, it.y) }
    }
    drawPath(
        path = path,
        color = color,
        style = Stroke(width = stroke.width, cap = StrokeCap.Round, join = StrokeJoin.Round),
        blendMode = blendMode
    )
}

private object InkCodec {
    fun encode(strokes: List<InkStroke>): String {
        val array = JSONArray()
        strokes.forEach { stroke ->
            val points = JSONArray()
            stroke.points.forEach { point -> points.put(JSONArray().put(point.x).put(point.y)) }
            array.put(
                JSONObject()
                    .put("points", points)
                    .put("color", stroke.colorArgb)
                    .put("width", stroke.width)
                    .put("eraser", stroke.eraser)
            )
        }
        return array.toString()
    }

    fun decode(json: String): List<InkStroke> {
        return runCatching {
            val array = JSONArray(json)
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.getJSONObject(index)
                    val pointsJson = item.getJSONArray("points")
                    val points = buildList {
                        for (pointIndex in 0 until pointsJson.length()) {
                            val point = pointsJson.getJSONArray(pointIndex)
                            add(InkPoint(point.getDouble(0).toFloat(), point.getDouble(1).toFloat()))
                        }
                    }
                    if (points.isNotEmpty()) {
                        add(
                            InkStroke(
                                points = points,
                                colorArgb = item.optInt("color", penColors.first()),
                                width = item.optDouble("width", 4.0).toFloat(),
                                eraser = item.optBoolean("eraser", false)
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }
}

@Composable
private fun rememberImageBitmap(uri: String): ImageBitmap? {
    val context = LocalContext.current
    val image by produceState<ImageBitmap?>(initialValue = null, uri) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openInputStream(android.net.Uri.parse(uri))
                    ?.use(BitmapFactory::decodeStream)
                    ?.asImageBitmap()
            }.getOrNull()
        }
    }
    return image
}
