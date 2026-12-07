package id.hpdealfinder.ui

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import id.hpdealfinder.data.EffortLevel
import id.hpdealfinder.data.MallHuntConstants
import id.hpdealfinder.data.SortMode
import id.hpdealfinder.data.StockStatus
import id.hpdealfinder.data.ai.AiProviderId
import id.hpdealfinder.data.ai.LocalModelStatus
import id.hpdealfinder.data.local.PromoItem
import androidx.compose.material.icons.filled.AutoAwesome
import id.hpdealfinder.R
import id.hpdealfinder.ui.components.AddManualSheet
import id.hpdealfinder.ui.components.AiChatbotSheet
import id.hpdealfinder.ui.components.AiSettingsSheet
import id.hpdealfinder.ui.components.AssemblePixelStageOverlay
import id.hpdealfinder.ui.components.PromoCard
import id.hpdealfinder.ui.components.PromoDetailSheet
import id.hpdealfinder.ui.components.SourceCodeExportDialog
import id.hpdealfinder.ui.components.ThreadsInAppBrowserDialog
import id.hpdealfinder.ui.glasmio.GlasmioBackdropHost
import id.hpdealfinder.ui.glasmio.GlasmioFloatingBottomBar
import id.hpdealfinder.ui.glasmio.GlasmioNavItem
import id.hpdealfinder.ui.glasmio.GlasmioPillSurface
import id.hpdealfinder.ui.glasmio.GlasmioSearchBar
import id.hpdealfinder.ui.glasmio.GlasmioSegmentedControl
import id.hpdealfinder.ui.glasmio.GlasmioTheme
import id.hpdealfinder.ui.glasmio.glasmioGlassSurface
import id.hpdealfinder.ui.theme.LocalMallHuntColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MallHuntApp(viewModel: RadarViewModel) {
    val state by viewModel.screenState.collectAsStateWithLifecycle()
    val modelStatus by viewModel.modelStatus.collectAsStateWithLifecycle()
    val syncState by viewModel.syncState.collectAsStateWithLifecycle()
    val manualState by viewModel.manualState.collectAsStateWithLifecycle()
    val selectedPromo by viewModel.selectedPromo.collectAsStateWithLifecycle()
    val showAddSheet by viewModel.showAddSheet.collectAsStateWithLifecycle()
    val showSettingsSheet by viewModel.showSettingsSheet.collectAsStateWithLifecycle()
    val showCodeExportDialog by viewModel.showCodeExportDialog.collectAsStateWithLifecycle()
    val showChatbotSheet by viewModel.showChatbotSheet.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val chatbotState by viewModel.chatbotState.collectAsStateWithLifecycle()
    val threadsBrowserRequest by viewModel.threadsBrowserRequest.collectAsStateWithLifecycle()
    val sharedDraftText by viewModel.sharedDraftText.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val density = LocalDensity.current
    val semantic = LocalMallHuntColors.current
    val glassColors = GlasmioTheme.colors

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    if (state.activeTab != AppTab.ALL &&
        selectedPromo == null &&
        !showAddSheet &&
        !showSettingsSheet &&
        !showCodeExportDialog &&
        !showChatbotSheet &&
        threadsBrowserRequest == null
    ) {
        BackHandler {
            viewModel.selectTab(AppTab.ALL)
        }
    }

    val openExternalUrl: (String) -> Unit = { url ->
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Exception) {
            Toast.makeText(context, "Tidak dapat membuka tautan", Toast.LENGTH_SHORT).show()
        }
    }

    val destinations = remember(
        state.totalFeedCount,
        state.mallCount,
        state.promoCount,
        state.gratisanCount,
        state.aiCount,
        state.totalSavedCount
    ) {
        listOf(
            GlasmioNavItem(
                tab = AppTab.ALL,
                label = "Semua",
                selectedIcon = Icons.Filled.Public,
                unselectedIcon = Icons.Outlined.Public,
                count = state.totalFeedCount,
                testTag = "nav_tab_all"
            ),
            GlasmioNavItem(
                tab = AppTab.MALL,
                label = "Mall",
                selectedIcon = Icons.Filled.Storefront,
                unselectedIcon = Icons.Outlined.Storefront,
                count = state.mallCount,
                testTag = "nav_tab_mall"
            ),
            GlasmioNavItem(
                tab = AppTab.PROMO,
                label = "Promo",
                selectedIcon = Icons.Filled.LocalOffer,
                unselectedIcon = Icons.Outlined.LocalOffer,
                count = state.promoCount,
                testTag = "nav_tab_promo"
            ),
            GlasmioNavItem(
                tab = AppTab.GRATISAN,
                label = "Gratis",
                selectedIcon = Icons.Filled.CardGiftcard,
                unselectedIcon = Icons.Outlined.CardGiftcard,
                count = state.gratisanCount,
                testTag = "nav_tab_gratisan"
            ),
            GlasmioNavItem(
                tab = AppTab.AI,
                label = "AI",
                selectedIcon = Icons.Filled.AutoAwesome,
                unselectedIcon = Icons.Outlined.AutoAwesome,
                count = state.aiCount,
                testTag = "nav_tab_ai"
            ),
            GlasmioNavItem(
                tab = AppTab.SAVED,
                label = "Simpan",
                selectedIcon = Icons.Filled.Bookmark,
                unselectedIcon = Icons.Outlined.BookmarkBorder,
                count = state.totalSavedCount,
                testTag = "nav_tab_saved"
            )
        )
    }

    var headerHeightPx by remember { mutableIntStateOf(0) }
    val headerHeightDp: Dp = with(density) { headerHeightPx.toDp() }
    val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val useRail = maxWidth >= 600.dp
        val railWidthOffset = if (useRail) 84.dp else 0.dp
        val heroStageHeight = (maxHeight * 0.24f).coerceIn(160.dp, 180.dp)
        val feedBottomPadding = if (useRail) {
            heroStageHeight + 36.dp + navBottomInset
        } else {
            heroStageHeight + 84.dp + navBottomInset
        }

        // GlasmioBackdropHost records the scrolling feed layer so the floating glass header,
        // glass search bar, and floating glass bottom tab bar sample real blurred/refracted pixels!
        GlasmioBackdropHost(
            modifier = Modifier.fillMaxSize(),
            sampledContent = {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = railWidthOffset),
                    contentAlignment = Alignment.TopCenter
                ) {
                    // Threads DESIGN.md 640px centered feed column
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .widthIn(max = 640.dp)
                            .fillMaxWidth()
                    ) {
                        if (state.activeTab != AppTab.SAVED) {
                            val pullRefreshState = rememberPullToRefreshState()
                            val isManualRefreshing = syncState is OperationUiState.Loading
                            PullToRefreshBox(
                                isRefreshing = isManualRefreshing,
                                onRefresh = {
                                    val customQuery = state.searchQuery.takeIf { it.isNotBlank() }
                                    viewModel.triggerSync(customKeyword = customQuery)
                                },
                                state = pullRefreshState,
                                indicator = {
                                    PullToRefreshDefaults.Indicator(
                                        modifier = Modifier
                                            .align(Alignment.TopCenter)
                                            .padding(top = headerHeightDp + 6.dp)
                                            .testTag("pull_to_refresh_indicator"),
                                        isRefreshing = isManualRefreshing,
                                        state = pullRefreshState,
                                        containerColor = MaterialTheme.colorScheme.surface,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("pull_to_refresh_box")
                            ) {
                                RadarFeedList(
                                    activeTab = state.activeTab,
                                    sortMode = state.sortMode,
                                    items = state.filteredFeed,
                                    nowMillis = state.nowMillis,
                                    isSyncing = isManualRefreshing,
                                    topContentPadding = headerHeightDp,
                                    bottomContentPadding = feedBottomPadding,
                                    onSyncClick = {
                                        val customQuery = state.searchQuery.takeIf { it.isNotBlank() }
                                        viewModel.triggerSync(customKeyword = customQuery)
                                    },
                                    onThreadsLoginClick = viewModel::openThreadsLogin,
                                    onCardClick = viewModel::openDetail,
                                    onToggleSave = viewModel::toggleSave,
                                    onUpdateStock = viewModel::updateStockStatus,
                                    onOpenSource = openExternalUrl
                                )
                            }
                        } else {
                            SavedSummaryList(
                                items = state.filteredSaved,
                                nowMillis = state.nowMillis,
                                topContentPadding = headerHeightDp,
                                bottomContentPadding = feedBottomPadding,
                                onCardClick = viewModel::openDetail,
                                onDeleteSaved = viewModel::deleteSaved,
                                onUpdateStock = viewModel::updateStockStatus,
                                onOpenSource = openExternalUrl,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            },
            overlayContent = {
                Box(modifier = Modifier.fillMaxSize()) {
                    // Left Liquid Glass Navigation Rail on Medium/Expanded screens
                    if (useRail) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .padding(start = 10.dp)
                                .windowInsetsPadding(WindowInsets.statusBars)
                                .windowInsetsPadding(WindowInsets.navigationBars)
                                .clip(RoundedCornerShape(28.dp))
                                .glasmioGlassSurface(
                                    shape = RoundedCornerShape(28.dp),
                                    cornerRadiusHint = 28.dp,
                                    blurRadius = 22.dp,
                                    refractionStrength = 8.dp
                                )
                        ) {
                            NavigationRail(
                                containerColor = androidx.compose.ui.graphics.Color.Transparent,
                                modifier = Modifier.fillMaxHeight()
                            ) {
                                Spacer(modifier = Modifier.height(16.dp))
                                destinations.forEach { dest ->
                                    val selected = state.activeTab == dest.tab
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { viewModel.selectTab(dest.tab) },
                                        icon = {
                                            BadgedBox(
                                                badge = {
                                                    if (dest.count > 0) {
                                                        Badge {
                                                            Text(dest.count.toString())
                                                        }
                                                    }
                                                }
                                            ) {
                                                Icon(
                                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                    contentDescription = dest.label
                                                )
                                            }
                                        },
                                        label = { Text(dest.label) },
                                        modifier = Modifier.testTag("rail_${dest.testTag}")
                                    )
                                }
                            }
                        }
                    }

                    // Top Floating Liquid Glass Header Chrome (samples feed underneath!)
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(start = railWidthOffset)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        val headerShape = RoundedCornerShape(bottomStart = 26.dp, bottomEnd = 26.dp)
                        Column(
                            modifier = Modifier
                                .widthIn(max = 640.dp)
                                .fillMaxWidth()
                                .onSizeChanged { headerHeightPx = it.height }
                                .glasmioGlassSurface(
                                    shape = headerShape,
                                    cornerRadiusHint = 26.dp,
                                    blurRadius = 22.dp,
                                    refractionStrength = 7.dp,
                                    elevationShadow = true
                                )
                                .windowInsetsPadding(WindowInsets.statusBars)
                                .padding(bottom = 6.dp)
                        ) {
                            ThreadsHeaderBar(
                                state = state,
                                isSyncing = syncState is OperationUiState.Loading,
                                onCitySelected = viewModel::selectCity,
                                onAiProviderSelected = viewModel::selectAiProvider,
                                onOpenThreadsLogin = viewModel::openThreadsLogin,
                                onAddSecondAccount = viewModel::openThreadsAddSecondAccount,
                                onSwitchAccount = viewModel::switchThreadsAccount,
                                onRemoveAccount = viewModel::removeThreadsAccount,
                                onOpenSettings = viewModel::openSettingsSheet,
                                onOpenCodeExport = viewModel::openCodeExportDialog,
                                onSyncClick = {
                                    val customQuery = state.searchQuery.takeIf { it.isNotBlank() }
                                    viewModel.triggerSync(customKeyword = customQuery)
                                }
                            )

                            GlasmioSearchBar(
                                query = state.searchQuery,
                                onQueryChange = viewModel::updateSearchQuery,
                                placeholder = "Cari promo mall, gratis, atau @akun Threads...",
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )

                            TransformersModelStatusBar(
                                status = modelStatus,
                                onPreloadClick = { viewModel.preloadLocalModel() }
                            )

                            if (syncState is OperationUiState.Loading) {
                                SyncProgressBanner(
                                    message = (syncState as OperationUiState.Loading).stepMessage
                                )
                            } else if (syncState is OperationUiState.Error) {
                                SyncErrorBanner(
                                    message = (syncState as OperationUiState.Error).message,
                                    onThreadsLogin = viewModel::openThreadsLogin,
                                    onOpenSettings = viewModel::openSettingsSheet,
                                    onRetry = {
                                        val customQuery = state.searchQuery.takeIf { it.isNotBlank() }
                                        viewModel.triggerSync(customKeyword = customQuery)
                                    }
                                )
                            }

                            if (state.activeTab != AppTab.SAVED) {
                                Spacer(modifier = Modifier.height(6.dp))
                                GlasmioSegmentedControl(
                                    items = SortMode.entries,
                                    selectedItem = state.sortMode,
                                    onItemSelected = viewModel::selectSortMode,
                                    labelProvider = { it.shortLabel },
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    itemTestTag = { "seg_sort_${it.name}" }
                                )

                                FilterChipsStrip(
                                    activeTab = state.activeTab,
                                    sortMode = state.sortMode,
                                    onlyAllFree = state.onlyAllFree,
                                    onlyMyThreads = state.onlyMyThreads,
                                    onlyJustUploaded = state.onlyJustUploaded,
                                    selectedEffort = state.selectedEffort,
                                    hideSoldOut = state.prefs.hideSoldOut,
                                    onSortSelected = viewModel::selectSortMode,
                                    onToggleAllFree = viewModel::toggleAllFreeFilter,
                                    onToggleMyThreads = viewModel::toggleMyThreadsFilter,
                                    onToggleJustUploaded = viewModel::toggleJustUploadedFilter,
                                    onSelectEffort = viewModel::selectEffort,
                                    onToggleHideSoldOut = viewModel::toggleHideSoldOut,
                                    onOpenCodeExport = viewModel::openCodeExportDialog,
                                    onOpenThreadsExternal = {
                                        val q = state.searchQuery.ifBlank {
                                            when (state.activeTab) {
                                                AppTab.ALL -> "indonesia viral promo ai"
                                                AppTab.MALL -> "event mall indonesia"
                                                AppTab.PROMO -> "promo diskon voucher mall"
                                                AppTab.GRATISAN -> "gratis freebie hibah giveaway"
                                                AppTab.AI -> "ai gemini chatgpt claude"
                                                AppTab.SAVED -> "promo mall"
                                            }
                                        }
                                        openExternalUrl("https://www.threads.com/search?q=${Uri.encode(q)}&serp_type=tags")
                                    },
                                    onOpenThreadsInApp = {
                                        val q = state.searchQuery.ifBlank {
                                            when (state.activeTab) {
                                                AppTab.ALL -> "indonesia"
                                                AppTab.MALL -> "mall"
                                                AppTab.PROMO -> "promo"
                                                AppTab.GRATISAN -> "gratis"
                                                AppTab.AI -> "ai"
                                                AppTab.SAVED -> "promo"
                                            }
                                        }
                                        viewModel.openThreadsInApp(
                                            url = "https://www.threads.com/search?q=${Uri.encode(q)}&serp_type=tags",
                                            title = "Trend Threads (#$q)"
                                        )
                                    },
                                    onOpenGoogleSearch = {
                                        val base = state.searchQuery.trim().ifBlank {
                                            when (state.activeTab) {
                                                AppTab.ALL -> "media sosial viral indonesia terbaru"
                                                AppTab.MALL -> "event mall grand opening bazaar"
                                                AppTab.PROMO -> "promo diskon voucher cashback mall"
                                                AppTab.GRATISAN -> "gratis freebie hibah sampel giveaway mall"
                                                AppTab.AI -> "berita update ai gemini chatgpt claude terbaru"
                                                AppTab.SAVED -> "promo gratis mall"
                                            }
                                        }
                                        val googleQ = if (state.activeTab == AppTab.AI) {
                                            "$base ai terbaru hari ini"
                                        } else if (state.activeTab == AppTab.ALL) {
                                            "$base threads instagram x"
                                        } else {
                                            "$base (gratis OR freebie OR diskon OR voucher OR mall) indonesia"
                                        }
                                        openExternalUrl("https://www.google.com/search?q=${Uri.encode(googleQ)}")
                                    }
                                )
                            }
                        }
                    }

                    // Fixed bottom-center animated pixel heroes overlay stage directly above bottom navigation,
                    // scaled 2.5x via viewport crop to the lower formation with pass-through touches.
                    var showUltDebugLabel by remember { mutableStateOf(true) }
                    AssemblePixelStageOverlay(
                        showUltimateDebug = showUltDebugLabel,
                        onDismissUltimateDebug = { showUltDebugLabel = false },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(start = railWidthOffset)
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .padding(bottom = if (useRail) 8.dp else 72.dp)
                            .widthIn(max = 430.dp)
                            .fillMaxWidth()
                            .height(heroStageHeight)
                    )

                    // Snackbar positioned cleanly above the Avengers stage & floating bottom bar
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(
                                start = 16.dp + railWidthOffset,
                                end = 16.dp,
                                bottom = if (useRail) {
                                    heroStageHeight + 24.dp + navBottomInset
                                } else {
                                    heroStageHeight + 92.dp + navBottomInset
                                }
                            )
                    )

                    // Stacked Bottom-Right Liquid Glass Action Buttons:
                    // Chatbot Icon directly ABOVE the + FAB
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .padding(
                                end = 16.dp,
                                bottom = if (useRail) 20.dp else 86.dp
                            )
                    ) {
                        GlasmioPillSurface(
                            onClick = { viewModel.openChatbotSheet() },
                            prominent = true,
                            tintColor = glassColors.content,
                            modifier = Modifier
                                .size(52.dp)
                                .testTag("fab_ai_chatbot")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Forum,
                                contentDescription = "Chat Bot Ringkas Hasil APK",
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        GlasmioPillSurface(
                            onClick = { viewModel.openAddSheet() },
                            prominent = true,
                            tintColor = glassColors.accent,
                            modifier = Modifier
                                .size(54.dp)
                                .testTag("fab_add_manual")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = "Posting atau Ringkas Link Threads",
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    // Floating Liquid Glass Bottom Tab Bar with draggable lens
                    if (!useRail) {
                        GlasmioFloatingBottomBar(
                            items = destinations,
                            selectedTab = state.activeTab,
                            onSelectTab = viewModel::selectTab,
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )
                    }
                }
            }
        )
    }

    selectedPromo?.let { promo ->
        PromoDetailSheet(
            item = promo,
            onDismiss = viewModel::closeDetail,
            onToggleSave = { viewModel.toggleSave(promo) },
            onDeleteSaved = { viewModel.deleteSaved(promo) },
            onUpdateStock = { status -> viewModel.updateStockStatus(promo, status) },
            onOpenSource = openExternalUrl,
            onOpenInAppThreads = { url ->
                viewModel.closeDetail()
                viewModel.openThreadsInApp(url = url, title = promo.namaEvent)
            }
        )
    }

    if (showAddSheet) {
        AddManualSheet(
            initialText = sharedDraftText,
            manualState = manualState,
            onDismiss = viewModel::closeAddSheet,
            onSubmit = { rawTextOrUrl, autoSave ->
                viewModel.analyzeManualInput(rawTextOrUrl, autoSave)
            }
        )
    }

    if (showSettingsSheet) {
        AiSettingsSheet(
            currentPrefs = state.prefs,
            modelStatus = modelStatus,
            onDismiss = viewModel::closeSettingsSheet,
            onPreloadModel = { modelId -> viewModel.preloadLocalModel(modelId) },
            onOpenCodeExport = {
                viewModel.closeSettingsSheet()
                viewModel.openCodeExportDialog()
            },
            onSaveSettings = viewModel::saveAiAndScraperSettings
        )
    }

    if (showCodeExportDialog) {
        SourceCodeExportDialog(
            onDismiss = viewModel::closeCodeExportDialog,
            onShowMessage = { msg ->
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }
        )
    }

    if (showChatbotSheet) {
        AiChatbotSheet(
            messages = chatMessages,
            chatState = chatbotState,
            totalApkItems = state.totalFeedCount + state.totalSavedCount,
            aiItemsCount = state.aiCount,
            onDismiss = viewModel::closeChatbotSheet,
            onSendMessage = viewModel::sendChatMessage,
            onResetChat = viewModel::resetChatbot
        )
    }

    threadsBrowserRequest?.let { req ->
        ThreadsInAppBrowserDialog(
            initialUrl = req.url,
            title = req.title,
            isLoggedInInitially = state.isThreadsLoggedIn,
            isAddingNewAccount = req.isAddingNewAccount,
            savedAccounts = state.prefs.threadsAccounts,
            activeAccountId = state.prefs.activeAccountId,
            onDismiss = viewModel::closeThreadsBrowser,
            onLoginDetected = viewModel::onThreadsLoginDetected,
            onSwitchAccount = viewModel::switchThreadsAccount,
            onAddAnotherAccount = viewModel::openThreadsAddSecondAccount,
            onRemoveAccount = viewModel::removeThreadsAccount,
            onLogoutThreads = viewModel::logoutThreads,
            onOpenExternal = openExternalUrl
        )
    }
}

