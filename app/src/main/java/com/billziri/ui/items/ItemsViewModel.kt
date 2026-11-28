package com.billziri.ui.items

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.billziri.data.AppDatabase
import com.billziri.data.InvoiceRepository
import com.billziri.data.ItemEntity
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ItemsViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = InvoiceRepository(AppDatabase.get(app))

    val items: StateFlow<List<ItemEntity>> =
        repo.items.observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun save(item: ItemEntity, onDone: () -> Unit) {
        viewModelScope.launch {
            if (item.id == 0L) repo.items.insert(item) else repo.items.update(item)
            onDone()
        }
    }

    fun delete(id: Long, onDone: () -> Unit) {
        viewModelScope.launch { repo.items.delete(id); onDone() }
    }
}
