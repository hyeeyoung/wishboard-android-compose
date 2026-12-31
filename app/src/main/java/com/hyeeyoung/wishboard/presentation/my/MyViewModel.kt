package com.hyeeyoung.wishboard.presentation.my

import android.content.Context
import android.net.Uri
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.viewModelScope
import com.hyeeyoung.wishboard.core.extension.onFailure
import com.hyeeyoung.wishboard.data.billing.WishBoardBillingClient
import com.hyeeyoung.wishboard.data.local.WishBoardPreference
import com.hyeeyoung.wishboard.domain.model.user.UserInfo
import com.hyeeyoung.wishboard.domain.model.user.UserProfile
import com.hyeeyoung.wishboard.domain.usecase.auth.PostLogoutUseCase
import com.hyeeyoung.wishboard.domain.usecase.user.GetUserAccountUseCase
import com.hyeeyoung.wishboard.domain.usecase.user.PutPasswordUseCase
import com.hyeeyoung.wishboard.domain.usecase.user.PutUserProfileUseCase
import com.hyeeyoung.wishboard.domain.usecase.user.UpdatePushStateUseCase
import com.hyeeyoung.wishboard.presentation.common.BaseViewModel
import com.hyeeyoung.wishboard.presentation.my.model.MyUiModel
import com.hyeeyoung.wishboard.presentation.my.model.plusBadgeOf
import com.hyeeyoung.wishboard.presentation.my.model.plusMenuOf
import com.hyeeyoung.wishboard.presentation.sign.model.WishBoardState
import com.hyeeyoung.wishboard.presentation.sign.model.snackbar.SnackbarMessage
import com.hyeeyoung.wishboard.presentation.util.WishBoardFormat
import com.hyeeyoung.wishboard.presentation.util.extension.compressImageToMaxSize
import com.hyeeyoung.wishboard.presentation.util.safeLet
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import timber.log.Timber
import java.util.regex.Pattern
import javax.inject.Inject