@Composable
private fun ThreadsHeaderBar(
    state: RadarScreenState,
    isSyncing: Boolean,
    onCitySelected: (String) -> Unit,
    onAiProviderSelected: (AiProviderId) -> Unit,
    onOpenThreadsLogin: () -> Unit,
    onAddSecondAccount: () -> Unit,
    onSwitchAccount: (String) -> Unit,
    onRemoveAccount: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenCodeExport: () -> Unit,
    onSyncClick: () -> Unit
) {
    var cityMenuExpanded by remember { mutableStateOf(false) }
    var aiMenuExpanded by remember { mutableStateOf(false) }
    var accountMenuExpanded by remember { mutableStateOf(false) }
    val semantic = LocalMallHuntColors.current
    val glassColors = GlasmioTheme.colors

    val sectionTitle = when (state.activeTab) {
        AppTab.ALL -> "Semua Media Sosial"
        AppTab.MALL -> "Event Mall"
        AppTab.PROMO -> "Promo & Disc"
        AppTab.GRATISAN -> "Gratisan"
        AppTab.AI -> "AI Muncul Saat Ini"
        AppTab.SAVED -> "Tersimpan"
    }

    val syncLabel = remember(
        state.prefs.lastSyncMillis,
        state.prefs.periodicSyncEnabled,
        state.prefs.liveRefreshSeconds,
        state.isLiveAutoSyncing,
        state.nowMillis
    ) {
        val base = when {
            state.isLiveAutoSyncing -> "Live menyegarkan..."
            state.prefs.lastSyncMillis <= 0L -> "Threads Live · Multi-AI Keyless"
            else -> MallHuntConstants.formatRelativeTimeWib(state.prefs.lastSyncMillis, state.nowMillis)
        }
        val secs = state.prefs.liveRefreshSeconds
        val freqLabel = if (secs >= 60) "Auto ${secs / 60}m" else "Auto ${secs}d"
        if (state.prefs.periodicSyncEnabled) "$base · $freqLabel" else base
    }

    val aiShortLabel = when (state.prefs.preferredAiProvider) {
        AiProviderId.AUTO -> "AI Auto"
        AiProviderId.AI_OFFLINE -> "Offline"
        else -> state.prefs.preferredAiProvider.label.substringBefore(":")
    }

    val activeHandleLabel = state.prefs.activeAccount?.handle
        ?: if (state.isThreadsLoggedIn) "Akun ✓" else "Login Threads"

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = CircleShape,
                    color = glassColors.content,
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "@",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.background
                        )
                    }
                }
                Column {
                    Text(
                        text = sectionTitle,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = glassColors.content,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = syncLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = glassColors.secondaryContent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box {
                    GlasmioPillSurface(
                        onClick = { aiMenuExpanded = true },
                        modifier = Modifier
                            .height(36.dp)
                            .testTag("btn_ai_switch")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = "Pilih Model AI Gratis",
                                modifier = Modifier.size(15.dp),
                                tint = glassColors.content
                            )
                            Text(
                                text = aiShortLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = glassColors.content,
                                maxLines = 1
                            )
                            Icon(
                                imageVector = Icons.Outlined.ArrowDropDown,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = glassColors.secondaryContent
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = aiMenuExpanded,
                        onDismissRequest = { aiMenuExpanded = false }
                    ) {
                        AiProviderId.entries.forEach { provider ->
                            val isSelected = state.prefs.preferredAiProvider == provider
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = if (isSelected) "✓ ${provider.label}" else provider.label,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                onClick = {
                                    onAiProviderSelected(provider)
                                    aiMenuExpanded = false
                                }
                            )
                            if (provider == AiProviderId.AUTO || provider == AiProviderId.AI_8) {
                                HorizontalDivider()
                            }
                        }
                    }
                }

                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("btn_open_settings")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = "Pengaturan AI & Sumber Threads",
                        tint = glassColors.content
                    )
                }

                if (state.activeTab != AppTab.SAVED) {
                    GlasmioPillSurface(
                        onClick = onSyncClick,
                        enabled = !isSyncing,
                        prominent = true,
                        tintColor = glassColors.accent,
                        modifier = Modifier
                            .height(36.dp)
                            .testTag("btn_sync_ai")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = "Sync Promo Threads",
                                modifier = Modifier.size(15.dp)
                            )
                            Text("Sync", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        // Row 2: Multi-Account Threads-ku Switcher + City Picker + Copy Code + Live count badge
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box {
                Surface(
                    onClick = {
                        if (state.prefs.threadsAccounts.isEmpty()) {
                            onOpenThreadsLogin()
                        } else {
                            accountMenuExpanded = true
                        }
                    },
                    shape = CircleShape,
                    color = if (state.isThreadsLoggedIn) semantic.freeBg else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .height(32.dp)
                        .testTag("btn_threads_login")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = if (state.isThreadsLoggedIn) Icons.Filled.CheckCircle else Icons.Outlined.AccountCircle,
                            contentDescription = "Akun Threads-ku",
                            modifier = Modifier.size(15.dp),
                            tint = if (state.isThreadsLoggedIn) semantic.freeText else glassColors.content
                        )
                        Text(
                            text = activeHandleLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (state.isThreadsLoggedIn) semantic.freeText else glassColors.content,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (state.prefs.threadsAccounts.isNotEmpty()) {
                            Icon(
                                imageVector = Icons.Outlined.ArrowDropDown,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp),
                                tint = if (state.isThreadsLoggedIn) semantic.freeText else glassColors.secondaryContent
                            )
                        }
                    }
                }

                DropdownMenu(
                    expanded = accountMenuExpanded,
                    onDismissRequest = { accountMenuExpanded = false }
                ) {
                    state.prefs.threadsAccounts.forEach { acc ->
                        val isActive = acc.id == state.prefs.activeAccount?.id
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = if (isActive) "✓ ${acc.handle} (Aktif)" else acc.handle,
                                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            trailingIcon = if (state.prefs.threadsAccounts.size > 1) {
                                {
                                    IconButton(
                                        onClick = {
                                            onRemoveAccount(acc.id)
                                            accountMenuExpanded = false
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = "Hapus ${acc.handle}",
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            } else null,
                            onClick = {
                                onSwitchAccount(acc.id)
                                accountMenuExpanded = false
                            }
                        )
                    }
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text("+ Tambah Akun Threads Ke-2") },
                        leadingIcon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                        onClick = {
                            accountMenuExpanded = false
                            onAddSecondAccount()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Buka Browser Threads-ku") },
                        leadingIcon = { Icon(Icons.Outlined.AccountCircle, contentDescription = null) },
                        onClick = {
                            accountMenuExpanded = false
                            onOpenThreadsLogin()
                        }
                    )
                }
            }

            Box {
                Surface(
                    onClick = { cityMenuExpanded = true },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .height(32.dp)
                        .testTag("btn_city_picker")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LocationOn,
                            contentDescription = "Pilih Kota",
                            modifier = Modifier.size(14.dp),
                            tint = glassColors.content
                        )
                        Text(
                            text = state.prefs.selectedCity,
                            style = MaterialTheme.typography.labelMedium,
                            color = glassColors.content,
                            maxLines = 1
                        )
                    }
                }

                DropdownMenu(
                    expanded = cityMenuExpanded,
                    onDismissRequest = { cityMenuExpanded = false }
                ) {
                    MallHuntConstants.CITY_FILTERS.forEach { city ->
                        DropdownMenuItem(
                            text = { Text(city) },
                            onClick = {
                                onCitySelected(city)
                                cityMenuExpanded = false
                            }
                        )
                    }
                }
            }

            Surface(
                onClick = onOpenCodeExport,
                shape = CircleShape,
                border = BorderStroke(0.8.dp, glassColors.accent.copy(alpha = 0.4f)),
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier
                    .height(32.dp)
                    .testTag("btn_header_copy_code")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Code,
                        contentDescription = "Salin Semua Kode",
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Text(
                        text = "Salin Kode",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        maxLines = 1
                    )
                }
            }

            val countBadge = when {
                state.uploadsLast30sCount > 0 -> "${state.uploadsLast30sCount} dlm 30d · ${state.totalFeedCount} unik"
                state.uploadsLast1mCount > 0 -> "${state.uploadsLast1mCount} dlm 1m · ${state.totalFeedCount} unik"
                else -> "${state.totalFeedCount} unik"
            }

            if (state.uploadsLast30sCount > 0) {
                // Threads DESIGN.md yellow trending highlight for live <30s drops
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(semantic.trendingBg)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = countBadge,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = semantic.trendingText,
                        maxLines = 1
                    )
                }
            } else {
                Text(
                    text = countBadge,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (state.uploadsLast1mCount > 0) semantic.freeText else glassColors.secondaryContent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun TransformersModelStatusBar(
    status: LocalModelStatus,
    onPreloadClick: () -> Unit
) {
    when (status) {
        is LocalModelStatus.Downloading -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.CloudDownload,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(14.dp)
                )
                LinearProgressIndicator(
                    progress = { (status.percent.coerceIn(0, 100)) / 100f },
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${status.percent}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        is LocalModelStatus.Processing -> {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 2.dp)
            )
        }
        is LocalModelStatus.Error -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Memory,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "AI Offline Cepat Aktif",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(
                    onClick = onPreloadClick,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                    modifier = Modifier.height(26.dp)
                ) {
                    Text("Siapkan Lokal", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        is LocalModelStatus.Ready, LocalModelStatus.Idle -> Unit
    }
}

@Composable
private fun FilterChipsStrip(
    activeTab: AppTab,
    sortMode: SortMode,
    onlyAllFree: Boolean,
    onlyMyThreads: Boolean,
    onlyJustUploaded: Boolean,
    selectedEffort: EffortLevel?,
    hideSoldOut: Boolean,
    onSortSelected: (SortMode) -> Unit,
    onToggleAllFree: () -> Unit,
    onToggleMyThreads: () -> Unit,
    onToggleJustUploaded: () -> Unit,
    onSelectEffort: (EffortLevel?) -> Unit,
    onToggleHideSoldOut: () -> Unit,
    onOpenCodeExport: () -> Unit,
    onOpenThreadsExternal: () -> Unit,
    onOpenThreadsInApp: () -> Unit,
    onOpenGoogleSearch: () -> Unit
) {
    var sortMenuExpanded by remember { mutableStateOf(false) }

    val chipColors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = MaterialTheme.colorScheme.onSurface,
        selectedLabelColor = MaterialTheme.colorScheme.background,
        selectedLeadingIconColor = MaterialTheme.colorScheme.background
    )

    val activeTabShort = when (activeTab) {
        AppTab.ALL -> "Semua"
        AppTab.MALL -> "Mall"
        AppTab.PROMO -> "Promo"
        AppTab.GRATISAN -> "Gratis"
        AppTab.AI -> "AI"
        AppTab.SAVED -> "Simpan"
    }

    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            AssistChip(
                onClick = onOpenCodeExport,
                shape = CircleShape,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Code,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                label = { Text("Salin Kode") },
                modifier = Modifier.testTag("chip_open_code_export")
            )
        }

        item {
            Box {
                FilterChip(
                    selected = true,
                    shape = CircleShape,
                    colors = chipColors,
                    onClick = { sortMenuExpanded = true },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.SwapVert,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text("$activeTabShort: ${sortMode.shortLabel}") },
                    modifier = Modifier.testTag("chip_sort_mode")
                )
                DropdownMenu(
                    expanded = sortMenuExpanded,
                    onDismissRequest = { sortMenuExpanded = false }
                ) {
                    SortMode.entries.forEach { mode ->
                        val isSelected = mode == sortMode
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = if (isSelected) "✓ ${mode.label}" else mode.label,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            onClick = {
                                onSortSelected(mode)
                                sortMenuExpanded = false
                            }
                        )
                    }
                }
            }
        }

        item {
            FilterChip(
                selected = onlyJustUploaded,
                shape = CircleShape,
                colors = chipColors,
                onClick = onToggleJustUploaded,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Bolt,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                label = { Text("Baru <30m") },
                modifier = Modifier.testTag("chip_just_uploaded")
            )
        }

        item {
            FilterChip(
                selected = onlyMyThreads,
                shape = CircleShape,
                colors = chipColors,
                onClick = onToggleMyThreads,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Person,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                label = { Text("Threads-ku") },
                modifier = Modifier.testTag("chip_my_threads")
            )
        }

        item {
            FilterChip(
                selected = onlyAllFree,
                shape = CircleShape,
                colors = chipColors,
                onClick = onToggleAllFree,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.CardGiftcard,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                label = { Text("Semua Gratis") },
                modifier = Modifier.testTag("chip_all_free")
            )
        }

        item {
            AssistChip(
                onClick = onOpenThreadsInApp,
                shape = CircleShape,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.AccountCircle,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                label = {
                    Text(
                        when (activeTab) {
                            AppTab.ALL -> "Trend Sosmed (APK)"
                            AppTab.MALL -> "Trend Mall (APK)"
                            AppTab.PROMO -> "Trend Promo (APK)"
                            AppTab.GRATISAN -> "Trend Gratis (APK)"
                            AppTab.AI -> "Trend AI (APK)"
                            AppTab.SAVED -> "Threads (APK)"
                        }
                    )
                },
                modifier = Modifier.testTag("chip_open_threads_inapp")
            )
        }

        item {
            AssistChip(
                onClick = onOpenThreadsExternal,
                shape = CircleShape,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                label = { Text("Threads ↗") },
                modifier = Modifier.testTag("chip_open_threads")
            )
        }

        item {
            AssistChip(
                onClick = onOpenGoogleSearch,
                shape = CircleShape,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                label = { Text("Google ↗") },
                modifier = Modifier.testTag("chip_open_google")
            )
        }

        item {
            FilterChip(
                selected = selectedEffort == EffortLevel.GRATIS_MURNI,
                shape = CircleShape,
                colors = chipColors,
                onClick = { onSelectEffort(EffortLevel.GRATIS_MURNI) },
                label = { Text("Gratis Murni") },
                modifier = Modifier.testTag("chip_effort_gratis")
            )
        }
        item {
            FilterChip(
                selected = selectedEffort == EffortLevel.MODAL_REVIEW,
                shape = CircleShape,
                colors = chipColors,
                onClick = { onSelectEffort(EffortLevel.MODAL_REVIEW) },
                label = { Text("Modal Review") },
                modifier = Modifier.testTag("chip_effort_review")
            )
        }
        item {
            FilterChip(
                selected = hideSoldOut,
                shape = CircleShape,
                colors = chipColors,
                onClick = onToggleHideSoldOut,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.VisibilityOff,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                label = { Text("Sembunyikan Habis") },
                modifier = Modifier.testTag("chip_hide_sold_out")
            )
        }
    }
}

