package com.quickin.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quickin.app.CompleteIdentityUiState
import com.quickin.app.NameRules
import com.quickin.app.PayoutDraft
import com.quickin.app.ProfileCompletion
import com.quickin.app.ProfileField
import com.quickin.app.R
import com.quickin.app.SignupIdentityRules
import com.quickin.app.SignupRoleRules
import com.quickin.app.ui.theme.Burgundy
import com.quickin.app.ui.theme.CreamPage
import com.quickin.app.ui.theme.Ink
import com.quickin.app.ui.theme.Muted

/**
 * "Complete your profile" (2026-12-02) — BLOCKING, for any account missing mandatory information
 * ([ProfileCompletion]): full name, phone, ID document, and (approved hosts) a payout destination.
 * Shows ONLY the missing fields. [onOpenBookings] lets the user reach their existing trips / host
 * reservations so work already in flight keeps running; Back leaves the app.
 */
@Composable
fun CompleteProfileScreen(
    profile: ProfileCompletion,
    isHost: Boolean,
    initialName: String,
    state: CompleteIdentityUiState,
    onSubmit: (
        fullName: String?, phone: String?, docType: String?, idNumber: String?,
        front: android.net.Uri?, back: android.net.Uri?, payout: PayoutDraft?
    ) -> Unit,
    onFieldEdited: (field: String) -> Unit,
    onOpenBookings: () -> Unit,
    onSignOut: () -> Unit,
    onExitApp: () -> Unit
) {
    BackHandler { onExitApp() }
    val busy = state.isSubmitting
    val form = rememberIdentityFormState()
    var name by rememberSaveable { mutableStateOf(initialName) }
    var payout by remember { mutableStateOf(PayoutDraft()) }
    var attempted by rememberSaveable { mutableStateOf(false) }

    val wantsName = profile.wants(ProfileField.FULL_NAME)
    val wantsPhone = profile.wants(ProfileField.PHONE)
    val wantsDoc = profile.wants(ProfileField.ID_DOCUMENT)
    val wantsPayout = profile.wants(ProfileField.PAYOUT)

    fun localReady(): Boolean {
        if (wantsName && !NameRules.isValid(name)) return false
        val problems = form.problems
        if (wantsPhone && problems.containsKey(SignupIdentityRules.FIELD_PHONE)) return false
        if (wantsDoc && problems.keys.any { it != SignupIdentityRules.FIELD_PHONE }) return false
        if (wantsPayout && !SignupRoleRules.destinationComplete(payout)) return false
        return true
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CreamPage)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(stringResource(R.string.profile_gate_title), color = Ink, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Text(stringResource(R.string.profile_gate_message), color = Muted, fontSize = 14.sp, lineHeight = 20.sp)

        if (wantsName) {
            val nameError = state.fieldErrors["full_name"] ?: nameFieldError(name, attempted)
            OutlinedTextField(
                value = name,
                onValueChange = { name = it; onFieldEdited("full_name") },
                label = { Text(stringResource(R.string.profile_gate_full_name)) },
                singleLine = true,
                enabled = !busy,
                isError = nameError != null,
                supportingText = nameError?.let { { Text(it) } },
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (wantsPhone || wantsDoc) {
            IdentityFormFields(
                form = form,
                enabled = !busy,
                serverErrors = state.fieldErrors,
                onFieldEdited = onFieldEdited,
                showPhone = wantsPhone,
                showDocument = wantsDoc
            )
        }

        if (wantsPayout) {
            MoneyDestinationStep(
                intro = stringResource(R.string.host_apply_payout_intro),
                draft = payout,
                onChange = { payout = it; onFieldEdited("payout") },
                enabled = !busy,
                showLocal = attempted,
                serverError = state.fieldErrors["payout"]
            )
        }

        if (attempted && !localReady()) {
            Text(stringResource(R.string.identity_required_hint), color = Muted, fontSize = 13.sp)
        }
        if (state.error != null && state.fieldErrors.isEmpty()) {
            SignupErrorText(state.error)
        }
        Spacer(Modifier.height(4.dp))
        SignupNavButtons(
            showBack = false,
            primaryLabel = stringResource(R.string.profile_gate_submit),
            busy = busy,
            onBack = {},
            onPrimary = {
                attempted = true
                form.phoneTouched = true
                form.idNumberTouched = true
                if (localReady()) {
                    onSubmit(
                        if (wantsName) NameRules.normalized(name) else null,
                        if (wantsPhone) form.phone else null,
                        if (wantsDoc) form.docType.apiValue else null,
                        if (wantsDoc) form.idNumber else null,
                        if (wantsDoc) form.front else null,
                        if (wantsDoc) form.back else null,
                        if (wantsPayout) payout else null
                    )
                }
            },
            onSkip = null
        )
        Row(modifier = Modifier.align(Alignment.CenterHorizontally)) {
            TextButton(
                onClick = onOpenBookings,
                enabled = !busy,
                colors = ButtonDefaults.textButtonColors(contentColor = Burgundy)
            ) {
                Text(
                    stringResource(if (isHost) R.string.profile_gate_escape_host else R.string.profile_gate_escape_guest),
                    fontWeight = FontWeight.SemiBold
                )
            }
            TextButton(
                onClick = onSignOut,
                enabled = !busy,
                colors = ButtonDefaults.textButtonColors(contentColor = Burgundy)
            ) {
                Text(stringResource(R.string.profile_log_out), fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
