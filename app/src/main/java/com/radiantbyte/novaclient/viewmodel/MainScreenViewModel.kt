package com.radiantbyte.novaclient.viewmodel

import android.content.Context
import androidx.core.content.edit
import androidx.lifecycle.ViewModel
import com.radiantbyte.novaclient.application.AppContext
import com.radiantbyte.novaclient.model.CaptureModeModel
import com.radiantbyte.novaclient.router.main.MainScreenPages
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class MainScreenViewModel : ViewModel() {

    enum class PackageInfoState {
        Loading, Done
    }

    private val gameSettingsSharedPreferences by lazy {
        AppContext.instance.getSharedPreferences("game_settings", Context.MODE_PRIVATE)
    }

    private val _selectedPage = MutableStateFlow(MainScreenPages.HomePage)

    private val _captureModeModel = MutableStateFlow(initialCaptureModeModel())

    private val _packageInfoState = MutableStateFlow(PackageInfoState.Done)

    private val _selectedGame = MutableStateFlow(initialSelectedGame())

    val selectedPage = _selectedPage.asStateFlow()

    val captureModeModel = _captureModeModel.asStateFlow()

    val packageInfoState = _packageInfoState.asStateFlow()

    val selectedGame = _selectedGame.asStateFlow()

    fun selectPage(page: MainScreenPages) {
        _selectedPage.value = page
    }

    fun selectCaptureModeModel(captureModeModel: CaptureModeModel) {
        _captureModeModel.value = captureModeModel
        captureModeModel.to(gameSettingsSharedPreferences)
    }

    private fun initialCaptureModeModel(): CaptureModeModel {
        return CaptureModeModel.from(gameSettingsSharedPreferences)
    }

    private fun initialSelectedGame(): String {
        // Fixed Minecraft as the selected game
        return "com.mojang.minecraftpe"
    }

}