@Composable
private fun SyncProgressBanner(message: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.AutoAwesome,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun SyncErrorBanner(
    message: String,
    onThreadsLogin: () -> Unit,
    onOpenSettings: () -> Unit,
    onRetry: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = onThreadsLogin,
                    modifier = Modifier.testTag("btn_error_login")
                ) {
                    Text("Login Threads")
                }
                TextButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("btn_error_settings")
                ) {
                    Text("Pengaturan")
                }
                TextButton(
                    onClick = onRetry,
                    modifier = Modifier.testTag("btn_retry_sync")
                ) {
                    Text("Coba Lagi")
                }
            }
        }
    }
}

@Composable
private fun RadarFeedList(
    activeTab: AppTab,
    sortMode: SortMode,
    items: List<PromoItem>,
    nowMillis: Long,
    isSyncing: Boolean,
    topContentPadding: Dp,
    bottomContentPadding: Dp,
    onSyncClick: () -> Unit,
    onThreadsLoginClick: () -> Unit,
    onCardClick: (PromoItem) -> Unit,
    onToggleSave: (PromoItem) -> Unit,
    onUpdateStock: (PromoItem, StockStatus) -> Unit,
    onOpenSource: (String) -> Unit
) {
    val semantic = LocalMallHuntColors.current
    val emptyTitle = when (activeTab) {
        AppTab.ALL -> if (isSyncing) "Mengambil semua postingan media sosial..." else "Belum ada postingan media sosial"
        AppTab.MALL -> if (isSyncing) "Mengambil event mall terbaru..." else "Belum ada Event Mall aktif"
        AppTab.PROMO -> if (isSyncing) "Mengambil promo & diskon..." else "Belum ada Promo & Diskon aktif"
        AppTab.GRATISAN -> if (isSyncing) "Mengambil gratisan & giveaway..." else "Belum ada info Gratisan aktif"
        AppTab.AI -> if (isSyncing) "Mencari info AI yang muncul saat ini..." else "Belum ada update AI terdeteksi"
        AppTab.SAVED -> "Belum ada ringkasan tersimpan"
    }

    if (items.isEmpty()) {
        EmptyStateView(
            title = emptyTitle,
            subtitle = "Tarik ke bawah untuk refresh atau tekan Sync guna menyinkronkan semua postingan media sosial (Threads, X, Instagram, TikTok) & update AI terbaru.",
            actionLabel = if (!isSyncing) "Sync Sosial & AI Sekarang" else null,
            secondaryActionLabel = if (!isSyncing) "Hubungkan Akun Threads" else null,
            onActionClick = onSyncClick,
            onSecondaryActionClick = onThreadsLoginClick,
            topPadding = topContentPadding,
            bottomPadding = bottomContentPadding,
            modifier = Modifier.fillMaxSize()
        )
        return
    }

    LazyColumn(
        contentPadding = PaddingValues(top = topContentPadding, bottom = bottomContentPadding),
        modifier = Modifier.fillMaxSize()
    ) {
        item(key = "sort_summary_header", contentType = "header") {
            val headerIcon = when {
                activeTab == AppTab.AI -> Icons.Outlined.AutoAwesome
                sortMode == SortMode.NEWEST -> Icons.Outlined.Bolt
                else -> Icons.Filled.Favorite
            }
            val headerTint = when {
                activeTab == AppTab.AI -> GlasmioTheme.colors.accent
                sortMode == SortMode.NEWEST -> MaterialTheme.colorScheme.onSurface
                else -> semantic.likeRed
            }
            val headerLabel = if (activeTab == AppTab.AI) {
                "AI Muncul di Waktu Ini · ${MallHuntConstants.formatClockWib(nowMillis)} WIB · ${items.size} info AI"
            } else {
                "${sortMode.label} • ${items.size} postingan media sosial"
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Icon(
                    imageVector = headerIcon,
                    contentDescription = null,
                    tint = headerTint,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = headerLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            HorizontalDivider(color = semantic.hairline, thickness = 0.6.dp)
        }

        items(
            items = items,
            key = { it.id },
            contentType = { "promo_thread" }
        ) { promo ->
            PromoCard(
                item = promo,
                isSavedTab = false,
                nowMillis = nowMillis,
                onCardClick = { onCardClick(promo) },
                onToggleSave = { onToggleSave(promo) },
                onUpdateStock = { status -> onUpdateStock(promo, status) },
                onOpenSource = onOpenSource
            )
        }
    }
}

@Composable
private fun SavedSummaryList(
    items: List<PromoItem>,
    nowMillis: Long,
    topContentPadding: Dp,
    bottomContentPadding: Dp,
    onCardClick: (PromoItem) -> Unit,
    onDeleteSaved: (PromoItem) -> Unit,
    onUpdateStock: (PromoItem, StockStatus) -> Unit,
    onOpenSource: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) {
        EmptyStateView(
            title = "Belum ada ringkasan tersimpan",
            subtitle = "Tekan ikon bookmark pada kartu di tab Mall, Promo, atau Gratisan untuk menyimpannya (auto-hapus setelah 14 hari).",
            actionLabel = null,
            secondaryActionLabel = null,
            onActionClick = {},
            onSecondaryActionClick = {},
            topPadding = topContentPadding,
            bottomPadding = bottomContentPadding,
            modifier = modifier
        )
        return
    }

    LazyColumn(
        contentPadding = PaddingValues(top = topContentPadding, bottom = bottomContentPadding),
        modifier = modifier.fillMaxSize()
    ) {
        item(key = "saved_info_banner", contentType = "banner") {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(
                    text = "Ringkasan yang disimpan bertahan 14 hari lalu otomatis terhapus agar HP tetap ringan.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
        items(
            items = items,
            key = { "saved_${it.id}" },
            contentType = { "promo_saved" }
        ) { promo ->
            PromoCard(
                item = promo,
                isSavedTab = true,
                nowMillis = nowMillis,
                onCardClick = { onCardClick(promo) },
                onToggleSave = {},
                onDeleteSaved = { onDeleteSaved(promo) },
                onUpdateStock = { status -> onUpdateStock(promo, status) },
                onOpenSource = onOpenSource
            )
        }
    }
}

@Composable
private fun EmptyStateView(
    title: String,
    subtitle: String,
    actionLabel: String?,
    secondaryActionLabel: String?,
    onActionClick: () -> Unit,
    onSecondaryActionClick: () -> Unit,
    topPadding: Dp = 0.dp,
    bottomPadding: Dp = 0.dp,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = maxHeight)
                .padding(top = topPadding, bottom = bottomPadding)
                .padding(horizontal = 32.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(62.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "@",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.background
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null) {
                Spacer(modifier = Modifier.height(18.dp))
                Button(
                    onClick = onActionClick,
                    shape = CircleShape,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("btn_empty_sync")
                ) {
                    Text(actionLabel)
                }
            }
            if (secondaryActionLabel != null) {
                Spacer(modifier = Modifier.height(8.dp))
                TextButton(
                    onClick = onSecondaryActionClick,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text(secondaryActionLabel)
                }
            }
        }
    }
}
