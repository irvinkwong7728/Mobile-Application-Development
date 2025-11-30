package com.example.assignmenttest

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.State
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.assignmenttest.Repository.FirebaseHomestay
import com.example.assignmenttest.Repository.HomestayFilters
import com.example.assignmenttest.Repository.HomestayRepository
import com.example.assignmenttest.Repository.matchesFilters
import com.example.assignmenttest.Repository.sortedByOption
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class HomestayUiState(
    val isLoading: Boolean = false,
    val homestays: List<FirebaseHomestay> = emptyList(),
    val filteredHomestays: List<FirebaseHomestay> = emptyList(),
    val currentHomestay: FirebaseHomestay? = null,
    val error: String? = null,
    val recentlyViewed: List<FirebaseHomestay> = emptyList(),
    val currentOffers: List<FirebaseHomestay> = emptyList(),
    val recommended: List<FirebaseHomestay> = emptyList(),
    val appliedFilters: HomestayFilters = HomestayFilters(),
    val hasFiltersApplied: Boolean = false
)

@RequiresApi(Build.VERSION_CODES.O)
class HomestayViewModel(
    private val repository: HomestayRepository = HomestayRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomestayUiState())
    val uiState: StateFlow<HomestayUiState> = _uiState.asStateFlow()

    // Store recently viewed homestay IDs in memory
    private val recentlyViewedIds = mutableListOf<String>()
    private var allHomestays: List<FirebaseHomestay> = emptyList()

    init {
        loadHomestays()
        loadSectionData()
    }

    fun refreshHomestays() {
        loadHomestays()
        loadSectionData()
    }

    fun filterHomestaysRealtime(query: String) {
        if (query.isBlank()) {
            _uiState.value = _uiState.value.copy(
                homestays = allHomestays,
                filteredHomestays = allHomestays
            )
        } else {
            val filtered = allHomestays.filter { homestay ->
                homestay.name.contains(query, ignoreCase = true) ||
                        homestay.location.contains(query, ignoreCase = true) ||
                        homestay.address.contains(query, ignoreCase = true) ||
                        homestay.description.contains(query, ignoreCase = true) ||
                        homestay.amenities.any { it.contains(query, ignoreCase = true) }
            }

            _uiState.value = _uiState.value.copy(
                homestays = filtered,
                filteredHomestays = filtered
            )
        }
    }


    @RequiresApi(Build.VERSION_CODES.O)
    fun loadHomestays() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)

            repository.getAllHomestays().collect { result ->
                result.fold(
                    onSuccess = { homestays ->
                        allHomestays = homestays
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            homestays = homestays,
                            filteredHomestays = homestays
                        )
                        updateSectionData(homestays)
                    },
                    onFailure = { exception ->
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            error = exception.message ?: "Unknown error"
                        )
                    }
                )
            }
        }
    }

    fun loadHomestayById(id: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)

            repository.getHomestayById(id).collect { result ->
                result.fold(
                    onSuccess = { homestay ->
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            currentHomestay = homestay
                        )
                        addToRecentlyViewed(id)
                    },
                    onFailure = { exception ->
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            error = exception.message ?: "Unknown error"
                        )
                    }
                )
            }
        }
    }

    fun searchHomestays(query: String) {
        if (query.isBlank()) {
            loadHomestays()
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)

            repository.searchHomestays(query).collect { result ->
                result.fold(
                    onSuccess = { homestays ->
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            homestays = homestays,
                            filteredHomestays = homestays
                        )
                    },
                    onFailure = { exception ->
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            error = exception.message ?: "Unknown error"
                        )
                    }
                )
            }
        }
    }

    // Filter functionality
    fun applyFilters(filters: HomestayFilters) {
        val allHomestays = _uiState.value.homestays
        val filteredHomestays = allHomestays
            .filter { it.matchesFilters(filters) }
            .sortedByOption(filters.sortBy)

        _uiState.value = _uiState.value.copy(
            filteredHomestays = filteredHomestays,
            appliedFilters = filters,
            hasFiltersApplied = isFiltersApplied(filters)
        )
    }

    fun clearFilters() {
        val emptyFilters = HomestayFilters()
        _uiState.value = _uiState.value.copy(
            filteredHomestays = _uiState.value.homestays,
            appliedFilters = emptyFilters,
            hasFiltersApplied = false
        )
    }

    private fun isFiltersApplied(filters: HomestayFilters): Boolean {
        return filters.environment.isNotEmpty() ||
                filters.nearbyActivities.isNotEmpty() ||
                filters.propertyFeatures.isNotEmpty() ||
                filters.stayType.isNotEmpty() ||
                filters.bookingFlexibility.isNotEmpty() ||
                filters.sortBy != "Most Popular"
    }


    // New methods for section management
    private fun addToRecentlyViewed(homestayId: String) {
        recentlyViewedIds.remove(homestayId)
        recentlyViewedIds.add(0, homestayId)
        if (recentlyViewedIds.size > 15) {
            recentlyViewedIds.removeAt(recentlyViewedIds.size - 1)
        }
        updateRecentlyViewed()
    }

    private fun updateRecentlyViewed() {
        val allHomestays = _uiState.value.homestays
        val recentlyViewed = recentlyViewedIds.mapNotNull { id ->
            allHomestays.find { it.id == id }
        }.take(15)

        _uiState.value = _uiState.value.copy(recentlyViewed = recentlyViewed)
    }

    private fun loadSectionData() {
        viewModelScope.launch {
            repository.getAllHomestays().collect { result ->
                result.fold(
                    onSuccess = { homestays ->
                        updateSectionData(homestays)
                    },
                    onFailure = { /* Handle error if needed */ }
                )
            }
        }
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun updateSectionData(homestays: List<FirebaseHomestay>) {
        val currentOffers = repository.getHomestaysWithSpecialPrices(homestays).take(15)
        val recommended = homestays.sortedByDescending { it.rating }.take(15)
        val recentlyViewed = recentlyViewedIds.mapNotNull { id ->
            homestays.find { it.id == id }
        }.take(15)

        _uiState.value = _uiState.value.copy(
            currentOffers = currentOffers,
            recommended = recommended,
            recentlyViewed = recentlyViewed
        )
    }

}