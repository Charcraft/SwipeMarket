package com.upchiapas.swipemarket.ui.views.chat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.upchiapas.swipemarket.model.chat.ChatMessage
import com.upchiapas.swipemarket.model.sync.SyncStatus
import com.upchiapas.swipemarket.model.auth.UserRole
import com.upchiapas.swipemarket.ui.components.*
import com.upchiapas.swipemarket.ui.theme.*
import com.upchiapas.swipemarket.util.Formatters
import com.upchiapas.swipemarket.ui.views.common.*
import com.upchiapas.swipemarket.ui.views.auth.splash.*
import com.upchiapas.swipemarket.ui.views.auth.welcome.*
import com.upchiapas.swipemarket.ui.views.auth.login.*
import com.upchiapas.swipemarket.ui.views.auth.register.*
import com.upchiapas.swipemarket.ui.views.auth.recover.*
import com.upchiapas.swipemarket.ui.views.swipe.*
import com.upchiapas.swipemarket.ui.views.feed.*
import com.upchiapas.swipemarket.ui.views.detail.*
import com.upchiapas.swipemarket.ui.views.deal.*
import com.upchiapas.swipemarket.ui.views.profile.*
import com.upchiapas.swipemarket.ui.views.seller.*
import com.upchiapas.swipemarket.ui.views.admin.*

