package com.crowdpulse.app.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.crowdpulse.app.data.CrowdCacheStore
import com.crowdpulse.app.geofence.CrowdGeofenceManager
import com.crowdpulse.app.model.*
import com.crowdpulse.app.network.CrowdWebSocketManager
import com.crowdpulse.app.network.RetrofitInstance
import com.crowdpulse.app.network.SessionManager
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class CrowdPulseUiState(
    val isAuthenticated: Boolean = false,
    val user: UserDto? = null,
    val authLoading: Boolean = false,
    val authError: String? = null,
    val isLoading: Boolean = false,
    val isOfflineFallback: Boolean = false,
    val venues: List<VenueLocationOut> = emptyList(),
    val selectedCategory: String = "All",
    val selectedVenue: VenueLocationOut? = null,
    val alternatives: List<VenueLocationOut> = emptyList(),
    val recentReports: List<CrowdReportResponse> = emptyList(),
    val forecast: VenueForecast? = null,
    val snackbarMessage: String? = null
)

class CrowdPulseViewModel(app: Application) : AndroidViewModel(app) {

    private val cacheStore = CrowdCacheStore(app)
    private val geofenceManager = CrowdGeofenceManager(app)
    private val wsManager = CrowdWebSocketManager()
    val isSocketConnected: StateFlow<Boolean> = wsManager.isConnected

    private val _uiState = MutableStateFlow(CrowdPulseUiState())
    val uiState: StateFlow<CrowdPulseUiState> = _uiState.asStateFlow()

    // VIT Bhopal coordinates matching main.py seeded venues
    private val currentLat = 23.0775
    private val currentLng = 76.8513

    init {
        viewModelScope.launch {
            cacheStore.cachedVenuesFlow.collect { cached ->
                if (_uiState.value.venues.isEmpty() && cached.isNotEmpty()) {
                    _uiState.update { it.copy(venues = cached) }
                }
            }
        }
    }

