package com.billziri.ui.expenses

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.billziri.data.AppDatabase
import com.billziri.data.ExpenseEntity
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ExpensesViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = AppDatabase.get(app).expenses()

    // Eagerly, so Reports (which shares this) already has the data when it opens.
    val expenses: StateFlow<List<ExpenseEntity>> =
        dao.observeAll().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun save(expense: ExpenseEntity, onDone: () -> Unit) {
        viewModelScope.launch {
            if (expense.id == 0L) dao.insert(expense) else dao.update(expense)
            onDone()
        }
    }

    fun delete(id: Long, onDone: () -> Unit) {
        viewModelScope.launch { dao.delete(id); onDone() }
    }
}