/** Vista 6.2: Lista de conversaciones con polling cada 20 s (ConversationsViewModel). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConversationsScreen(
    role: UserRole,
    onOpenChat: (String) -> Unit,
    onAutoReplyClick: () -> Unit,
    onExploreClick: () -> Unit,
    onBottomNav: (String) -> Unit,
    viewModel: ConversationsViewModel = appViewModel { ConversationsViewModel(it.chatRepository) },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val container = rememberAppContainer()
    val syncState by container.syncManager.syncState.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = BackgroundLight,
        topBar = {
            Column {
                TopAppBar(
                    title = { Text("Mensajes", style = MaterialTheme.typography.titleLarge, color = NavyPrimary) },
                    actions = {
                        if (role == UserRole.SELLER) {
                            TextButton(
                                onClick = onAutoReplyClick,
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Text("Auto-respuesta", color = AccentBlue)
                            }
                        }
                        IconButton(onClick = viewModel::refresh) {
                            Icon(Icons.Filled.Refresh, contentDescription = "Actualizar conversaciones", tint = NavyPrimary)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceWhite),
                )
                HorizontalDivider(color = BorderLight, thickness = 1.dp)
            }
        },
        bottomBar = {
            RoleBottomBar(role = role, currentRoute = "conversations", onNavigate = onBottomNav)
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            OfflineSyncBanner(syncState = syncState, onSyncNow = { container.syncManager.scheduleOneTimeSync() })

            Column(modifier = Modifier.background(SurfaceWhite).padding(horizontal = 16.dp, vertical = 8.dp)) {
                AppTextField(
                    value = state.query,
                    onValueChange = viewModel::onQueryChange,
                    placeholder = "Buscar conversación o producto...",
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = TextSecondary) },
                    trailingIcon = if (state.query.isNotEmpty()) {
                        {
                            IconButton(onClick = { viewModel.onQueryChange("") }) {
                                Icon(Icons.Filled.Close, contentDescription = "Limpiar búsqueda", tint = TextSecondary)
                            }
                        }
                    } else null,
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !state.filterDealsOnly,
                        onClick = { viewModel.setDealsOnly(false) },
                        label = { Text("Todos (${state.conversations.size})", maxLines = 1) },
                    )
                    FilterChip(
                        selected = state.filterDealsOnly,
                        onClick = { viewModel.setDealsOnly(true) },
                        label = { Text("Con trato", maxLines = 1) },
                    )
                }
            }
            HorizontalDivider(color = BorderLight, thickness = 1.dp)

            when {
                state.isLoading && state.conversations.isEmpty() -> LoadingSkeletonList(4)
                state.filtered.isEmpty() -> EmptyStateView(
                    icon = Icons.Filled.ChatBubbleOutline,
                    title = "Aún no tienes conversaciones",
                    subtitle = "Contacta a un vendedor desde un producto para confirmar precio y punto de entrega.",
                    actionLabel = if (role == UserRole.CLIENT) "Explorar productos" else null,
                    onAction = if (role == UserRole.CLIENT) onExploreClick else null,
                )
                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(state.filtered, key = { it.id }) { conv ->
                            Surface(
                                onClick = { onOpenChat(conv.id) },
                                shape = RoundedCornerShape(14.dp),
                                color = SurfaceWhite,
                                border = BorderStroke(1.dp, BorderLight),
                                shadowElevation = 1.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .semantics(mergeDescendants = true) {
                                        contentDescription = "Chat con ${conv.otherUserName} sobre ${conv.productTitle}, último mensaje: ${conv.lastMessage}"
                                    },
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier.size(46.dp).background(NavyPrimary, CircleShape),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(Formatters.initials(conv.otherUserName), color = SurfaceWhite, style = MaterialTheme.typography.titleSmall)
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                conv.otherUserName,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = NavyPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false),
                                            )
                                            if (conv.otherIsVerified) {
                                                Spacer(Modifier.width(4.dp))
                                                Icon(Icons.Filled.Verified, contentDescription = "Validado", tint = ValidGreen, modifier = Modifier.size(14.dp))
                                            }
                                        }
                                        Text(
                                            "${conv.productTitle} · ${Formatters.formatMxn(conv.productPrice)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = AccentBlue,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = if (conv.lastIsAutoReply) "Respuesta automática: ${conv.lastMessage}" else conv.lastMessage.ifBlank { "Conversación abierta" },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    if (!conv.dealStatus.isNullOrBlank()) {
                                        Spacer(Modifier.width(8.dp))
                                        StatusBadge(status = conv.dealStatus)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Vista 6.3: Conversación activa con producto fijado, chips rápidos, auto-reply, offline-sync e Iniciar trato. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    conversationId: String,
    onBack: () -> Unit,
    onOpenProduct: (String) -> Unit,
    onOpenDeal: (String) -> Unit,
    viewModel: ChatViewModel = appViewModel(key = "chat_$conversationId") {
        ChatViewModel(it.chatRepository, it.dealRepository, conversationId)
    },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val container = rememberAppContainer()
    val syncState by container.syncManager.syncState.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val haptic = LocalHapticFeedback.current

    val quickReplies = remember {
        listOf("¿Sigue disponible?", "¿Dónde podemos vernos?", "¿Cuál es el mejor precio?")
    }

    LaunchedEffect(state.messages.size) {
        if (state.messages.isNotEmpty()) {
            listState.animateScrollToItem(state.messages.lastIndex)
        }
    }

    Scaffold(
        containerColor = BackgroundLight,
        topBar = {
            Column {
                TopAppBar(
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver a mensajes", tint = NavyPrimary)
                        }
                    },
                    title = {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    state.conversation?.otherUserName ?: "Conversación",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = NavyPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (state.conversation?.otherIsVerified == true) {
                                    Spacer(Modifier.width(4.dp))
                                    Icon(Icons.Filled.Verified, contentDescription = "Vendedor validado", tint = ValidGreen, modifier = Modifier.size(16.dp))
                                }
                            }
                            Text("Trato directo · Sin teléfono expuesto", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceWhite),
                )
                HorizontalDivider(color = BorderLight, thickness = 1.dp)
            }
        },
        bottomBar = {
            Surface(color = SurfaceWhite, shadowElevation = 8.dp) {
                Column(modifier = Modifier.navigationBarsPadding().imePadding()) {
                    // Barra de Proceso de Trato en español limpio (Sprint 7)
                    val existingDealId = state.conversation?.dealId
                    val dealStatusText = Formatters.dealStatusLabel(state.conversation?.dealStatus)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(BackgroundLight)
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = if (state.conversation?.dealStatus == "confirmed") Icons.Filled.CheckCircle else Icons.Filled.Handshake,
                            contentDescription = null,
                            tint = if (state.conversation?.dealStatus == "confirmed") ValidGreen else AccentBlue,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (existingDealId != null) "Trato: $dealStatusText"
                            else "Acuerda precio y entrega en persona",
                            style = MaterialTheme.typography.bodySmall,
                            color = NavyPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        FilledTonalButton(
                            onClick = {
                                if (existingDealId != null) onOpenDeal(existingDealId)
                                else viewModel.setShowStartDealSheet(true)
                            },
                            modifier = Modifier.heightIn(min = 44.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        ) {
                            Text(if (existingDealId != null) "Ver trato" else "Iniciar trato")
                        }
                    }

                    // Chips de respuesta rápida cuando la caja está vacía
                    if (state.draft.isEmpty()) {
                        LazyRow(
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            items(quickReplies) { suggestion ->
                                AssistChip(
                                    onClick = { viewModel.onDraftChange(suggestion) },
                                    label = { Text(suggestion, style = MaterialTheme.typography.labelSmall) },
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AppTextField(
                            value = state.draft,
                            onValueChange = viewModel::onDraftChange,
                            placeholder = "Escribe un mensaje...",
                            modifier = Modifier.weight(1f),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(onSend = { viewModel.sendMessage() }),
                        )
                        Spacer(Modifier.width(8.dp))
                        FilledIconButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.sendMessage()
                            },
                            enabled = state.draft.isNotBlank(),
                            modifier = Modifier.size(50.dp),
                            colors = IconButtonDefaults.filledIconButtonColors(containerColor = NavyPrimary, contentColor = SurfaceWhite),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Enviar mensaje")
                        }
                    }
                }
            }
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            OfflineSyncBanner(syncState = syncState, onSyncNow = { container.syncManager.scheduleOneTimeSync() })

            // Producto fijado arriba (Sección 6.3)
            state.conversation?.let { conv ->
                Surface(
                    color = SurfaceWhite,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ProductImage(
                            url = conv.productImage,
                            categorySlug = "trastes",
                            contentDescription = null,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(SkeletonGray),
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(conv.productTitle, style = MaterialTheme.typography.titleSmall, color = NavyPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(Formatters.formatMxn(conv.productPrice), style = MaterialTheme.typography.labelMedium, color = AccentBlue)
                        }
                        TextButton(
                            onClick = { onOpenProduct(conv.productId) },
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Text("Ver producto", color = AccentBlue)
                        }
                    }
                }
                HorizontalDivider(color = BorderLight, thickness = 1.dp)
            }

            AnimatedVisibility(visible = state.infoBanner != null) {
                state.infoBanner?.let { msg ->
                    AccessibleBanner(message = msg, isWarning = true, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                }
            }
            AnimatedVisibility(visible = state.error != null) {
                state.error?.let { err ->
                    AccessibleBanner(message = err, isError = true, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(state.messages, key = { it.localId.ifBlank { "id:${it.id}" } }) { msg ->
                    ChatMessageBubble(msg)
                }
            }
        }
    }

    // Hoja 7.1: Iniciar proceso de trato
    if (state.showStartDealSheet) {
        ModalBottomSheet(onDismissRequest = { viewModel.setShowStartDealSheet(false) }, containerColor = SurfaceWhite) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)) {
                Text(
                    "Iniciar proceso de trato",
                    style = MaterialTheme.typography.titleLarge,
                    color = NavyPrimary,
                    modifier = Modifier.semantics { heading() },
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "El trato se cierra cuando ambos confirmen. El precio, la entrega y el pago se acuerdan fuera de la app.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
                Spacer(Modifier.height(14.dp))
                AppTextField(
                    value = state.meetingNote,
                    onValueChange = viewModel::onMeetingNoteChange,
                    label = "Punto y hora de encuentro acordado",
                    placeholder = "Ej. Parque Central, hoy 5:00 pm",
                )
                Spacer(Modifier.height(18.dp))
                AppButton(
                    text = "Iniciar proceso",
                    onClick = { viewModel.startDeal(onOpenDeal) },
                    isLoading = state.isStartingDeal,
                )
                Spacer(Modifier.height(10.dp))
                AppButton(
                    text = "Cancelar",
                    onClick = { viewModel.setShowStartDealSheet(false) },
                    variant = AppButtonVariant.Secondary,
                )
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun ChatMessageBubble(msg: ChatMessage) {
    val bubbleDesc = buildString {
        append(if (msg.isMine) "Enviado por ti: " else if (msg.isAutoReply) "Respuesta automática: " else "Recibido: ")
        append(msg.body)
        if (msg.syncStatus == SyncStatus.PENDING) append(". Guardado localmente esperando conexión")
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) { contentDescription = bubbleDesc },
        horizontalArrangement = if (msg.isMine) Arrangement.End else Arrangement.Start,
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 285.dp),
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (msg.isMine) 16.dp else 4.dp,
                bottomEnd = if (msg.isMine) 4.dp else 16.dp,
            ),
            color = if (msg.isMine) NavyPrimary else SurfaceWhite,
            border = if (msg.isMine) null else BorderStroke(1.dp, BorderLight),
            shadowElevation = if (msg.isMine) 0.dp else 1.dp,
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                if (msg.isAutoReply) {
                    Text(
                        "Respuesta automática",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (msg.isMine) HighlightAmber else AccentBlue,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(3.dp))
                }
                Text(
                    text = msg.body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (msg.isMine) SurfaceWhite else NavyPrimary,
                )
                if (msg.syncStatus == SyncStatus.PENDING) {
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Schedule, contentDescription = null, tint = HighlightAmber, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Guardado local · esperando red", style = MaterialTheme.typography.bodySmall, color = HighlightAmber)
                    }
                }
            }
        }
    }
}

/** Vista 6.4: Configuración de respuestas automáticas del vendedor (AutoReplyViewModel). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AutoReplyScreen(
    onBack: () -> Unit,
    viewModel: AutoReplyViewModel = appViewModel { AutoReplyViewModel(it.chatRepository) },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = BackgroundLight,
        topBar = {
            Column {
                TopAppBar(
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver", tint = NavyPrimary)
                        }
                    },
                    title = { Text("Respuestas automáticas", style = MaterialTheme.typography.titleLarge, color = NavyPrimary) },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceWhite),
                )
                HorizontalDivider(color = BorderLight, thickness = 1.dp)
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
        ) {
            Surface(
                color = SurfaceWhite,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier
                    .fillMaxWidth()
                    .toggleable(
                        value = state.enabled,
                        role = Role.Switch,
                        onValueChange = viewModel::onToggle,
                    ),
            ) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Activar respuesta automática", style = MaterialTheme.typography.titleMedium, color = NavyPrimary)
                        Text("Se enviará al recibir el primer mensaje de un comprador.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                    Switch(checked = state.enabled, onCheckedChange = null)
                }
            }

            Spacer(Modifier.height(16.dp))
            AppTextField(
                value = state.message,
                onValueChange = viewModel::onMessageChange,
                label = "Mensaje automático",
                singleLine = false,
                minLines = 3,
                supportingText = "${state.message.length} / 200 caracteres",
            )

            Spacer(Modifier.height(18.dp))
            Text(
                "Vista previa para el comprador",
                style = MaterialTheme.typography.titleSmall,
                color = NavyPrimary,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(8.dp))
            Surface(
                color = SurfaceWhite,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Respuesta automática", style = MaterialTheme.typography.labelSmall, color = AccentBlue, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(state.message.ifBlank { "Sin mensaje configurado." }, style = MaterialTheme.typography.bodyMedium, color = NavyPrimary)
                }
            }

            if (state.savedBanner != null) {
                Spacer(Modifier.height(14.dp))
                AccessibleBanner(message = state.savedBanner!!)
            }
            if (state.error != null) {
                Spacer(Modifier.height(14.dp))
                AccessibleBanner(message = state.error!!, isError = true)
            }

            Spacer(Modifier.height(22.dp))
            AppButton(text = "Guardar", onClick = viewModel::save, isLoading = state.isSaving)
        }
    }
}
