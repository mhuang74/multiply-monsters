package com.mhuang.multiplymonsters.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource

/**
 * Shows an English string and its Traditional Chinese mirror together,
 * English first. Used for labels and sentences; pure math and number strings
 * stay single so "7 × 8 =" is not printed twice.
 */
@Composable
fun bilingual(enRes: Int, zhRes: Int, vararg args: Any): String {
    val en = stringResource(enRes, *args)
    val zh = stringResource(zhRes, *args)
    return if (zh.isBlank() || zh == en) en else en + "\n" + zh
}
