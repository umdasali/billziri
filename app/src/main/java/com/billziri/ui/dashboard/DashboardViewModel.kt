package com.billziri.ui.dashboard

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.billziri.data.AppDatabase
import com.billziri.data.InvoiceEntity
import com.billziri.data.InvoiceRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class DashboardViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = InvoiceRepository(AppDatabase.get(app))

    /** All invoices, newest first; the dashboard derives everything from this one live list. */
    val invoices: StateFlow<List<InvoiceEntity>> =
        repo.invoices.observeAll().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val businessName: StateFlow<String> =
        repo.profile.observe().map { it?.name.orEmpty() }.stateIn(viewModelScope, SharingStarted.Eagerly, "")

    var period by mutableStateOf(IncomePeriod.Monthly)
}
