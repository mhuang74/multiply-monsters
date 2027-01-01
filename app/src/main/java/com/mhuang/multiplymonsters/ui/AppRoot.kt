package com.mhuang.multiplymonsters.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue

@Composable
fun AppRoot(vm: MainViewModel) {
    val progress by vm.progress.collectAsState()

    when (vm.screen) {
        Screen.HOME -> HomeScreen(vm, progress)
        Screen.SESSION -> SessionScreen(vm, progress)
        Screen.COLLECTION -> CollectionScreen(vm, progress)
        Screen.RACE -> RaceScreen(vm, progress)
        Screen.PARENT -> ParentScreen(vm, progress)
    }
}
