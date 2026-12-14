package com.rout.app.runningman.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rout.app.runningman.R

private val KotakBentuk = RoundedCornerShape(10.dp)

/**
 * Kotak cari yang dipakai bersama daftar episode.
 *
 * Satu baris status berdiri di atasnya supaya pemakai tahu berapa episode yang
 * sedang tampil. Border aksen baru muncul saat kotaknya benar-benar difokus,
 * jadi keadaannya terbaca tanpa warna di keadaan biasa.
 *
 * [label] dan [placeholder] diisi tiap pemanggil karena kalimatnya berbeda:
 * daftar Episode by.viu menyebut Viu, daftar Arsip Episode tidak.
 *
 * [side] adalah jarak samping kerangka halaman yang menampungnya, jadi kotak ini
 * selalu segaris dengan baris daftar di atasnya: 16 dp di layar sempit, 24 dp di
 * layar lebar. Latar kotaknya tetap dipasang selebar halaman, cuma isinya yang
 * digeser sejauh itu.
 */
@Composable
internal fun KotakCari(
    status: String,
    kueri: String,
    onKueriChange: (String) -> Unit,
    label: String,
    placeholder: String,
    side: Dp = 16.dp,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    var fokus by remember { mutableStateOf(false) }
    val pengelolaFokus = LocalFocusManager.current
    val hapus = stringResource(R.string.rm_cari_hapus)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.background)
            .padding(start = side, top = 10.dp, end = side, bottom = 12.dp),
    ) {
        // Satu baris saja: status dua baris membuat tinggi kotak cari berubah
        // saat lebarnya bergeser, dan kotaknya terlihat melompat.
        Text(
            text = status,
            modifier = Modifier.padding(bottom = 8.dp),
            fontSize = 12.sp,
            lineHeight = 16.8.sp,
            color = colors.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(KotakBentuk)
                .background(colors.surfaceVariant)
                .border(
                    width = 1.dp,
                    color = if (fokus) colors.primary else colors.outlineVariant,
                    shape = KotakBentuk,
                )
                .padding(start = 14.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_search),
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(10.dp))

            Box(Modifier.weight(1f)) {
                if (kueri.isEmpty()) {
                    Text(
                        text = placeholder,
                        // Jarak tegak yang sama dengan isian di bawahnya supaya
                        // baris pertamanya duduk sejajar dengan teks yang diketik;
                        // tanpa itu placeholder-nya naik setinggi jarak itu.
                        modifier = Modifier
                            .clearAndSetSemantics {}
                            .padding(vertical = 12.dp),
                        fontSize = 15.sp,
                        lineHeight = 21.sp,
                        color = colors.onSurfaceVariant,
                    )
                }
                BasicTextField(
                    value = kueri,
                    onValueChange = onKueriChange,
                    singleLine = true,
                    textStyle = TextStyle(fontSize = 15.sp, color = colors.onSurface),
                    cursorBrush = SolidColor(colors.primary),
                    // Jenis keyboard ditulis eksplisit: KeyboardType.Text tidak
                    // menyalakan saran otomatis di sebagian papan ketik.
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Text,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onDone = { pengelolaFokus.clearFocus() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { contentDescription = label }
                        .onFocusChanged { fokus = it.isFocused }
                        .padding(vertical = 12.dp),
                )
            }

            // Tombol hapus hanya muncul saat ada teks, jadi tidak menyita ruang
            // kosong dan tidak menjadi kontrol mati saat kotaknya masih kosong.
            if (kueri.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(KotakBentuk)
                        .clickable(role = Role.Button) {
                            onKueriChange("")
                            pengelolaFokus.clearFocus()
                        }
                        .semantics { contentDescription = hapus },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_x),
                        contentDescription = null,
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}
