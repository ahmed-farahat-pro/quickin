package com.quickin.app.ui

import android.app.TimePickerDialog
import android.text.format.DateFormat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quickin.app.CheckTimes
import com.quickin.app.R
import com.quickin.app.ui.theme.Burgundy
import com.quickin.app.ui.theme.Cream
import com.quickin.app.ui.theme.Ink
import com.quickin.app.ui.theme.Muted
import com.quickin.app.ui.theme.TanDeep

/**
 * The two required check-in / check-out time fields on Add / Edit listing. Each row opens the
 * platform time picker (12/24-hour per the device setting) and writes back a 24-hour "HH:MM"
 * string — see [CheckTimes].
 */
@Composable
fun CheckTimesField(
    checkInTime: String,
    onCheckInTime: (String) -> Unit,
    checkOutTime: String,
    onCheckOutTime: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(R.string.check_times_title) + " *",
            fontWeight = FontWeight.SemiBold,
            color = Ink,
            fontSize = 15.sp,
            modifier = Modifier.padding(top = 4.dp)
        )
        CheckTimeRow(stringResource(R.string.check_times_check_in), checkInTime, CheckTimes.DEFAULT_CHECK_IN, onCheckInTime)
        CheckTimeRow(stringResource(R.string.check_times_check_out), checkOutTime, CheckTimes.DEFAULT_CHECK_OUT, onCheckOutTime)
    }
}

@Composable
private fun CheckTimeRow(label: String, value: String, fallback: String, onChange: (String) -> Unit) {
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Cream)
            .border(BorderStroke(1.dp, TanDeep), shape)
            .clickable {
                val (h, m) = CheckTimes.components(value, fallback)
                TimePickerDialog(
                    context,
                    { _, hour, minute -> onChange(CheckTimes.value(hour, minute)) },
                    h, m,
                    DateFormat.is24HourFormat(context)
                ).show()
            }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = Muted, fontSize = 14.sp)
        Text(
            CheckTimes.display(value, fallback, locale),
            color = Burgundy,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp
        )
    }
}
