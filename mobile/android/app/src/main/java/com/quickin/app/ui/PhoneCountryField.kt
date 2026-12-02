package com.quickin.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quickin.app.PhoneCountryRules
import com.quickin.app.PhoneRules
import com.quickin.app.R
import com.quickin.app.ui.theme.Burgundy
import com.quickin.app.ui.theme.Ink
import com.quickin.app.ui.theme.Muted
import com.quickin.app.ui.theme.Tan

/**
 * A phone field with a country-code button in front of it: flag + `+20 ▾`, and tapping it opens a
 * searchable dialog of every country with its flag and code.
 *
 * Used by sign-up (Guest and Host), "Complete your account", the host application and profile
 * settings — the same picker the website and iOS show. [value] / [onValueChange] carry one string,
 * `+<dial> <national>` ([PhoneCountryRules.join]), so every form keeps validating and sending what
 * it did before. Styled like the boutique [OutlinedTextField]s around it; the number reads
 * left-to-right also under Arabic.
 */
@Composable
fun PhoneCountryField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isError: Boolean = false,
    /** Shown under the field; drawn in [errorColor] when [isError]. */
    supportingText: String? = null,
    errorColor: Color = Color(0xFFB3261E),
    onFocusLost: (() -> Unit)? = null
) {
    var iso by remember { mutableStateOf(PhoneCountryRules.split(value).first) }
    var national by remember { mutableStateOf(PhoneCountryRules.split(value).second) }
    // The form changed the value itself (profile loaded, reset): re-read it — but not our own echo,
    // which would undo a trunk 0 the user can still see.
    if (value != PhoneCountryRules.join(iso, national)) {
        val (i, n) = PhoneCountryRules.split(value, iso)
        iso = i
        national = n
    }

    var dialogOpen by remember { mutableStateOf(false) }
    var wasFocused by remember { mutableStateOf(false) }
    val numberFocus = remember { FocusRequester() }
    var refocus by remember { mutableStateOf(false) }

    val selected = PhoneCountryRules.country(iso) ?: PhoneCountryRules.country(PhoneCountryRules.DEFAULT_ISO)!!
    val locale = LocalConfiguration.current.locales[0]
    val selectedName = remember(selected, locale) {
        java.util.Locale("", selected.iso).getDisplayCountry(locale)
    }
    val pickerLabel = stringResource(R.string.phone_country_label)

    fun emit(newIso: String, newNational: String) {
        iso = newIso
        national = newNational
        onValueChange(PhoneCountryRules.join(newIso, newNational))
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        OutlinedTextField(
            value = national,
            onValueChange = { raw ->
                val typed = PhoneRules.filterInput(raw)
                val compact = typed.replace(" ", "")
                // A full international number typed or pasted picks its own country, so
                // `+966 50…` lands on Saudi Arabia instead of `+20 966…`.
                if (compact.startsWith("+") || compact.startsWith("00")) {
                    val (i, n) = PhoneCountryRules.split(typed, iso)
                    if (n != PhoneCountryRules.digits(typed)) {
                        emit(i, n)
                        return@OutlinedTextField
                    }
                }
                emit(iso, typed)
            },
            label = { Text(label) },
            placeholder = if (iso == "EG") ({ Text("10 1234 5678", color = Muted) }) else null,
            singleLine = true,
            enabled = enabled,
            isError = isError,
            supportingText = supportingText?.let { text ->
                {
                    Text(
                        text,
                        color = if (isError) errorColor else Muted,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )
                }
            },
            leadingIcon = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .padding(start = 8.dp)
                        .clickable(
                            enabled = enabled,
                            role = Role.Button,
                            onClickLabel = pickerLabel
                        ) { dialogOpen = true }
                        .semantics { contentDescription = "$pickerLabel: $selectedName +${selected.dial}" }
                        .padding(horizontal = 6.dp, vertical = 10.dp)
                ) {
                    Text(PhoneCountryRules.flag(selected.iso), fontSize = 20.sp)
                    Text("+${selected.dial}", color = Ink, fontSize = 15.sp)
                    Icon(Icons.Filled.ArrowDropDown, contentDescription = null, tint = Muted, modifier = Modifier.size(18.dp))
                }
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            shape = RoundedCornerShape(18.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Burgundy,
                unfocusedBorderColor = Tan,
                focusedLabelColor = Burgundy,
                cursorColor = Burgundy,
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White,
                errorBorderColor = errorColor,
                errorLabelColor = errorColor,
                errorCursorColor = errorColor,
                errorContainerColor = Color.White
            ),
            modifier = modifier
                .fillMaxWidth()
                .focusRequester(numberFocus)
                .onFocusChanged { focus ->
                    if (focus.isFocused) {
                        wasFocused = true
                    } else if (wasFocused) {
                        wasFocused = false
                        onFocusLost?.invoke()
                    }
                }
        )
    }

    if (dialogOpen) {
        PhoneCountryDialog(
            selectedIso = selected.iso,
            onDismiss = { dialogOpen = false },
            onPick = { picked ->
                emit(picked, national)
                dialogOpen = false
                refocus = true
            }
        )
    }
    // Straight on to the number — the next thing anyone does after picking a code.
    LaunchedEffect(refocus) {
        if (refocus) {
            runCatching { numberFocus.requestFocus() }
            refocus = false
        }
    }
}

@Composable
private fun PhoneCountryDialog(
    selectedIso: String,
    onDismiss: () -> Unit,
    onPick: (String) -> Unit
) {
    val locale = LocalConfiguration.current.locales[0]
    val all = remember(locale) { PhoneCountryRules.named(locale) }
    var query by remember { mutableStateOf("") }
    val results = remember(all, query) { PhoneCountryRules.search(all, query) }
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = all.indexOfFirst { it.country.iso == selectedIso }.coerceAtLeast(0)
    )
    LaunchedEffect(query) { if (query.isNotEmpty()) listState.scrollToItem(0) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.phone_country_label), fontWeight = FontWeight.Bold, color = Ink) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text(stringResource(R.string.phone_country_search)) },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = Muted) },
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Burgundy,
                        unfocusedBorderColor = Tan,
                        focusedLabelColor = Burgundy,
                        cursorColor = Burgundy
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                if (results.isEmpty()) {
                    Text(
                        stringResource(R.string.phone_country_none),
                        color = Muted,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                } else {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(vertical = 8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp)
                    ) {
                        itemsIndexed(results, key = { _, item -> item.country.iso }) { _, item ->
                            val isSelected = item.country.iso == selectedIso
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clickable { onPick(item.country.iso) }
                                    .background(
                                        if (isSelected) Tan.copy(alpha = 0.4f) else Color.Transparent,
                                        RoundedCornerShape(10.dp)
                                    )
                                    .padding(horizontal = 10.dp, vertical = 10.dp)
                            ) {
                                Text(PhoneCountryRules.flag(item.country.iso), fontSize = 20.sp)
                                Text(
                                    item.name,
                                    color = Ink,
                                    fontSize = 15.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text("+${item.country.dial}", color = Muted, fontSize = 14.sp)
                                }
                                if (isSelected) {
                                    Icon(Icons.Filled.Check, contentDescription = null, tint = Burgundy, modifier = Modifier.size(18.dp))
                                } else {
                                    androidx.compose.foundation.layout.Spacer(Modifier.width(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cd_back), color = Burgundy, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}