    fun login(email: String, password: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(authLoading = true, authError = null) }
            try {
                val res = RetrofitInstance.api.login(LoginRequest(email.trim(), password))
                SessionManager.jwtToken = res.accessToken
                SessionManager.currentUser = res.user
                _uiState.update {
                    it.copy(authLoading = false, isAuthenticated = true, user = res.user)
                }
                startLiveSession()
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(authLoading = false, authError = "Invalid email or password")
                }
            }
        }
    }

    fun register(name: String, email: String, password: String, role: String = "USER") {
        viewModelScope.launch {
            _uiState.update { it.copy(authLoading = true, authError = null) }
            try {
                val res = RetrofitInstance.api.register(RegisterRequest(name.trim(), email.trim(), password, role))
                SessionManager.jwtToken = res.accessToken
                SessionManager.currentUser = res.user
                _uiState.update {
                    it.copy(authLoading = false, isAuthenticated = true, user = res.user)
                }
                startLiveSession()
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(authLoading = false, authError = "Registration failed: ${e.localizedMessage}")
                }
            }
        }
    }

    fun enterGuestBrowseMode() {
        SessionManager.jwtToken = null
        SessionManager.currentUser = null
        _uiState.update { it.copy(isAuthenticated = true, user = null) }
        startLiveSession()
    }

    fun logout() {
        wsManager.disconnect()
        SessionManager.jwtToken = null
        SessionManager.currentUser = null
        _uiState.update { CrowdPulseUiState() }
    }

    private fun startLiveSession() {
        refreshVenues()
        wsManager.connect()
        viewModelScope.launch {
            wsManager.updates.collect { upd ->
                cacheStore.patchLiveUpdate(upd.locationId, upd.crowdScore, upd.estimatedWaitMins, upd.lastUpdated)
                _uiState.update { state ->
                    val updatedList = state.venues.map { v ->
                        if (v.id == upd.locationId) {
                            v.copy(
                                crowdScore = upd.crowdScore,
                                estimatedWaitMins = upd.estimatedWaitMins,
                                lastUpdated = upd.lastUpdated
                            )
                        } else v
                    }
                    val updatedSelected = state.selectedVenue?.let { sel ->
                        if (sel.id == upd.locationId) {
                            sel.copy(
                                crowdScore = upd.crowdScore,
                                estimatedWaitMins = upd.estimatedWaitMins,
                                lastUpdated = upd.lastUpdated
                            )
                        } else sel
                    }
                    state.copy(venues = updatedList, selectedVenue = updatedSelected)
                }
            }
        }
    }

    fun refreshVenues(category: String = _uiState.value.selectedCategory) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, selectedCategory = category) }
            try {
                val catParam = if (category == "All") null else category
                val remote = RetrofitInstance.api.getNearbyLocations(currentLat, currentLng, 50.0, catParam)
                if (catParam == null) {
                    cacheStore.saveVenues(remote)
                    geofenceManager.registerVenues(remote)
                }
                _uiState.update {
                    it.copy(isLoading = false, venues = remote, isOfflineFallback = false)
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isOfflineFallback = true,
                        snackbarMessage = "Offline mode: showing cached crowd data"
                    )
                }
            }
        }
    }

    fun openVenueIntelligence(venue: VenueLocationOut) {
        _uiState.update {
            it.copy(selectedVenue = venue, alternatives = emptyList(), recentReports = emptyList(), forecast = null)
        }
        viewModelScope.launch {
            launch {
                runCatching { RetrofitInstance.api.getAlternatives(venue.id) }
                    .onSuccess { alts -> _uiState.update { it.copy(alternatives = alts) } }
            }
            launch {
                runCatching { RetrofitInstance.api.getLocationReports(venue.id) }
                    .onSuccess { reps -> _uiState.update { it.copy(recentReports = reps) } }
            }
            launch {
                runCatching { RetrofitInstance.api.getLocationForecast(venue.id) }
                    .onSuccess { fc -> _uiState.update { it.copy(forecast = fc) } }
            }
        }
    }

    fun closeVenueIntelligence() {
        _uiState.update { it.copy(selectedVenue = null) }
    }

    fun submitCrowdReport(
        locationId: Int,
        crowdLevel: Int,
        queueLength: Int,
        observedWaitMins: Int?,
        comment: String?
    ) {
        if (SessionManager.jwtToken.isNullOrBlank()) {
            _uiState.update { it.copy(snackbarMessage = "Sign in required to submit live crowd reports") }
            return
        }
        viewModelScope.launch {
            try {
                val created = RetrofitInstance.api.submitReport(
                    CrowdReportRequest(
                        locationId = locationId,
                        crowdLevel = crowdLevel,
                        queueLength = queueLength,
                        observedWaitMins = observedWaitMins,
                        comment = comment?.takeIf { it.isNotBlank() }
                    )
                )
                _uiState.update { state ->
                    state.copy(
                        recentReports = listOf(created) + state.recentReports,
                        snackbarMessage = "Report submitted & broadcasted live!"
                    )
                }
                refreshVenues()
            } catch (e: Exception) {
                _uiState.update { it.copy(snackbarMessage = "Failed to post report: ${e.localizedMessage}") }
            }
        }
    }

    fun createLocationAdmin(
        name: String,
        category: String,
        address: String,
        lat: Double,
        lng: Double,
        counters: Int
    ) {
        viewModelScope.launch {
            runCatching {
                RetrofitInstance.api.createLocationAdmin(
                    CreateLocationRequest(name, category, address, lat, lng, defaultCounters = counters)
                )
            }.onSuccess {
                _uiState.update { it.copy(snackbarMessage = "Venue '$name' added") }
                refreshVenues()
            }.onFailure { err ->
                _uiState.update { it.copy(snackbarMessage = "Admin error: ${err.localizedMessage}") }
            }
        }
    }

    fun deleteLocationAdmin(venueId: Int) {
        viewModelScope.launch {
            runCatching { RetrofitInstance.api.deleteLocationAdmin(venueId) }
                .onSuccess {
                    _uiState.update { it.copy(snackbarMessage = "Venue deleted") }
                    refreshVenues()
                }
                .onFailure { err ->
                    _uiState.update { it.copy(snackbarMessage = "Delete failed: ${err.localizedMessage}") }
                }
        }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    override fun onCleared() {
        wsManager.disconnect()
        super.onCleared()
    }
}