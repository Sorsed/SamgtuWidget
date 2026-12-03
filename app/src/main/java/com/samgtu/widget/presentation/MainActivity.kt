package com.samgtu.widget.presentation

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.samgtu.widget.SamgtuApp
import com.samgtu.widget.domain.model.SamgtuBuildings
import com.samgtu.widget.widget.SamgtuWidgetReceiver
import kotlinx.coroutines.flow.collectLatest

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels {
        val container = SamgtuApp.container(applicationContext)
        MainViewModel.Factory(container.repository, applicationContext)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            MaterialTheme {
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                val snackbarHostState = remember { SnackbarHostState() }

                LaunchedEffect(viewModel) {
                    viewModel.messages.collectLatest { msg ->
                        snackbarHostState.showSnackbar(msg)
                    }
                }

                MainScreen(
                    state = state,
                    snackbarHostState = snackbarHostState,
                    onRefresh = viewModel::refreshSchedule,
                    onOpenGroupPicker = viewModel::openGroupPicker,
                    onCloseGroupPicker = viewModel::closeGroupPicker,
                    onSelectFaculty = viewModel::selectFaculty,
                    onSelectCourse = viewModel::selectCourse,
                    onSearchChange = viewModel::updateGroupSearch,
                    onSelectGroup = viewModel::selectGroup,
                    onSelectManualGroup = viewModel::selectGroupByManualId,
                    onToggleWeek = viewModel::toggleWeekTab,
                    onPinWidget = ::requestPinWidget,
                    onOpenFilterDialog = viewModel::openFilterDialog,
                    onCloseFilterDialog = viewModel::closeFilterDialog,
                    onToggleHidePe = viewModel::setHidePe,
                    onToggleHiddenDiscipline = viewModel::toggleHiddenDiscipline,
                    onOpenDesignDialog = viewModel::openDesignDialog,
                    onCloseDesignDialog = viewModel::closeDesignDialog,
                    onUpdateAppearance = viewModel::updateAppearance,
                    onResetAppearance = viewModel::resetAppearance,
                    onOpenBuildingMap = ::openBuildingInMaps,
                )
            }
        }
    }

    private fun requestPinWidget() {
        val manager = AppWidgetManager.getInstance(this)
        val provider = ComponentName(this, SamgtuWidgetReceiver::class.java)
        if (manager.isRequestPinAppWidgetSupported) {
            manager.requestPinAppWidget(provider, null, null)
        }
    }

    private fun openBuildingInMaps(buildingNumber: String) {
        val uriString = SamgtuBuildings.geoUri(buildingNumber) ?: return
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(uriString))
        runCatching { startActivity(intent) }
    }
}
