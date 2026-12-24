package com.example.roomit.ui

import androidx.lifecycle.*
import com.example.roomit.DeviceRegistrationWorker
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.*
import com.example.roomit.data.*
import com.example.roomit.ui.account.*
import com.example.roomit.ui.ar.*
import com.example.roomit.ui.cart.*
import com.example.roomit.ui.category.*
import com.example.roomit.ui.product.*
import com.example.roomit.ui.home.HomeViewModel
import com.example.roomit.ui.order.*
import com.example.roomit.ui.preferences.*
import com.example.roomit.ui.store.*
import kotlinx.coroutines.*

internal class RoomitDependencies(app: android.app.Application, state: SavedStateHandle) : AndroidViewModel(app) {
    private val tokens = TokenStore(app)
    var session by androidx.compose.runtime.mutableStateOf<Session?>(null)
        private set
    var checkingSession by androidx.compose.runtime.mutableStateOf(true)
        private set
    var restoreFailed by androidx.compose.runtime.mutableStateOf(false)
        private set
    var loggingOut by androidx.compose.runtime.mutableStateOf(false)
        private set
    var loggedOut by androidx.compose.runtime.mutableStateOf(false)
        private set
    val server = ServerRepository()
    val roomClassifier = com.example.roomit.ml.RoomStyleClassifier(app.assets)



    fun restoreSession() {
        restoreFailed = false
        viewModelScope.launch {
            try {
                session = withContext(Dispatchers.IO) {
                    val token = tokens.read() ?: return@withContext null
                    server.restore(token).also { if (it == null) tokens.clear() }
                }
                cart.bind(session)
                checkingSession = false
                if (session != null) DeviceRegistrationWorker.schedule(getApplication())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                restoreFailed = true
            }
        }
    }

    suspend fun signIn(user: Session) {
        try {
            withContext(Dispatchers.IO) { tokens.save(user.token) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            notifyUser("로그인 정보를 저장하지 못해 다음 실행 시 다시 로그인해야 합니다.")
        }
        withContext(Dispatchers.IO) { NotificationInbox.clear(getApplication()) }
        session = user
        cart.bind(user)
        DeviceRegistrationWorker.schedule(getApplication())
    }

    suspend fun updateProfile(name: String, email: String) {
        val current = checkNotNull(session)
        val updated = server.updateProfile(current.token, name, email)
        if (session === current) {
            session = updated
            if (updated.token != current.token) cart.bind(updated)
        }
    }

    fun signOut() {
        val user = session ?: return
        if (loggingOut) return
        loggingOut = true
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { tokens.clear() }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                loggingOut = false
                notifyUser("로그인 정보를 삭제하지 못했습니다. 다시 시도해 주세요.")
                return@launch
            }
            withContext(Dispatchers.IO) { NotificationInbox.clear(getApplication()) }
            DeviceRegistrationWorker.stop(getApplication())
            if (!server.logout(user)) notifyUser("기기에서만 로그아웃했습니다.")
            cart.bind(null)
            session = null
            loggedOut = true
        }
    }

    private fun notifyUser(message: String) {
        android.widget.Toast.makeText(getApplication(), message, android.widget.Toast.LENGTH_LONG).show()
    }

    private val products = ProductRepository(server)
    private val api = com.example.roomit.data.remote.RetrofitClient.create(
        com.example.roomit.data.remote.RetrofitClient.BASE_URL
    ).create(OrderApi::class.java)
    private val cart = CartRepository(state, products, api, viewModelScope)
    private val orders = OrderRepository(api) { checkNotNull(session).token }

    init { restoreSession() }

    val factory = viewModelFactory {
        initializer { HomeViewModel(createSavedStateHandle(), products) }
        initializer { CategoryViewModel(createSavedStateHandle(), products) }
        initializer { ProductDetailViewModel(products, cart) }
        initializer { CartViewModel(cart) }
        initializer { CheckoutViewModel(createSavedStateHandle(), cart, orders) }
        initializer { OrderViewModel(orders) { products.product(it)?.imageUrl } }
        initializer { RecommendationResultViewModel(products) }
        initializer { ArPlacementViewModel(products) }
        initializer { PreferenceFlowViewModel(createSavedStateHandle()) }
        initializer { MyPageViewModel(createSavedStateHandle(), products, server, { session }, ::notifyUser) }
        initializer { NearbyStoreViewModel(server) }
    }
}
