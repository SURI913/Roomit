package com.example.roomit.ui.ar

import com.example.roomit.checkCameraAccess
import com.example.roomit.ui.components.ActionBottomSheet
import com.example.roomit.ui.components.SheetOutlinedButton
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import com.example.roomit.R
import com.example.roomit.ui.ar.collision.SurfaceRejection
import com.example.roomit.ui.ar.collision.VolumeStatus
import com.example.roomit.ui.ar.detection.ArDetectionConfig
import com.example.roomit.ui.ar.rendering.ArContactShadow
import com.example.roomit.ui.ar.rendering.ArPlacementGuide
import com.example.roomit.ui.ar.rendering.ArPlaneGridStyle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.roomit.data.Product
import com.google.ar.core.ArCoreApk
import com.google.ar.core.Config
import com.google.ar.core.TrackingState
import io.github.sceneview.ar.ARScene
import io.github.sceneview.math.Scale
import io.github.sceneview.node.ModelNode
import io.github.sceneview.rememberEngine
import io.github.sceneview.rememberEnvironment
import io.github.sceneview.rememberEnvironmentLoader
import io.github.sceneview.rememberMainLightNode
import io.github.sceneview.node.LightNode
import com.google.android.filament.LightManager
import io.github.sceneview.rememberMaterialLoader
import io.github.sceneview.rememberModelLoader
import io.github.sceneview.rememberNodes
import kotlinx.coroutines.CancellationException

