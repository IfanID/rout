package com.rout.app.ui.aktivitas

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.rout.app.R

/**
 * Dialog konfirmasi menghapus seluruh riwayat.
 *
 * Tugasnya satu: menanyakan dan menunggu jawaban. Yang terjadi setelah
 * jawabannya masuk bukan urusannya, jadi aksinya masuk sebagai parameter.
 */
@Composable
internal fun KonfirmasiHapusDialog(
    onKonfirmasi: () -> Unit,
    onBatal: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme

    Dialog(
        onDismissRequest = onBatal,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        val view = LocalView.current
        SideEffect {
            (view.parent as? DialogWindowProvider)?.window?.setDimAmount(0f)
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.6f))
                .pointerInput(Unit) { detectTapGestures { onBatal() } }
                .padding(16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
                    // Bagian kosong panel tidak boleh menutup dialognya.
                    .pointerInput(Unit) { detectTapGestures { } },
                color = colors.surfaceContainerHigh,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, colors.outline),
                shadowElevation = 8.dp,
            ) {
                Column(Modifier.padding(20.dp)) {
                    Text(
                        text = stringResource(R.string.aktivitas_hapus_judul),
                        fontSize = 16.sp,
                        lineHeight = 22.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.aktivitas_hapus_isi),
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        color = colors.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(20.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        TombolDialog(
                            label = stringResource(R.string.aktivitas_batal),
                            onClick = onBatal,
                            destructive = false,
                        )
                        Spacer(Modifier.width(8.dp))
                        TombolDialog(
                            label = stringResource(R.string.aktivitas_hapus_konfirmasi),
                            onClick = onKonfirmasi,
                            destructive = true,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TombolDialog(
    label: String,
    onClick: () -> Unit,
    destructive: Boolean,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(8.dp)
    val warna = if (destructive) colors.error else colors.onSurface

    Box(
        modifier = Modifier
            .clip(shape)
            .clickable(role = Role.Button, onClick = onClick)
            .border(1.dp, if (destructive) colors.error else colors.outline, shape)
            .heightIn(min = 48.dp)
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = warna,
        )
    }
}
