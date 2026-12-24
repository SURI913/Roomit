package com.example.roomit.ui.navigation

import com.example.roomit.checkCameraAccess
import com.example.roomit.showOrderAlert
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.launch
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.lifecycle.ViewModelProvider
import com.example.roomit.data.*
import com.example.roomit.ui.account.*
import com.example.roomit.ui.ar.ArPlacementScreen
import com.example.roomit.ui.ar.ArPlacementViewModel
import com.example.roomit.ui.cart.*
import com.example.roomit.ui.category.*
import com.example.roomit.ui.product.*
import com.example.roomit.ui.components.*
import com.example.roomit.ui.home.HomeScreen
import com.example.roomit.ui.home.HomeViewModel
import com.example.roomit.ui.order.*
import com.example.roomit.ui.preferences.*
import com.example.roomit.ui.store.*

private enum class Page {
    Home,
    Category,
    CategoryProducts,
    Search,
    Detail,
    Style,
    Space,
    Budget,
    Confirm,
    Results,
    Ar,
    Account,
    RoomDiagnosis,
    Settings,
    Notifications,
    PersonalInfo,
    Cart,
    Checkout,
    Complete,
    Store,
    Likes,
    Orders,
    Review,
}

@Composable
internal fun RoomitNavHost() {
    var stack by rememberSaveable { mutableStateOf(arrayListOf(Page.Home.name)) }
    val page = Page.valueOf(stack.last())
    fun open(next: Page) {
        if (page != next) stack = ArrayList(stack + next.name)
    }
    fun back() {
        if (stack.size > 1) stack = ArrayList(stack.dropLast(1))
    }
    fun root(next: Page) {
        stack = arrayListOf(next.name)
    }
    var selectedId by rememberSaveable { mutableLongStateOf(0L) }

    val owner = LocalActivity.current as ComponentActivity
    val dependencies = remember(owner) {
        ViewModelProvider(owner)[com.example.roomit.ui.RoomitDependencies::class.java]
    }
    val provider = remember(owner) { ViewModelProvider(owner, dependencies.factory) }
    val home = provider[HomeViewModel::class.java]
    // 인증 화면은 앱의 탐색 스택에 쌓지 않는다.
    if (dependencies.loggedOut) {
        // 다음 계정으로 장바구니와 주문 내역이 넘어가지 않도록 새로 시작한다.
        LaunchedEffect(owner) {
            owner.startActivity(
                android.content.Intent(owner, owner.javaClass).addFlags(
                    android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK
                )
            )
            owner.finish()
        }
        return
    }
    if (dependencies.checkingSession || dependencies.loggingOut) {
        Box(Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.Center) {
            if (dependencies.restoreFailed) {
                Button(onClick = dependencies::restoreSession) { Text("로그인 정보를 확인하지 못했습니다. 다시 시도") }
            } else {
                CircularProgressIndicator()
            }
        }
        return
    }
    val session = dependencies.session
    if (session == null) {
        AuthScreen(images = home.images, server = dependencies.server) { user ->
            root(Page.Home)
            dependencies.signIn(user)
        }
        return
    }
    if (!dependencies.server.ready) {
        var failed by remember { mutableStateOf(false) }
        LaunchedEffect(failed) {
            if (!failed) {
                try {
                    dependencies.server.loadCatalog()
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (e: Exception) {
                    failed = true
                }
            }
        }
        androidx.compose.foundation.layout.Box(Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.Center) {
            if (failed) {
                Button(onClick = { failed = false }) { Text("상품을 불러오지 못했습니다. 다시 시도") }
            } else {
                CircularProgressIndicator()
            }
        }
        return
    }
    LaunchedEffect(home) { home.loadCatalog() }
    val placement = provider[ArPlacementViewModel::class.java]
    val category = provider[CategoryViewModel::class.java]
    val productDetail = provider[ProductDetailViewModel::class.java]
    val diagnosisStore = remember(owner, session.email) {
        RoomDiagnosisStore(owner, session.email)
    }
    var savedTags by remember(diagnosisStore) { mutableStateOf(emptyList<String>()) }
    val diagnosisScope = rememberCoroutineScope()
    LaunchedEffect(diagnosisStore) {
        try {
            savedTags = diagnosisStore.read()
        } catch (e: android.database.sqlite.SQLiteException) {
            android.widget.Toast.makeText(owner, "진단 결과를 불러오지 못했어요.", android.widget.Toast.LENGTH_SHORT).show()
        }
    }
    var showDiagnosis by rememberSaveable(session.email) { mutableStateOf(false) }
    if (showDiagnosis && savedTags.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { showDiagnosis = false },
            title = { Text("내 방 진단 결과") },
            text = { Text(savedTags.joinToString("  "), fontWeight = FontWeight.Bold) },
            confirmButton = { TextButton(onClick = { showDiagnosis = false }) { Text("닫기") } },
            dismissButton = {
                TextButton(onClick = {
                    showDiagnosis = false
                    diagnosisScope.launch {
                        try {
                            diagnosisStore.clear()
                            savedTags = emptyList()
                        } catch (e: android.database.sqlite.SQLiteException) {
                            android.widget.Toast.makeText(owner, "진단 결과를 삭제하지 못했어요.", android.widget.Toast.LENGTH_SHORT).show()
                        }
                    }
                }) { Text("결과 삭제") }
            },
        )
    }
    val prefs = provider[PreferenceFlowViewModel::class.java]
    val results = provider[RecommendationResultViewModel::class.java]
    val account = provider[MyPageViewModel::class.java]
    val cart = provider[CartViewModel::class.java]
    val checkout = provider[CheckoutViewModel::class.java]
    val order = provider[OrderViewModel::class.java]
    LaunchedEffect(page, session.token) {
        if (page == Page.Account) order.load(reset = true)
    }
    val selected = if (page == Page.Detail || page == Page.Ar || page == Page.Store) productDetail.product(selectedId) else null
    fun detail(id: Long) {
        selectedId = id
        open(Page.Detail)
    }
    fun orderProduct(id: Long) {
        if (productDetail.product(id) != null) detail(id)
        else android.widget.Toast.makeText(owner, "상품을 찾을 수 없습니다.", android.widget.Toast.LENGTH_SHORT).show()
    }
    val pendingOrders = (owner as? com.example.roomit.MainActivity)?.pendingOrders
    LaunchedEffect(pendingOrders?.value) {
        if (pendingOrders?.value == true) {
            pendingOrders.value = false
            if (page != Page.Orders) open(Page.Orders)
        }
    }
    val pending = (owner as? com.example.roomit.MainActivity)?.pendingProduct
    val target = pending?.value
    LaunchedEffect(target) {
        if (target != null) {
            pending?.value = null
            if (productDetail.product(target) != null) {
                if (page == Page.Detail) selectedId = target else detail(target)
            } else {
                android.widget.Toast.makeText(owner, "상품을 찾을 수 없습니다.", android.widget.Toast.LENGTH_SHORT).show()
            }
        }
    }
    fun restartSurvey() {
        stack = ArrayList(stack.takeWhile { it != Page.Style.name && it != Page.Results.name } + Page.Style.name)
    }
    fun openAr(id: Long?) {
        if (!owner.checkCameraAccess() || id == null) return
        selectedId = id
        open(Page.Ar)
    }
    fun addToCart() {
        productDetail.addToCart(selectedId)
        open(Page.Cart)
    }
    fun destination(destination: MainDestination) {
        root(
            when (destination) {
                MainDestination.Home -> Page.Home
                MainDestination.Category -> Page.Category
                MainDestination.Cart -> Page.Cart
                MainDestination.Recommendation -> Page.Style
                MainDestination.Account -> Page.Account
            }
        )
    }
    BackHandler(page != Page.Home && page != Page.Ar) {
        if (stack.size > 1) back() else root(Page.Home)
    }

    val goBack: () -> Unit = { if (stack.size > 1) back() else root(Page.Home) }
    val close: () -> Unit = {
        if (stack.first() == Page.Account.name) root(Page.Account) else root(Page.Home)
    }
    val holder = rememberSaveableStateHolder()
    val reviews = remember(session) { dependencies.server.reviews(session) }
    var reviewProductId by rememberSaveable { mutableLongStateOf(0L) }
    var reviewName by rememberSaveable { mutableStateOf("") }
    var reviewImage by rememberSaveable { mutableStateOf<String?>(null) }
    val snackbar = remember { SnackbarHostState() }
    var profileSaved by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(profileSaved) {
        if (profileSaved) {
            snackbar.showSnackbar("개인정보를 저장했습니다.")
            profileSaved = false
        }
    }
    fun notifications() {
        holder.removeState(Page.Notifications.name)
        open(Page.Notifications)
    }
    fun openSearch() {
        holder.removeState(Page.Search.name)
        open(Page.Search)
    }
    fun resetSurvey() {
        prefs.resetPreferences()
        results.reset()
        listOf(Page.Style, Page.Space, Page.Budget, Page.Confirm, Page.Results).forEach {
            holder.removeState(it.name)
        }
        restartSurvey()
    }
    // 화면이 바뀌어도 하단바를 유지해 이전 탭과 다음 탭을 함께 애니메이션한다.
    val tab = when (page) {
        Page.Search -> if (stack.first() == Page.Home.name) MainDestination.Home else MainDestination.Category
        Page.Home -> MainDestination.Home
        Page.Category, Page.CategoryProducts -> MainDestination.Category
        Page.Cart -> MainDestination.Cart
        Page.Account -> MainDestination.Account
        else -> null
    }
    val backdrop = if (tab != null && android.os.Build.VERSION.SDK_INT >= 31) {
        rememberGraphicsLayer()
    } else null
    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            if (tab != null) {
                RoomitBottomBar(tab, cart.uiState.itemCount, backdrop) { next ->
                    if (next != tab) destination(next)
                }
            }
        },
    ) { padding ->
        ScreenContent(padding, backdrop) {
            holder.SaveableStateProvider(if (page == Page.Detail) "detail-$selectedId" else page.name) {
                when (page) {
                    Page.Home ->
                        HomeScreen(
                            home.uiState,
                            ::openSearch,
                            home::selectCategory,
                            onNotifications = ::notifications,
                            likedIds = account.liked,
                            onToggleLike = account::toggle,
                            onProductClick = ::detail,
                            onArClick = { openAr(placement.featured?.id) },
                            bottomInset = padding.calculateBottomPadding(),
                            images = home.images,
                            onRetry = home::loadCatalog,
                        )
                    Page.Category -> CategoryScreen(
                        category,
                        onOpenList = {
                            holder.removeState(Page.CategoryProducts.name)
                            open(Page.CategoryProducts)
                        },
                        onSearch = ::openSearch,
                    )
                    Page.Search, Page.CategoryProducts, Page.Likes -> ProductListScreen(
                        state = category.uiState,
                        catalog = category.catalog,
                        mode = when (page) {
                            Page.Search -> ProductListMode.SEARCH
                            Page.Likes -> ProductListMode.LIKED
                            else -> ProductListMode.CATEGORY
                        },
                        onSearch = ::openSearch,
                        categories = category.catalog.categoryNames,
                        likedIds = account.liked,
                        onToggleLike = account::toggle,
                        onProduct = ::detail,
                        onBack = goBack,
                    )
                    Page.Detail ->
                        if (selected != null)
                            ProductDetailScreen(
                                selected, reviews,
                                selectedId in account.liked,
                                { account.toggle(selectedId) },
                                goBack,
                                { openAr(selectedId) },
                                ::addToCart,
                                { open(Page.Store) },
                            )
                    Page.Ar ->
                        if (selected?.modelAsset != null)
                            ArPlacementScreen(selected, goBack, placement::loadModel) { addToCart() }
                    Page.Style -> StyleScreen(prefs, goBack, ::resetSurvey) { open(Page.Space) }
                    Page.Space -> SpaceScreen(prefs, goBack, close, ::resetSurvey) { open(Page.Budget) }
                    Page.Budget -> BudgetScreen(prefs, goBack, close, ::resetSurvey) { open(Page.Confirm) }
                    Page.Confirm ->
                        ConfirmScreen(
                            prefs,
                            goBack,
                            close,
                            ::resetSurvey,
                            {
                                results.reset()
                                holder.removeState(Page.Results.name)
                                open(Page.Results)
                            },
                            ::restartSurvey,
                        )
                    Page.Results ->
                        RecommendationResultScreen(
                            prefs,
                            results,
                            onClose = close,
                            onEdit = ::restartSurvey,
                            detail = ::detail,
                        )
                    Page.RoomDiagnosis -> RoomDiagnosisScreen(
                        classifier = dependencies.roomClassifier,
                        onClose = goBack,
                        onSave = { tags ->
                            val saved = diagnosisStore.save(tags)
                            if (saved) {
                                savedTags = tags
                                if (stack.last() == Page.RoomDiagnosis.name) goBack()
                            }
                            saved
                        },
                    )
                    Page.Account ->
                        MyPageScreen(
                            account.likedProducts,
                            order,
                            if (order.loading) "주문 내역을 불러오는 중…" else order.error,
                            ::detail,
                            { open(Page.Settings) },
                            { open(Page.Orders) },
                            { open(Page.Likes) },
                            userName = session.name,
                            onNotifications = ::notifications,
                            diagnosis = savedTags,
                            onDiagnose = { open(Page.RoomDiagnosis) },
                            onResult = { showDiagnosis = true },
                            onUnlike = account::toggle,
                        )
                    Page.Settings ->
                        SettingsScreen(
                            goBack,
                            onLogout = dependencies::signOut,
                            onProfile = {
                                holder.removeState(Page.PersonalInfo.name)
                                open(Page.PersonalInfo)
                            },
                        )
                    Page.PersonalInfo -> PersonalInfoScreen(session, goBack, dependencies::updateProfile) {
                        back()
                        profileSaved = true
                    }
                    Page.Notifications -> NotificationScreen(
                        back = goBack,
                        settings = {
                            holder.removeState(Page.Settings.name)
                            open(Page.Settings)
                        },
                        product = productDetail::product,
                        orders = { open(Page.Orders) },
                        detail = ::detail,
                    )
                    Page.Orders -> OrderHistoryScreen(order, reviews, goBack, ::orderProduct) { item ->
                        reviewProductId = item.productId
                        reviewName = item.productName
                        reviewImage = order.image(item)
                        holder.removeState(Page.Review.name)
                        open(Page.Review)
                    }
                    Page.Review -> ReviewScreen(reviewName, reviewImage, reviewProductId, reviews, goBack)
                    Page.Cart -> CartScreen(cart, dependencies.server) { open(Page.Checkout) }
                    Page.Checkout -> CheckoutScreen(checkout, goBack) {
                        checkout.completed?.let { owner.showOrderAlert(it) }
                        root(Page.Complete)
                    }
                    Page.Complete -> OrderScreen(
                        order = checkout.completed,
                        onOrders = { open(Page.Orders) },
                        onHome = { root(Page.Home) },
                    )
                    Page.Store -> key(selectedId) {
                        NearbyStoreScreen(
                            provider[NearbyStoreViewModel::class.java], selectedId, selected?.name, goBack,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ScreenContent(
    padding: PaddingValues,
    backdrop: GraphicsLayer?,
    content: @Composable () -> Unit,
) {
    // 하단바 자체가 캡처되지 않도록 화면 콘텐츠만 기록한다.
    val capture = if (backdrop == null) Modifier else Modifier.drawWithContent {
        backdrop.record { this@drawWithContent.drawContent() }
        drawLayer(backdrop)
    }
    CompositionLocalProvider(LocalTabBarInset provides padding.calculateBottomPadding()) {
        Box(Modifier.fillMaxSize().then(capture).consumeWindowInsets(padding)) {
            content()
        }
    }
}
