package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.ActivationCode
import com.example.data.model.StoreProfile
import com.example.data.model.SubscriptionPlan
import com.example.data.model.UiLoadState
import com.example.data.model.UserAccount
import com.example.data.repository.FoxgenRepository
import com.example.firebase.formatArabicFirestoreError
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AdminViewModel(
    private val adminUid: String,
    private val repository: FoxgenRepository
) : ViewModel() {

    val usersState: StateFlow<UiLoadState<List<UserAccount>>> = repository.observeAllUsers(adminUid)
        .map<List<UserAccount>, UiLoadState<List<UserAccount>>> { UiLoadState.Success(it) }
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            emit(UiLoadState.Error(formatArabicFirestoreError(fsErr ?: error)))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), UiLoadState.Loading)

    val storesState: StateFlow<List<StoreProfile>> = repository.observeAllStores(adminUid)
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val codesState: StateFlow<UiLoadState<List<ActivationCode>>> = repository.observeAllActivationCodes(adminUid)
        .map<List<ActivationCode>, UiLoadState<List<ActivationCode>>> { UiLoadState.Success(it) }
        .catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            emit(UiLoadState.Error(formatArabicFirestoreError(fsErr ?: error)))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), UiLoadState.Loading)

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    private val _latestGeneratedCodes = MutableStateFlow<List<String>>(emptyList())
    val latestGeneratedCodes: StateFlow<List<String>> = _latestGeneratedCodes.asStateFlow()

    private val _adminBanner = MutableStateFlow<Pair<Boolean, String>?>(null)
    val adminBanner: StateFlow<Pair<Boolean, String>?> = _adminBanner.asStateFlow()

    fun clearBanner() {
        _adminBanner.value = null
    }

    fun generateCodes(plan: SubscriptionPlan, count: Int) {
        viewModelScope.launch {
            _isGenerating.value = true
            val res = repository.generateActivationCodes(plan, count)
            _isGenerating.value = false
            if (res.isSuccess) {
                val codes = res.getOrThrow()
                _latestGeneratedCodes.value = codes
                _adminBanner.value = true to "تم توليد ${codes.size} كود لـ ${plan.titleAr} بنجاح."
            } else {
                _adminBanner.value = false to formatArabicFirestoreError(res.exceptionOrNull())
            }
        }
    }

    fun deleteUnusedCode(code: String) {
        viewModelScope.launch {
            val res = repository.deleteActivationCode(code)
            if (res.isSuccess) {
                _adminBanner.value = true to "تم حذف الكود $code."
            } else {
                _adminBanner.value = false to formatArabicFirestoreError(res.exceptionOrNull())
            }
        }
    }

    fun grantPlanDays(user: UserAccount, plan: SubscriptionPlan) {
        viewModelScope.launch {
            val res = repository.adminToggleUserSubscription(user, plan, plan.durationDays)
            if (res.isSuccess) {
                _adminBanner.value = true to "تم تمديد اشتراك ${user.displayName} (${plan.shortTitleAr})."
            } else {
                _adminBanner.value = false to formatArabicFirestoreError(res.exceptionOrNull())
            }
        }
    }

    fun revokeSubscription(user: UserAccount) {
        viewModelScope.launch {
            val res = repository.adminToggleUserSubscription(user, SubscriptionPlan.NONE, 0)
            if (res.isSuccess) {
                _adminBanner.value = true to "تم إيقاف اشتراك ${user.displayName}."
            } else {
                _adminBanner.value = false to formatArabicFirestoreError(res.exceptionOrNull())
            }
        }
    }
}
