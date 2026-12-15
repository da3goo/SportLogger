package com.sporttracker.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sporttracker.app.core.database.dao.ProgramDao
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class MainViewModel @Inject constructor(
    programDao: ProgramDao,
) : ViewModel() {

    val activeProgramName: StateFlow<String?> = programDao.observeActiveProgram()
        .map { it?.program?.name }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null,
        )
}
