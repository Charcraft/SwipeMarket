package com.upchiapas.swipemarket.ui.views.seller

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import com.upchiapas.swipemarket.ui.views.chat.*
import com.upchiapas.swipemarket.ui.views.deal.*
import com.upchiapas.swipemarket.ui.views.profile.*
import com.upchiapas.swipemarket.ui.views.admin.*
import java.io.ByteArrayOutputStream

private fun uriToCompressedBase64(context: Context, uri: Uri): String? = runCatching {
    context.contentResolver.openInputStream(uri)?.use { stream ->
        val bmp = BitmapFactory.decodeStream(stream) ?: return null
        val maxDim = 960
        val scale = minOf(1f, maxDim.toFloat() / maxOf(bmp.width, bmp.height).coerceAtLeast(1))
        val scaled = if (scale < 1f) {
            Bitmap.createScaledBitmap(bmp, (bmp.width * scale).toInt(), (bmp.height * scale).toInt(), true)
        } else bmp
        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 78, out)
        Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }
}.getOrNull()

/** Vistas 2.1, 2.2, 2.3 y 2.4: Validación de vendedor (SellerValidationViewModel). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SellerValidationScreen(
    onBack: () -> Unit,
    onGoPublish: () -> Unit,
    onGoCatalog: () -> Unit,
    viewModel: SellerValidationViewModel = appViewModel {
        SellerValidationViewModel(it.sellerRepository, it.authRepository)
    },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val frontPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            uriToCompressedBase64(context, uri)?.let { b64 ->
                viewModel.onFrontImagePicked(b64, "identificacion_frente.jpg")
            }
        }
    }
    val backPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            uriToCompressedBase64(context, uri)?.let { b64 ->
                viewModel.onBackImagePicked(b64, "identificacion_reverso.jpg")
            }
        }
    }

    Scaffold(
        containerColor = BackgroundLight,
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = { if (state.step > 0) viewModel.backStep() else onBack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver", tint = NavyPrimary)
                    }
                },
                title = { Text("Validación de vendedor", style = MaterialTheme.typography.titleLarge, color = NavyPrimary) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceWhite),
            )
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
            if (state.isLoading) {
                LoadingSkeletonList(3)
                return@Column
            }

            if (state.error != null) {
                Surface(color = ErrorRedSoft, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(state.error!!, color = ErrorRed, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(12.dp))
                }
                Spacer(Modifier.height(14.dp))
            }

            when (state.step) {
                0 -> when (state.status.status) {
                    "approved" -> EmptyStateView(
                        icon = Icons.Filled.Verified,
                        title = "Cuenta aprobada",
                        subtitle = "Ya muestras la insignia de Vendedor validado y puedes publicar artículos en SwipeMarket.",
                        actionLabel = "Publicar producto",
                        onAction = onGoPublish,
                        secondaryLabel = "Ir a mi catálogo",
                        onSecondary = onGoCatalog,
                    )

                    "pending" -> EmptyStateView(
                        icon = Icons.Filled.HourglassTop,
                        title = "Estamos revisando tu cuenta",
                        subtitle = "Un administrador verificará tus datos e identificación en menos de 24 horas. Te avisaremos al aprobarla.",
                        actionLabel = "Actualizar estado",
                        onAction = viewModel::loadStatus,
                        secondaryLabel = "Ir a mi catálogo",
                        onSecondary = onGoCatalog,
                    )

                    "rejected" -> EmptyStateView(
                        icon = Icons.Filled.ReportProblem,
                        title = "Cuenta rechazada",
                        subtitle = "Motivo: ${state.status.rejectionReason ?: "La fotografía no era legible"}. Puedes corregir tus datos y reenviar.",
                        actionLabel = "Corregir y reenviar",
                        onAction = viewModel::startForm,
                    )

                    else -> {
                        Text("Valida tu cuenta para empezar a vender", style = MaterialTheme.typography.headlineMedium, color = NavyPrimary)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Para mantener una comunidad confiable, validamos la identidad de cada vendedor antes de habilitar publicaciones.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                        )
                        Spacer(Modifier.height(18.dp))
                        Surface(color = SurfaceWhite, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text("1. Tus datos públicos y teléfono privado", style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                                Text("2. Identificación oficial (INE o Pasaporte, frente y reverso)", style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                                Text("3. Revisión del administrador", style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        Text(
                            "Tu teléfono y documentos son privados: solo los ve el administrador. No guardamos CURP ni número de documento.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                        Spacer(Modifier.height(24.dp))
                        AppButton(text = "Comenzar validación", onClick = viewModel::startForm)
                    }
                }

                1 -> {
                    Text("Paso 1 de 2: Datos del vendedor", style = MaterialTheme.typography.titleLarge, color = NavyPrimary)
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(progress = { 0.5f }, modifier = Modifier.fillMaxWidth().height(6.dp), color = AccentBlue)
                    Spacer(Modifier.height(18.dp))

                    AppTextField(
                        value = state.displayName,
                        onValueChange = viewModel::onDisplayNameChange,
                        label = "Nombre público o de tu tienda",
                        placeholder = "Ej. Antojitos Doña Rosa",
                    )
                    Spacer(Modifier.height(14.dp))
                    AppTextField(
                        value = state.phone,
                        onValueChange = viewModel::onPhoneChange,
                        label = "Teléfono (privado)",
                        placeholder = "Ej. 961 123 4567",
                        supportingText = "Solo lo ve el administrador; nunca se muestra a compradores.",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    )
                    Spacer(Modifier.height(14.dp))
                    AppTextField(
                        value = state.bio,
                        onValueChange = viewModel::onBioChange,
                        label = "Descripción corta (opcional)",
                        placeholder = "Cuéntanos qué vendes habitualmente...",
                        singleLine = false,
                        minLines = 3,
                        supportingText = "${state.bio.length} / 150 caracteres",
                    )
                    Spacer(Modifier.height(24.dp))
                    AppButton(text = "Continuar", onClick = viewModel::goToStep2)
                }

                else -> {
                    Text("Paso 2 de 2: Identificación oficial", style = MaterialTheme.typography.titleLarge, color = NavyPrimary)
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(progress = { 1f }, modifier = Modifier.fillMaxWidth().height(6.dp), color = AccentBlue)
                    Spacer(Modifier.height(16.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FilterChip(selected = state.docType == "INE", onClick = { viewModel.onDocTypeChange("INE") }, label = { Text("INE") })
                        FilterChip(selected = state.docType == "PASAPORTE", onClick = { viewModel.onDocTypeChange("PASAPORTE") }, label = { Text("Pasaporte") })
                    }

                    Spacer(Modifier.height(14.dp))
                    DocUploadCard(
                        title = "Frente de la identificación",
                        uploadedName = state.frontName,
                        onClick = { frontPicker.launch("image/*") },
                    )
                    Spacer(Modifier.height(12.dp))
                    DocUploadCard(
                        title = "Reverso de la identificación",
                        uploadedName = state.backName,
                        onClick = { backPicker.launch("image/*") },
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "JPG o PNG · máximo 10 MB. En demostración escolar utiliza imágenes ficticias. Almacenadas en carpeta privada exclusiva para administración.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                    Spacer(Modifier.height(22.dp))
                    AppButton(text = "Enviar para validación", onClick = viewModel::submit, isLoading = state.isSubmitting)
                }
            }
        }
    }
}

@Composable
private fun DocUploadCard(title: String, uploadedName: String?, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, if (uploadedName != null) ValidGreen else BorderLight),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = if (uploadedName != null) Icons.Filled.CheckCircle else Icons.Filled.UploadFile,
                contentDescription = null,
                tint = if (uploadedName != null) ValidGreen else AccentBlue,
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                Text(uploadedName ?: "Toca para seleccionar imagen", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
            Text(if (uploadedName != null) "Reemplazar" else "Subir", style = MaterialTheme.typography.labelMedium, color = AccentBlue)
        }
    }
}

/** Vista 3.1: Mi catálogo del vendedor (SellerCatalogViewModel). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SellerCatalogScreen(
    onPublishClick: () -> Unit,
    onValidationClick: () -> Unit,
    onProductClick: (String) -> Unit,
    onBottomNav: (String) -> Unit,
    viewModel: SellerCatalogViewModel = appViewModel { SellerCatalogViewModel(it.sellerRepository) },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val container = rememberAppContainer()
    val syncState by container.syncManager.syncState.collectAsStateWithLifecycle()

    // Recarga catálogo automáticamente al volver de publicar un nuevo producto
    LifecycleResumeEffect(Unit) {
        viewModel.load()
        onPauseOrDispose { }
    }

    Scaffold(
        containerColor = BackgroundLight,
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Column {
                            Text("Mi catálogo", style = MaterialTheme.typography.titleLarge, color = NavyPrimary)
                            if (state.isApproved) {
                                Text("Vendedor validado", style = MaterialTheme.typography.labelSmall, color = ValidGreenText)
                            }
                        }
                    },
                    actions = {
                        IconButton(onClick = viewModel::load) {
                            Icon(Icons.Filled.Refresh, contentDescription = "Actualizar catálogo", tint = NavyPrimary)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceWhite),
                )
                HorizontalDivider(color = BorderLight, thickness = 1.dp)
            }
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { if (state.isApproved) onPublishClick() else onValidationClick() },
                containerColor = NavyPrimary,
                contentColor = SurfaceWhite,
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Publicar") },
            )
        },
        bottomBar = {
            RoleBottomBar(role = UserRole.SELLER, currentRoute = "seller_catalog", onNavigate = onBottomNav)
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            OfflineSyncBanner(syncState = syncState, onSyncNow = { container.syncManager.scheduleOneTimeSync() })

            if (!state.isLoading && !state.isApproved) {
                Surface(
                    onClick = onValidationClick,
                    color = AmberSoft,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = NavyPrimary)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Cuenta de vendedor por validar", style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                            Text("Toca aquí para completar o revisar tu validación antes de publicar.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = NavyPrimary)
                    }
                }
            }

            LazyRow(
                modifier = Modifier.fillMaxWidth().background(SurfaceWhite).padding(vertical = 8.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf("all" to "Todos", "approved" to "Activos", "pending" to "En revisión", "rejected" to "Rechazados").forEach { (k, lbl) ->
                    item {
                        FilterChip(
                            selected = state.selectedFilter == k,
                            onClick = { viewModel.selectFilter(k) },
                            label = { Text(lbl) },
                        )
                    }
                }
            }

            when {
                state.isLoading -> LoadingSkeletonList(3)
                state.filtered.isEmpty() -> EmptyStateView(
                    icon = Icons.Filled.Inventory2,
                    title = "Sin publicaciones en esta sección",
                    subtitle = if (state.isApproved) "Publica tu primer artículo para que aparezca en el Marketplace tras revisión."
                    else "Valida tu identidad de vendedor para empezar a publicar.",
                    actionLabel = if (state.isApproved) "Publicar producto" else "Validar cuenta",
                    onAction = if (state.isApproved) onPublishClick else onValidationClick,
                )
                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(state.filtered, key = { it.id }) { p ->
                            Surface(
                                onClick = { if (!p.id.startsWith("local:")) onProductClick(p.id) },
                                shape = RoundedCornerShape(14.dp),
                                color = SurfaceWhite,
                                border = BorderStroke(1.dp, BorderLight),
                                shadowElevation = 1.dp,
                                modifier = Modifier.fillMaxWidth().animateItem(),
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        ProductImage(
                                            url = p.images.firstOrNull(),
                                            categorySlug = p.categorySlug,
                                            contentDescription = p.title,
                                            modifier = Modifier
                                                .size(64.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(SkeletonGray),
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(p.title, style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                                            Text("${p.categoryName} · ${Formatters.formatMxn(p.priceMxn)}", style = MaterialTheme.typography.bodySmall, color = AccentBlue, fontWeight = FontWeight.SemiBold)
                                            Spacer(Modifier.height(4.dp))
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                StatusBadge(status = p.status)
                                                if (p.syncStatus == SyncStatus.PENDING) StatusBadge(status = "sync_pending")
                                            }
                                        }
                                    }
                                    if (!p.rejectionReason.isNullOrBlank()) {
                                        Spacer(Modifier.height(8.dp))
                                        Surface(color = ErrorRedSoft, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                                            Text("Motivo: ${p.rejectionReason}", color = ErrorRed, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(10.dp))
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
}

/** Vistas 3.2 y 3.3: Publicar producto (PublishProductViewModel, offline-first con subida automática). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PublishProductScreen(
    onBack: () -> Unit,
    onGoCatalog: () -> Unit,
    viewModel: PublishProductViewModel = appViewModel {
        PublishProductViewModel(it.productRepository, it.catalogRepository)
    },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val imgPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            uriToCompressedBase64(context, uri)?.let { viewModel.addImageBase64(it) }
        }
    }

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
                    title = { Text("Publicar producto", style = MaterialTheme.typography.titleLarge, color = NavyPrimary) },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceWhite),
                )
                HorizontalDivider(color = BorderLight, thickness = 1.dp)
            }
        },
        bottomBar = {
            if (state.publishedProduct == null) {
                Surface(color = SurfaceWhite, shadowElevation = 8.dp) {
                    Box(modifier = Modifier.navigationBarsPadding().imePadding().padding(horizontal = 20.dp, vertical = 14.dp)) {
                        AppButton(text = "Enviar a revisión", onClick = viewModel::publish, isLoading = state.isSubmitting)
                    }
                }
            }
        },
    ) { padding ->
        if (state.publishedProduct != null) {
            EmptyStateView(
                icon = Icons.Filled.CheckCircle,
                title = if (state.pendingSync) "Producto guardado localmente" else "Producto enviado a revisión",
                subtitle = if (state.pendingSync)
                    "No había conexión: tu artículo quedó guardado en la base local Room y se subirá automáticamente a la nube al volver internet."
                else
                    "Un administrador revisará tu publicación antes de mostrarla en el Marketplace y en Swipe.",
                actionLabel = "Ver mi catálogo",
                onAction = onGoCatalog,
                secondaryLabel = "Publicar otro",
                onSecondary = viewModel::resetForm,
                modifier = Modifier.padding(padding),
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                contentAlignment = Alignment.TopCenter,
            ) {
                ResponsiveCenteredColumn(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    if (state.error != null) {
                        AccessibleBanner(message = state.error!!, isError = true)
                    }

                    // Tarjeta 1: Fotos y Categoría
                    Surface(
                        color = SurfaceWhite,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, BorderLight),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Fotografías (${state.imagesBase64.size} / 5)", style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                            Spacer(Modifier.height(4.dp))
                            Text("Agrega fotos claras de tu artículo para destacar en Swipe.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            Spacer(Modifier.height(10.dp))
                            Surface(
                                onClick = { if (state.imagesBase64.size < 5) imgPicker.launch("image/*") },
                                shape = RoundedCornerShape(12.dp),
                                color = BackgroundLight,
                                border = BorderStroke(1.dp, AccentBlue.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    Icon(Icons.Filled.AddAPhoto, contentDescription = null, tint = AccentBlue, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        if (state.imagesBase64.size < 5) "Agregar fotografía" else "Límite de 5 fotos alcanzado",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = AccentBlue,
                                    )
                                }
                            }
                            if (state.imagesBase64.isNotEmpty()) {
                                Spacer(Modifier.height(12.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    itemsIndexed(state.imagesBase64) { idx, b64 ->
                                        val bmp = remember(b64) {
                                            runCatching {
                                                val bytes = Base64.decode(b64, Base64.DEFAULT)
                                                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                                            }.getOrNull()
                                        }
                                        Box(modifier = Modifier.size(84.dp)) {
                                            if (bmp != null) {
                                                Image(
                                                    bitmap = bmp,
                                                    contentDescription = "Fotografía ${idx + 1} seleccionada",
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp)),
                                                )
                                            } else {
                                                Box(modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(12.dp)).background(SkeletonGray))
                                            }
                                            IconButton(
                                                onClick = { viewModel.removeImageAt(idx) },
                                                modifier = Modifier.align(Alignment.TopEnd).size(36.dp),
                                            ) {
                                                Box(
                                                    modifier = Modifier.size(24.dp).background(NavyPrimary.copy(alpha = 0.85f), CircleShape),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Icon(Icons.Filled.Close, contentDescription = "Quitar fotografía ${idx + 1}", tint = SurfaceWhite, modifier = Modifier.size(14.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.height(16.dp))
                            Text("Categoría fija", style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                listOf("ropa" to "Ropa", "trastes" to "Trastes", "comida" to "Comida casera").forEach { (slug, lbl) ->
                                    FilterChip(
                                        selected = state.selectedCategorySlug == slug,
                                        onClick = { viewModel.onCategorySelect(slug) },
                                        leadingIcon = { Icon(categoryIcon(slug), contentDescription = null, modifier = Modifier.size(16.dp)) },
                                        label = { Text(lbl, maxLines = 1) },
                                    )
                                }
                            }
                        }
                    }

                    // Tarjeta 2: Información del artículo
                    Surface(
                        color = SurfaceWhite,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, BorderLight),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Detalles de la publicación", style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                            AppTextField(
                                value = state.title,
                                onValueChange = viewModel::onTitleChange,
                                label = "Título del artículo",
                                placeholder = "Ej. Olla de barro artesanal 3L",
                                supportingText = "${state.title.length} / 70",
                            )
                            AppTextField(
                                value = state.description,
                                onValueChange = viewModel::onDescriptionChange,
                                label = "Descripción",
                                placeholder = "Menciona medidas, estado y detalles importantes...",
                                singleLine = false,
                                minLines = 3,
                            )
                            AppTextField(
                                value = state.priceText,
                                onValueChange = viewModel::onPriceChange,
                                label = "Precio de referencia (MXN)",
                                placeholder = "Ej. 210",
                                supportingText = "El precio final y la entrega se acuerdan por chat.",
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            )
                            AppTextField(
                                value = state.tagsText,
                                onValueChange = viewModel::onTagsChange,
                                label = "Etiquetas separadas por coma",
                                placeholder = "artesanal, barro, cocina",
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
}
