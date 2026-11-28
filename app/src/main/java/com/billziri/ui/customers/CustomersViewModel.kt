package com.billziri.ui.customers

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.billziri.data.AppDatabase
import com.billziri.data.CustomerEntity
import com.billziri.data.InvoiceRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CustomersViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = InvoiceRepository(AppDatabase.get(app))

    val customers: StateFlow<List<CustomerEntity>> =
        repo.customers.observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** New customers default to the seller's own state (the common intra-state case). */
    var defaultState by mutableStateOf("27")
        private set

    init {
        viewModelScope.launch { defaultState = repo.ensureProfile().stateCode }
    }

    fun save(customer: CustomerEntity, onDone: () -> Unit) {
        viewModelScope.launch {
            if (customer.id == 0L) repo.customers.insert(customer) else repo.customers.update(customer)
            onDone()
        }
    }

    fun delete(id: Long, onDone: () -> Unit) {
        viewModelScope.launch { repo.customers.delete(id); onDone() }
    }
}
