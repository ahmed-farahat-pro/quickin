package com.quickin.app

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class CalendarSyncUiState(
    val listingId: String? = null,
    val settings: CalendarSyncSettings? = null,
    val isBusy: Boolean = false,
    /** A server refusal code, `"signIn"` or `"failed"`; the screen translates it. */
    val error: String? = null,
    /** Bumped when imported nights may have changed, so the calendar reloads. */
    val changeSeq: Int = 0,
    /** Bumped when a calendar was connected, so the form clears. */
    val addedSeq: Int = 0
)

/**
 * Calendar sync (iCal) for one listing. The server owns every rule and answers each action with
 * the full settings, so nothing is patched locally.
 */
class CalendarSyncViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences(AuthViewModel.PREFS_NAME, Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(CalendarSyncUiState())
    val state: StateFlow<CalendarSyncUiState> = _state.asStateFlow()

    /** Always refetches; the previous listing's link is never shown against this one. */
    fun open(listingId: String) {
        if (_state.value.listingId != listingId) _state.value = CalendarSyncUiState(listingId = listingId)
        run(CalendarSyncAction.Load)
    }

    fun run(action: CalendarSyncAction) {
        val listingId = _state.value.listingId ?: return
        if (_state.value.isBusy) return
        val token = prefs.getString("token", null)?.takeIf { it.isNotBlank() }
        if (token == null) {
            _state.value = _state.value.copy(error = "signIn")
            return
        }
        _state.value = _state.value.copy(isBusy = true, error = null)
        viewModelScope.launch {
            val next = try {
                val settings = BookingService.calendarSync(token, listingId, action)
                val s = _state.value
                val changes = action !is CalendarSyncAction.Load && action !is CalendarSyncAction.Reset
                s.copy(
                    settings = settings,
                    changeSeq = if (changes) s.changeSeq + 1 else s.changeSeq,
                    addedSeq = if (action is CalendarSyncAction.Add) s.addedSeq + 1 else s.addedSeq
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: BookingService.HttpError) {
                _state.value.copy(error = if (e.code == 401) "signIn" else e.errorCode ?: "failed")
            } catch (e: Exception) {
                _state.value.copy(error = "failed")
            }
            // The host may have moved to another listing while this was in flight.
            if (_state.value.listingId == listingId) _state.value = next.copy(isBusy = false)
        }
    }
}