/** ARCore 지원 여부와 카메라 권한을 확인한 뒤 배치 화면을 표시한다. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ArPlacementScreen(
    product: Product,
    onBack: () -> Unit,
    loadModel: suspend (Long) -> ByteArray,
    onAddToCart: () -> Unit = {},
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    var supported by remember { mutableStateOf<Boolean?>(null) }
    val activity = LocalActivity.current as ComponentActivity
    // 설정에서 카메라 권한을 해제한 뒤 돌아오거나 AR 화면이 복원된 경우도 확인한다.
    val leaveAr by rememberUpdatedState(onBack)
    var cameraGranted by remember { mutableStateOf(false) }
    DisposableEffect(activity) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                cameraGranted = activity.checkCameraAccess()
                if (!cameraGranted) leaveAr()
            }
        }
        activity.lifecycle.addObserver(observer)
        onDispose { activity.lifecycle.removeObserver(observer) }
    }
    if (!cameraGranted) return

    LaunchedEffect(Unit) {
        ArCoreApk.getInstance().checkAvailabilityAsync(context) { availability ->
            supported = availability.isSupported
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("AR 배치") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(painterResource(R.drawable.ic_left), "뒤로 가기", Modifier.size(18.dp)) } },
            )
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding), contentAlignment = Alignment.Center) {
            when (supported) {
                null -> CircularProgressIndicator()
                false -> Text("이 기기에서는 AR 배치를 사용할 수 없어요.")
                true -> {
                    var attempt by remember { mutableIntStateOf(0) }
                    key(product.id, product.modelAsset, product.heightMeters, attempt) {
                        Placement(product, loadModel, onAddToCart, onRestart = { attempt++ })
                    }
                }
            }
        }
    }
}

/** 모델 준비 후 카메라 세션을 시작한다. */
@Composable
private fun Placement(
    product: Product,
    loadModel: suspend (Long) -> ByteArray,
    onAddToCart: () -> Unit,
    onRestart: () -> Unit,
) {
    val context = LocalContext.current
    val engine = rememberEngine()
    val modelLoader = rememberModelLoader(engine)
    val materialLoader = rememberMaterialLoader(engine)
    val environmentLoader = rememberEnvironmentLoader(engine)
    val environment = rememberEnvironment(environmentLoader) {
        // Keep a neutral reflection map for metals even before ARCore has a valid estimate.
        environmentLoader.createKTX1Environment("environments/neutral/neutral_ibl.ktx").apply {
            indirectLight?.intensity = 25_000f
        }
    }
    val keyLight = rememberMainLightNode(engine) { intensity = 65_000f }
    val nodes = rememberNodes {
        add(LightNode(engine, LightManager.Type.DIRECTIONAL) {
            direction(0.55f, -0.65f, -0.52f)
            intensity(18_000f)
            castShadows(false)
        })
    }
    val contactShadow = remember(engine, materialLoader) { ArContactShadow(engine, materialLoader) }
    DisposableEffect(contactShadow) {
        onDispose { contactShadow.close() }
    }
    var loadFailed by remember { mutableStateOf(false) }
    var loadedModel by remember { mutableStateOf<ModelNode?>(null) }
    LaunchedEffect(modelLoader, product.id) {
        try {
            val bytes = loadModel(product.id)
            val instance = modelLoader.createModelInstance(java.nio.ByteBuffer.wrap(bytes))
            val model = ModelNode(modelInstance = instance)
            val originalHeight = 2f * model.halfExtent.y
            if (originalHeight > 0f && product.heightMeters != null) {
                val scale = product.heightMeters / originalHeight
                model.scale = Scale(scale, scale, scale)
            }
            loadedModel = model
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            android.util.Log.e("Roomit", "AR model load failed", e)
            loadFailed = true
        }
    }
    val model = loadedModel
    if (model == null) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (loadFailed) {
                Text("가구 모델을 불러오지 못했어요.")
                Button(onClick = onRestart) { Text("모델 다시 불러오기") }
            } else {
                CircularProgressIndicator()
                Text("가구 모델을 불러오는 중이에요.")
            }
        }
        return
    }
    val controller = remember(engine, model, contactShadow) {
        ArPlacementController(engine, nodes, contactShadow, model)
    }
    val gridStyle = remember(engine) { ArPlaneGridStyle(engine) }
    val placementGuide = remember(engine, materialLoader, nodes, gridStyle) {
        ArPlacementGuide(engine, materialLoader, nodes, gridStyle)
    }
    var viewport by remember { mutableStateOf(IntSize.Zero) }
    var canPlace by remember { mutableStateOf(false) }
    var rotateRequested by remember { mutableStateOf(false) }
    var volumeStatus by remember { mutableStateOf<VolumeStatus?>(null) }
    var surfaceDetected by remember { mutableStateOf(false) }
    var rejection by remember { mutableStateOf<SurfaceRejection?>(null) }
    var targetOffset by remember { mutableStateOf(IntOffset.Zero) }
    var placeRequested by remember { mutableStateOf(false) }
    var depthEnabled by remember { mutableStateOf(false) }

    var tracking by remember { mutableStateOf(false) }
    var placementFailed by remember { mutableStateOf(false) }
    var sessionFailed by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize()) {
        if (!sessionFailed) {
            ActionBottomSheet(
                // 상위 Scaffold에서 시스템 바 여백을 이미 적용한다.
                bottomInsetApplied = true,
                actions = {
                    Text(
                        when {
                            !tracking -> "주변을 다시 인식하도록 카메라를 천천히 움직여 주세요."
                            placementFailed && canPlace -> "배치하지 못했어요. 위치를 맞추고 다시 시도해 주세요."
                            volumeStatus == VolumeStatus.COLLISION -> "가구가 장애물과 겹쳐요. 빈 공간을 비춰 주세요."
                            volumeStatus == VolumeStatus.UNSUPPORTED -> "깊이 감지를 지원하지 않아 배치할 수 없어요."
                            volumeStatus == VolumeStatus.ERROR -> "깊이 검사에 실패했어요. AR 화면을 다시 열어 주세요."
                            volumeStatus != null && !canPlace -> "가구가 들어갈 공간이 잘 보이도록 천천히 움직여 주세요."
                            canPlace -> "중앙 표시를 원하는 위치에 맞춰 주세요."
                            rejection == SurfaceRejection.TOO_SMALL -> "가구 크기만큼 넓은 바닥을 비춰주세요."
                            rejection == SurfaceRejection.OCCLUDED -> "벽이나 장애물 앞쪽의 평평한 바닥을 비춰주세요."
                            rejection == SurfaceRejection.NON_HORIZONTAL -> "평평한 바닥을 비춰주세요."
                            surfaceDetected -> "바닥의 높이를 확인하고 있어요. 잠시만 기다려 주세요."
                            else -> "카메라를 바닥으로 향해 천천히 움직여 주세요."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    if (!controller.placed) {
                        Button(
                            onClick = { placeRequested = true },
                            enabled = canPlace && !placeRequested,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("가구 배치하기")
                        }
                    }
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SheetOutlinedButton(
                            onClick = { rotateRequested = true },
                            enabled = controller.placed && tracking,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(painterResource(R.drawable.ic_rotate), null, Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("회전")
                        }
                        SheetOutlinedButton(
                            onClick = { placeRequested = true },
                            enabled = controller.placed && canPlace && !placeRequested,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(painterResource(R.drawable.ic_move), null, Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("이동")
                        }
                        SheetOutlinedButton(
                            onClick = {
                                rotateRequested = false
                                placementFailed = false
                                controller.reset()
                                placeRequested = false
                            },
                            enabled = controller.placed,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(painterResource(R.drawable.ic_reset), null, Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("초기화")
                        }
                    }
                    Button(
                        onClick = onAddToCart,
                        enabled = controller.placed,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("이 자리에 담기")
                    }
                },
            ) {
                Box(Modifier.fillMaxSize()) {
                    ARScene(
                        modifier = Modifier.fillMaxSize().onSizeChanged { viewport = it },
                        engine = engine,
                        modelLoader = modelLoader,
                        materialLoader = materialLoader,
                        environmentLoader = environmentLoader,
                        environment = environment,
                        mainLightNode = keyLight,
                        childNodes = nodes,
                        // 배치 후에는 격자를 숨겨 실제 바닥과 가구의 접촉 표현을 가리지 않는다.
                        planeRenderer = !controller.placed,
                        onViewCreated = {
                            // SceneView 2.3 scales the same light repeatedly. Keep its intensity
                            // fixed while tracking HDR direction and diffuse irradiance.
                            lightEstimator?.apply {
                                environmentalHdrMainLightIntensity = false
                                environmentalHdrReflections = false
                            }
                            planeRenderer.maxHitTestPerSecond = 5
                            gridStyle.attach(planeRenderer)
                        },
                        onViewUpdated = {
                            cameraStream?.isDepthOcclusionEnabled = depthEnabled && controller.placed
                        },
                        sessionConfiguration = { session, config ->
                            config.lightEstimationMode = Config.LightEstimationMode.ENVIRONMENTAL_HDR
                            config.planeFindingMode = Config.PlaneFindingMode.HORIZONTAL_AND_VERTICAL
                            if (session.isDepthModeSupported(Config.DepthMode.AUTOMATIC)) {
                                config.depthMode = Config.DepthMode.AUTOMATIC
                            }
                            depthEnabled = config.depthMode == Config.DepthMode.AUTOMATIC
                        },
                        onSessionFailed = {
                            sessionFailed = true
                        },
                        onSessionUpdated = { session, frame ->
                            tracking = frame.camera.trackingState == TrackingState.TRACKING
                            if (rotateRequested) {
                                rotateRequested = false
                                val result = controller.rotate(frame, depthEnabled)
                                if (!result.allowed) {
                                    val message = if (result.status == VolumeStatus.COLLISION)
                                        "회전할 공간에 장애물이 있어요." else "가구 주변을 비춘 뒤 다시 회전해 주세요."
                                    android.widget.Toast.makeText(context, message, android.widget.Toast.LENGTH_SHORT).show()
                                }
                            }
                            val scan = controller.findSurface(frame, viewport, depthEnabled)
                            if (controller.placed) {
                                placementGuide.hide()
                            } else {
                                gridStyle.update(scan)
                                placementGuide.update(scan) { controller.furnitureFootprint }
                            }
                            canPlace = scan.canPlace
                            volumeStatus = scan.volume?.status
                            surfaceDetected = scan.hasCandidate
                            rejection = scan.rejection
                            targetOffset = if (scan.matchingCount >= ArDetectionConfig.REQUIRED_MATCHES) scan.offset else IntOffset.Zero
                            if (placeRequested) {
                                placeRequested = false
                                placementFailed = !scan.canPlace
                                if (scan.canPlace) {
                                    try {
                                        controller.place(session, scan)
                                    } catch (e: Exception) {
                                        android.util.Log.e("Roomit", "AR placement failed", e)
                                        placementFailed = true
                                    }
                                }
                            }
                        },
                    )
                    Icon(
                        painterResource(R.drawable.ic_plus),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.align(Alignment.Center).offset { targetOffset }.size(20.dp),
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier.align(Alignment.Center).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("AR을 시작할 수 없어요. Google Play Services for AR 설치 상태와 카메라 권한을 확인해 주세요.")
                Button(onClick = onRestart) { Text("AR 다시 시작") }
            }
        }
        Column(
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Surface(shape = MaterialTheme.shapes.medium) {
                Text(
                    product.dimensions,
                    Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                )
            }
        }
    }
}
