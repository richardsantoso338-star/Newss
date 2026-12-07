package id.hpdealfinder.ui.components

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import id.hpdealfinder.data.MallHuntConstants
import id.hpdealfinder.data.StockStatus
import id.hpdealfinder.data.local.PromoItem
import id.hpdealfinder.ui.glasmio.GlasmioGroupedSection
import id.hpdealfinder.ui.glasmio.GlasmioSectionDivider
import id.hpdealfinder.ui.glasmio.GlasmioTheme
import id.hpdealfinder.ui.theme.LocalMallHuntColors

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PromoDetailSheet(
    item: PromoItem,
    onDismiss: () -> Unit,
    onToggleSave: () -> Unit,
    onDeleteSaved: () -> Unit,
    onUpdateStock: (StockStatus) -> Unit,
    onOpenSource: (String) -> Unit,
    onOpenInAppThreads: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val semantic = LocalMallHuntColors.current
    val glassColors = GlasmioTheme.colors

    BackHandler(onBack = onDismiss)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = glassColors.groupedBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 30.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Author row (Threads header)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                ThreadsAuthorAvatar(
                    avatarUrl = item.authorAvatarUrl,
                    handle = item.authorHandle,
                    size = 42.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = item.authorHandle.ifBlank { "@threads" },
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = glassColors.content
                        )
                        if (item.isAuthorVerified) {
                            Icon(
                                imageVector = Icons.Filled.Verified,
                                contentDescription = "Terverifikasi",
                                tint = semantic.verifiedBlue,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                    Text(
                        text = MallHuntConstants.formatRelativeTimeWib(item.eventTimestampMillis),
                        style = MaterialTheme.typography.labelSmall,
                        color = glassColors.secondaryContent
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DealTemperatureBadge(item = item)
                LikesBadge(likeCount = item.likeCount)
                ValidityBadge(item.validityStatus)
                EffortBadge(item.effortLevel)
                PillBadge(
                    text = item.kategori.label,
                    bgColor = MaterialTheme.colorScheme.surfaceVariant,
                    textColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (item.relevanceScore > 0) {
                    PillBadge(
                        text = "Relevansi ${item.relevanceScore}%",
                        bgColor = semantic.reviewBg,
                        textColor = semantic.reviewText
                    )
                }
                StockBadge(item.statusStok)
            }

            Text(
                text = item.namaEvent,
                style = MaterialTheme.typography.headlineSmall,
                color = glassColors.content
            )

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = semantic.freeBg,
                border = BorderStroke(0.8.dp, semantic.freeText.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CardGiftcard,
                        contentDescription = "Barang Gratis",
                        tint = semantic.freeText
                    )
                    Column {
                        Text(
                            text = "Barang / Benefit Gratis",
                            style = MaterialTheme.typography.labelSmall,
                            color = semantic.freeText
                        )
                        Text(
                            text = item.freeItem,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = semantic.freeText
                        )
                    }
                }
            }

            // Full Threads Media (Photos + Video Player)
            if (item.imageUrls.isNotEmpty() || !item.videoUrl.isNullOrBlank()) {
                PromoMediaPreview(
                    imageUrls = item.imageUrls,
                    videoUrl = item.videoUrl,
                    promoId = "detail_${item.id}",
                    mediaHeight = 230.dp,
                    allowInlineVideoToggle = false
                )
            }

            if (item.ringkasan.isNotBlank()) {
                Text(
                    text = item.ringkasan,
                    style = MaterialTheme.typography.bodyLarge,
                    color = glassColors.content
                )
            }

            if (item.detectedCapabilities.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Konteks Terdeteksi (AI Lokal)",
                        style = MaterialTheme.typography.labelMedium,
                        color = glassColors.secondaryContent
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        item.detectedCapabilities.forEach { cap ->
                            PillBadge(
                                text = capabilityLabel(cap),
                                bgColor = MaterialTheme.colorScheme.surfaceVariant,
                                textColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Full claim checklist inside Glasmio grouped section
            GlasmioGroupedSection(title = "Syarat & Cara Klaim") {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item.syaratKlaim.forEachIndexed { idx, step ->
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                tint = glassColors.accent,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(18.dp)
                            )
                            Text(
                                text = "${idx + 1}. $step",
                                style = MaterialTheme.typography.bodyMedium,
                                color = glassColors.content
                            )
                        }
                    }
                }
            }

            if (!item.authorReplyNote.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = glassColors.elevatedBackground,
                    border = BorderStroke(0.6.dp, glassColors.separator),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "↳ Balasan pembuat thread: ${item.authorReplyNote}",
                        style = MaterialTheme.typography.bodySmall,
                        color = glassColors.secondaryContent,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // Metadata in iOS / Glasmio grouped table
            GlasmioGroupedSection(title = "Detail Info Promo") {
                DetailLine("Lokasi / Platform", "${item.namaMall} (${item.kotaLokasi})")
                GlasmioSectionDivider()
                DetailLine("Waktu Muncul", MallHuntConstants.formatExactAppearanceWib(item.eventTimestampMillis))
                GlasmioSectionDivider()
                DetailLine("Interaksi Threads", "${item.likeCount} like · ${item.replyCount} balasan · ${item.repostCount} repost")
                GlasmioSectionDivider()
                DetailLine("Periode Promo", "${item.periodeTeks} (Mulai: ${item.tanggalMulai} · Batas: ${item.tanggalBerakhir})")
                GlasmioSectionDivider()
                DetailLine("Batas Kuota", item.kuotaInfo)
                GlasmioSectionDivider()
                DetailLine("Status AI", "${item.aiSourceLabel} (Skor relevansi ${item.relevanceScore}%)")
                GlasmioSectionDivider()
                if (item.isSaved) {
                    val remDays = MallHuntConstants.remainingSavedDays(item.expiresAtMillis)
                    DetailLine("Masa Simpan", "Auto-hapus dalam $remDays hari (maks. 14 hari sejak disimpan)")
                } else {
                    val feedRem = MallHuntConstants.remainingFeedDays(item.eventTimestampMillis)
                    DetailLine("Kesegaran Feed", "Tampil di feed maksimal $feedRem hari lagi (batas 7 hari)")
                }
            }

            if (item.namaMall != "Cek Sumber" && item.namaMall != "Lokasi tidak disebutkan") {
                OutlinedButton(
                    onClick = {
                        val mapsUrl = "https://www.google.com/maps/search/?api=1&query=${Uri.encode("${item.namaMall} ${item.kotaLokasi}")}"
                        onOpenSource(mapsUrl)
                    },
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .testTag("detail_open_maps")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.LocationOn,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("Rute Google Maps (${item.namaMall})")
                }
            }

            // Stock quick update
            Text(
                text = "Update Status Stok di Lokasi",
                style = MaterialTheme.typography.titleSmall,
                color = glassColors.content
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = { onUpdateStock(StockStatus.TERSEDIA) },
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("detail_stock_ada")
                ) {
                    Text("Tersedia")
                }
                OutlinedButton(
                    onClick = { onUpdateStock(StockStatus.HABIS) },
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .testTag("detail_stock_habis")
                ) {
                    Text("Stok Habis")
                }
            }

            if (item.sourceLinks.isNotEmpty()) {
                Text(
                    text = "Buka Postingan Threads Asli (${item.sourceLinks.size})",
                    style = MaterialTheme.typography.titleSmall,
                    color = glassColors.content
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    item.sourceLinks.forEachIndexed { idx, src ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedButton(
                                onClick = { onOpenInAppThreads(src.url) },
                                shape = CircleShape,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .testTag("detail_source_inapp_$idx")
                            ) {
                                Text(text = "Buka di APK", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { onOpenSource(src.url) },
                                shape = CircleShape,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .testTag("detail_source_$idx")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.size(6.dp))
                                Text(text = "App Threads", maxLines = 1)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = onToggleSave,
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("detail_toggle_save")
                ) {
                    Icon(
                        imageVector = if (item.isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(if (item.isSaved) "Tersimpan (14 hr)" else "Simpan Ringkasan")
                }

                if (item.isSaved) {
                    OutlinedButton(
                        onClick = onDeleteSaved,
                        shape = CircleShape,
                        modifier = Modifier
                            .height(50.dp)
                            .testTag("detail_delete_saved")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Hapus Ringkasan"
                        )
                    }
                }
            }
        }
    }
}

private fun capabilityLabel(code: String): String = when (code) {
    "AI_TERDETEKSI" -> "AI Muncul Saat Ini"
    "MEDIA_SOSIAL" -> "Postingan Media Sosial"
    "BARANG_GRATIS" -> "Barang Gratis / Hibah"
    "MAKANAN_MINUMAN_GRATIS" -> "Makanan & Minuman Gratis"
    "GIVEAWAY_HADIAH" -> "Giveaway & Hadiah"
    "VOUCHER_CASHBACK" -> "Voucher & Cashback"
    "DISKON_TERSEMBUNYI" -> "Diskon & Promo Tersembunyi"
    "EVENT_MALL_GRATIS" -> "Event Gratis di Mall"
    "SAMPEL_PRODUK" -> "Sampel Produk"
    else -> code.replace('_', ' ')
}

@Composable
private fun DetailLine(label: String, value: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = GlasmioTheme.colors.secondaryContent
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = GlasmioTheme.colors.content
        )
    }
}
