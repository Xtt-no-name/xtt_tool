package com.xtt.toolbox.ui.profile

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.xtt.toolbox.data.AppContainerProvider
import com.xtt.toolbox.data.importing.WritingImageCropSource
import com.xtt.toolbox.data.importing.recycleLater
import com.xtt.toolbox.data.profile.AvatarCrop
import com.xtt.toolbox.data.profile.ProfileRules
import com.xtt.toolbox.domain.writing.WritingImageCropRect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class ProfileUiState(
    val nickname: String = ProfileRules.DEFAULT_NICKNAME,
    val avatarPath: String? = null,
    val avatarVersion: Long = 0,
    val message: String? = null,
    val busy: Boolean = false,
    val cropSource: WritingImageCropSource? = null,
) {
    val avatarFile: File? get() = avatarPath?.let(::File)
}

class ProfileViewModel(application: Application) : AndroidViewModel(application) {
    private val container = AppContainerProvider.get(application)
    private val store = container.profileStore
    private val imageImportService = container.writingImageImportService
    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    init {
        reload()
    }

    fun reload() {
        val profile = store.load()
        _uiState.value = ProfileUiState(
            nickname = profile.nickname,
            avatarPath = profile.avatarFile?.absolutePath,
            avatarVersion = System.currentTimeMillis(),
            cropSource = _uiState.value.cropSource,
        )
    }

    fun updateNickname(raw: String): Boolean {
        val result = store.saveNickname(raw)
        return result.fold(
            onSuccess = { nickname ->
                _uiState.value = _uiState.value.copy(nickname = nickname, message = "昵称已保存")
                true
            },
            onFailure = { error ->
                _uiState.value = _uiState.value.copy(
                    message = error.message ?: "昵称保存失败",
                )
                false
            },
        )
    }

    /** 复用统一源图加载逻辑：完整展示原图，不再预先裁切为正方形。 */
    fun updateAvatar(uri: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(busy = true, message = null)
            imageImportService.loadCropSource(uri).fold(
                onSuccess = { source ->
                    val previous = _uiState.value.cropSource
                    _uiState.value = _uiState.value.copy(
                        busy = false,
                        cropSource = source,
                        message = null,
                    )
                    previous?.takeIf { it !== source }.recycleLater(viewModelScope)
                },
                onFailure = { error ->
                    _uiState.value = _uiState.value.copy(
                        busy = false,
                        message = error.message ?: "头像读取失败",
                    )
                },
            )
        }
    }

    fun cancelAvatarCrop() {
        val source = _uiState.value.cropSource
        _uiState.value = _uiState.value.copy(cropSource = null, busy = false)
        source.recycleLater(viewModelScope)
    }

    fun confirmAvatarCrop(rect: WritingImageCropRect) {
        val state = _uiState.value
        if (state.busy) return
        val source = state.cropSource ?: return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(busy = true)
            val cropped = runCatching {
                withContext(Dispatchers.Default) {
                    imageImportService.cropToSquareBitmap(source, rect, AvatarCrop.OUTPUT_SIZE)
                }
            }.getOrElse { error ->
                _uiState.value = _uiState.value.copy(
                    busy = false,
                    message = error.message ?: "头像裁剪失败",
                )
                return@launch
            }
            store.saveAvatarBitmap(cropped).fold(
                onSuccess = { file ->
                    if (!cropped.isRecycled) cropped.recycle()
                    _uiState.value = _uiState.value.copy(
                        avatarPath = file.absolutePath,
                        avatarVersion = System.currentTimeMillis(),
                        busy = false,
                        cropSource = null,
                        message = "头像已更新",
                    )
                    source.recycleLater(viewModelScope)
                },
                onFailure = { error ->
                    if (!cropped.isRecycled) cropped.recycle()
                    _uiState.value = _uiState.value.copy(
                        busy = false,
                        message = error.message ?: "头像保存失败",
                    )
                },
            )
        }
    }

    fun clearAvatar() {
        val ok = store.clearAvatar()
        _uiState.value = _uiState.value.copy(
            avatarPath = null,
            avatarVersion = System.currentTimeMillis(),
            message = if (ok) "已恢复默认头像" else "默认头像恢复失败",
        )
    }

    fun consumeMessage() {
        _uiState.value = _uiState.value.copy(message = null)
    }

    override fun onCleared() {
        _uiState.value.cropSource?.recycle()
        super.onCleared()
    }
}
