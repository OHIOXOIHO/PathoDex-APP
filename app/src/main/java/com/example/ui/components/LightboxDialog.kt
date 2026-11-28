package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.model.DiseaseImage
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.EmeraldLearnedDark
import com.example.ui.theme.MedicalCyanDark
import com.example.ui.theme.PdShapes
import com.example.ui.theme.PdSize
import com.example.ui.theme.PdSpacing
import com.example.ui.theme.PdType
import kotlinx.coroutines.launch

@Composable
fun LightboxDialog(
    images: List<DiseaseImage>,
    initialIndex: Int = 0,
    onDismiss: () -> Unit
) {
    if (images.isEmpty()) return

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val safeStart = initialIndex.coerceIn(0, images.lastIndex)
    val pagerState = rememberPagerState(initialPage = safeStart, pageCount = { images.size })

    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(pagerState.currentPage) {
        scale = 1f
        offsetX = 0f
        offsetY = 0f
    }

    val currentImage = images[pagerState.currentPage]
    val (captionFa, captionEn) = currentImage.parsedCaption

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.96f))
                .testTag("lightbox_container")
        ) {
            // نوار بالا: نوع تصویر، شمارنده و دکمه بستن
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = PdSpacing.lg, vertical = PdSpacing.sm),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(PdSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = PdShapes.sm,
                        color = Color.White.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = currentImage.typeLabelFa,
                            fontSize = PdType.sp11,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = PdSpacing.sm, vertical = PdSpacing.xs)
                        )
                    }
                    if (images.size > 1) {
                        Surface(
                            shape = PdShapes.sm,
                            color = CrimsonPrimary.copy(alpha = 0.85f)
                        ) {
                            Text(
                                text = "${pagerState.currentPage + 1} از ${images.size}",
                                fontSize = PdType.sp11,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = PdSpacing.sm, vertical = PdSpacing.xs)
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(PdSize.touchTarget)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.18f))
                        .testTag("lightbox_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "بستن تصویر",
                        tint = Color.White,
                        modifier = Modifier.size(PdSize.iconLg)
                    )
                }
            }

            // بخش میانی تصویر: سهم وزن دارد تا با باز شدن متن منبع، تصویر و توضیح روی هم نیفتند
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                HorizontalPager(
                    state = pagerState,
                    userScrollEnabled = scale <= 1.02f,
                    modifier = Modifier.fillMaxSize()
                ) { page ->
                    val img = images[page]
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(img.resolvedUrl)
                            .crossfade(true)
                            .build(),
                        contentDescription = img.caption ?: "نمای بزرگنمایی پاتوژن",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = PdSpacing.md, vertical = PdSpacing.xs)
                            .graphicsLayer(
                                scaleX = scale.coerceIn(1f, 4f),
                                scaleY = scale.coerceIn(1f, 4f),
                                translationX = offsetX,
                                translationY = offsetY
                            )
                            .pointerInput(page) {
                                detectTapGestures(
                                    onDoubleTap = {
                                        if (scale > 1.2f) {
                                            scale = 1f
                                            offsetX = 0f
                                            offsetY = 0f
                                        } else {
                                            scale = 2.4f
                                        }
                                    }
                                )
                            }
                            .pointerInput(page) {
                                awaitEachGesture {
                                    awaitFirstDown(requireUnconsumed = false)
                                    do {
                                        val event = awaitPointerEvent()
                                        val pointerCount = event.changes.count { it.pressed }
                                        if (pointerCount >= 2 || scale > 1.02f) {
                                            val zoomChange = event.calculateZoom()
                                            val panChange = event.calculatePan()
                                            val nextScale = (scale * zoomChange).coerceIn(1f, 4f)
                                            scale = nextScale
                                            if (nextScale > 1.02f) {
                                                offsetX += panChange.x
                                                offsetY += panChange.y
                                            } else {
                                                offsetX = 0f
                                                offsetY = 0f
                                            }
                                            event.changes.forEach {
                                                if (it.positionChanged()) it.consume()
                                            }
                                        }
                                    } while (event.changes.any { it.pressed })
                                }
                            }
                    )
                }

                // دکمه‌های ثابت پیمایش بین تصاویر
                if (images.size > 1) {
                    if (pagerState.currentPage > 0) {
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .padding(start = PdSpacing.sm)
                                .size(40.dp)
                                .clip(CircleShape)
                                .clickable {
                                    coroutineScope.launch {
                                        pagerState.animateScrollToPage(pagerState.currentPage - 1)
                                    }
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "عکس قبلی",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    if (pagerState.currentPage < images.lastIndex) {
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .padding(end = PdSpacing.sm)
                                .size(40.dp)
                                .clip(CircleShape)
                                .clickable {
                                    coroutineScope.launch {
                                        pagerState.animateScrollToPage(pagerState.currentPage + 1)
                                    }
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = "عکس بعدی",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }

            // پنل شناسنامه، زیرنویس و لینک منبع علمی در پایین (همیشه قابل‌مشاهده و پیمایش)
            if (currentImage.hasMetadata) {
                Surface(
                    shape = PdShapes.lg,
                    color = Color(0xFF111827).copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = PdSpacing.md, vertical = PdSpacing.sm)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 190.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(PdSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(PdSpacing.xs)
                    ) {
                        if (captionFa.isNotBlank()) {
                            Text(
                                text = captionFa,
                                fontSize = PdType.sp12_5,
                                lineHeight = PdType.sp18,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }

                        if (captionEn.isNotBlank()) {
                            if (captionFa.isNotBlank()) {
                                HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                            }
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(PdSpacing.xs)
                            ) {
                                Surface(
                                    shape = PdShapes.xs,
                                    color = Color.White.copy(alpha = 0.15f)
                                ) {
                                    Text(
                                        text = "EN",
                                        fontSize = PdType.sp9_5,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                                PdLtrText(
                                    text = captionEn,
                                    fontSize = PdType.sp11,
                                    color = Color(0xFFCBD5E1),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        if (!currentImage.attribution.isNullOrBlank() || currentImage.hasValidSourceUrl) {
                            HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (!currentImage.attribution.isNullOrBlank()) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(PdSpacing.xs)
                                    ) {
                                        Icon(
                                            imageVector = if (currentImage.isFreeLicense) Icons.Default.VerifiedUser else Icons.Default.CameraAlt,
                                            contentDescription = null,
                                            tint = if (currentImage.isFreeLicense) EmeraldLearnedDark else Color(0xFF94A3B8),
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = currentImage.attribution,
                                            fontSize = PdType.sp10_5,
                                            color = Color(0xFFCBD5E1),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                } else {
                                    Spacer(Modifier.weight(1f))
                                }

                                if (currentImage.hasValidSourceUrl) {
                                    Spacer(Modifier.width(PdSpacing.sm))
                                    Surface(
                                        shape = PdShapes.sm,
                                        color = MedicalCyanDark.copy(alpha = 0.18f),
                                        modifier = Modifier
                                            .clip(PdShapes.sm)
                                            .clickable {
                                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(currentImage.source))
                                                context.startActivity(intent)
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = PdSpacing.sm, vertical = PdSpacing.xs),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(PdSpacing.xs)
                                        ) {
                                            Text(
                                                text = "منبع علمی",
                                                fontSize = PdType.sp10_5,
                                                fontWeight = FontWeight.Bold,
                                                color = MedicalCyanDark
                                            )
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                                contentDescription = "مشاهده منبع",
                                                tint = MedicalCyanDark,
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                Spacer(Modifier.navigationBarsPadding().height(PdSpacing.sm))
            }
        }
    }
}