@HiltViewModel
class MyViewModel @Inject constructor(
    private val localStorage: WishBoardPreference,
    private val getUserAccountUseCase: GetUserAccountUseCase,
    private val putUserProfileUseCase: PutUserProfileUseCase,
    private val updatePushStateUseCase: UpdatePushStateUseCase,
    private val putPasswordUseCase: PutPasswordUseCase,
    private val postLogoutUseCase: PostLogoutUseCase,
    private val billingClient: WishBoardBillingClient,
) : BaseViewModel() {
    private var _uiModel = MutableStateFlow(MyUiModel())
    val uiModel = _uiModel.asStateFlow()

    private var fetchUserInfoJob: Job? = null

    /**
     * 구독 정보가 걸려 있어 마이페이지에 들어올 때마다 항상 서버에서 다시 조회한다.
     * 이미 보여주고 있는 프로필이 있으면 로딩 상태로 바꾸지 않고 조용히 갱신한다.
     */
    fun fetchUserInfo(isRefreshing: Boolean) {
        if (fetchUserInfoJob?.isActive == true) return
        val hasProfile = uiModel.value.fetchProfileState is WishBoardState.Success
        if (isRefreshing || !hasProfile) {
            _uiModel.update {
                it.copy(fetchProfileState = WishBoardState.Loading, isRefreshing = isRefreshing)
            }
        }

        fetchUserInfoJob = viewModelScope.launch {
            getUserAccountUseCase().onSuccess { account ->
                val membership = account.membership
                // 서버에 체험 이력이 없는 미구독 유저는 스토어도 체험 대상이라고 할 때만 체험 문구를 보여준다.
                val needsStoreCheck = membership != null && !membership.isPaid && !membership.hasFreeTrialHistory
                _uiModel.update {
                    it.copy(
                        fetchProfileState = WishBoardState.Success(Unit),
                        userInfo = account.userInfo,
                        // 스토어 확인이 끝나기 전에는 이전에 보여주던 메뉴를 그대로 둔다.
                        plusMenu = if (membership == null || needsStoreCheck) {
                            it.plusMenu
                        } else {
                            plusMenuOf(
                                isPaid = membership.isPaid,
                                hasFreeTrialHistory = membership.hasFreeTrialHistory,
                                isFreeTrialOfferedByStore = false,
                            )
                        },
                        plusBadge = if (membership == null) it.plusBadge else plusBadgeOf(membership),
                        isRefreshing = false,
                    )
                }

                if (needsStoreCheck) {
                    // 스토어에 확인하지 못하면 체험 대상이 아닌 것으로 본다.
                    val isFreeTrialOfferedByStore = billingClient.isFreeTrialOffered() == true
                    _uiModel.update {
                        it.copy(
                            plusMenu = plusMenuOf(
                                isPaid = false,
                                hasFreeTrialHistory = false,
                                isFreeTrialOfferedByStore = isFreeTrialOfferedByStore,
                            ),
                        )
                    }
                }
            }.onFailure { exception, _, _ ->
                // 조용히 갱신하다 실패한 경우에는 보여주던 프로필을 그대로 둔다.
                if (!isRefreshing && hasProfile) return@onFailure
                _uiModel.update {
                    it.copy(fetchProfileState = WishBoardState.Failure, isRefreshing = false)
                }
                updateSnackbarMessage(message = SnackbarMessage.DEFAULT, exception = exception)
            }
        }
    }

    fun updatePushState(isPushAllowed: Boolean) {
        viewModelScope.launch {
            updatePushStateUseCase(isPushAllowed).onSuccess {
                _uiModel.update {
                    it.copy(userInfo = it.userInfo.copy(isPushAllowed = isPushAllowed))
                }
            }.onFailure { exception, _, _ ->
                updateSnackbarMessage(message = SnackbarMessage.DEFAULT, exception = exception)
            }
        }
    }

    fun updateUserProfile(context: Context, afterSuccess: () -> Unit) {
        if (uiModel.value.updateProfileState is WishBoardState.Loading) return
        _uiModel.update {
            it.copy(updateProfileState = WishBoardState.Loading)
        }
        val trimmedName = uiModel.value.nicknameInput.text.trim()
        val file = uiModel.value.imageUriInput?.let { uri ->
            context.compressImageToMaxSize(uri)
        }
        val requestBody = file?.asRequestBody("image/jpeg".toMediaTypeOrNull())

        viewModelScope.launch {
            putUserProfileUseCase(
                userProfile = UserProfile(
                    nickName = trimmedName,
                    profileImage = safeLet(file, requestBody) { file, requestBody ->
                        MultipartBody.Part.createFormData("profileImage", file.name, requestBody)
                    },
                ),
            ).onSuccess {
                localStorage.isTempNickname = false
                _uiModel.update {
                    it.copy(updateProfileState = WishBoardState.Success(Unit))
                }
                afterSuccess()
                updateSnackbarMessage("프로필이 수정되었어요!👩‍🎤")
            }.onFailure { exception, errorCode, _ ->
                _uiModel.update {
                    it.copy(updateProfileState = WishBoardState.Failure)
                }
                when (errorCode) {
                    409 -> _uiModel.update { it.copy(existingNickname = trimmedName) }
                    else -> updateSnackbarMessage(message = SnackbarMessage.DEFAULT, exception = exception)
                }
            }
        }
    }

    fun updatePassword(afterSuccess: () -> Unit) {
        if (uiModel.value.updatePasswordState is WishBoardState.Loading) return
        _uiModel.update {
            it.copy(updatePasswordState = WishBoardState.Loading)
        }
        viewModelScope.launch {
            putPasswordUseCase(uiModel.value.rePasswordInput).onSuccess {
                _uiModel.update {
                    it.copy(updatePasswordState = WishBoardState.Loading)
                }
                updateSnackbarMessage("비밀번호가 변경되었어요!👩‍🎤")
                afterSuccess()
            }.onFailure { exception, _, _ ->
                _uiModel.update {
                    it.copy(updatePasswordState = WishBoardState.Failure)
                }
                updateSnackbarMessage(message = SnackbarMessage.DEFAULT, exception = exception)
            }
        }
    }

    fun logout(afterSuccess: () -> Unit) {
        viewModelScope.launch {
            postLogoutUseCase().onSuccess {
                afterSuccess()
            }.onFailure { exception, _, _ ->
                updateSnackbarMessage(message = SnackbarMessage.DEFAULT, exception = exception)
            }
        }
    }

    fun onNicknameChange(nickname: TextFieldValue) {
        _uiModel.update {
            it.copy(nicknameInput = nickname)
        }
    }

    fun setProfileImageUri(uri: Uri?) {
        Timber.e("uri : $uri")
        _uiModel.update {
            it.copy(imageUriInput = uri)
        }
    }

    fun onPasswordChange(password: String, isRePassword: Boolean) {
        val trimmedPassword = password.trim()

        _uiModel.update {
            if (isRePassword) {
                it.copy(rePasswordInput = trimmedPassword)
            } else {
                val passwordPattern = Pattern.compile(WishBoardFormat.PASSWORD_PATTERN)
                val isValid = if (trimmedPassword.isBlank()) {
                    null
                } else {
                    passwordPattern.matcher(password).matches()
                }
                it.copy(passwordInput = trimmedPassword, isValidPassword = isValid)
            }
        }
    }

    /** 문의하기 메일에 첨부하기 위해 프리퍼런스에 저장된 사용자 이메일을 반환한다. */
    fun getUserEmail(): String = localStorage.userInfo.email

    fun setTokenForProfileImageUri() {
        _uiModel.update {
            it.copy(accessToken = localStorage.accessToken)
        }
    }

    fun setOriginalUserInfo(userInfo: UserInfo) {
        val nicknameInput = if (localStorage.isTempNickname) {
            TextFieldValue()
        } else {
            TextFieldValue(
                text = userInfo.nickname,
                selection = TextRange(userInfo.nickname.length),
            )
        }
        _uiModel.update {
            it.copy(
                userInfo = userInfo,
                nicknameInput = nicknameInput,
            )
        }
    }

    override fun onCleared() {
        billingClient.close()
        super.onCleared()
    }
}
