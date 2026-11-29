package com.foodscan.ai.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.foodscan.ai.R
import com.foodscan.ai.ocr.OcrService
import com.foodscan.ai.ui.OcrState
import com.foodscan.ai.ui.OcrViewModel
import com.foodscan.ai.ui.appViewModel
import com.foodscan.ai.ui.common.LoadingState
import com.foodscan.ai.ui.common.MessageState
import com.foodscan.ai.ui.navigation.Nav
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OcrScreen(nav: Nav) {
    val vm = appViewModel { OcrViewModel(it) }
    val state by vm.state.collectAsStateWithLifecycle()
    val script by vm.script.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var pendingUri by rememberSaveable { mutableStateOf<String?>(null) }

    val takePicture = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val uri = pendingUri
        if (ok && uri != null) vm.recognize(Uri.parse(uri))
    }
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) vm.recognize(uri)
    }
    fun launchCamera() {
        val dir = File(context.cacheDir, "ocr").apply { mkdirs() }
        val file = File(dir, "label_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        pendingUri = uri.toString()
        takePicture.launch(uri)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.ocr_title)) },
                navigationIcon = {
                    IconButton(onClick = { if (state is OcrState.Idle) nav.back() else vm.reset() }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.back))
                    }
                },
            )
        },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when (val s = state) {
                OcrState.Idle -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    MessageState(Icons.Rounded.DocumentScanner, stringResource(R.string.ocr_intro_title), stringResource(R.string.ocr_intro_body))
                    Text(stringResource(R.string.ocr_label_language), style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 8.dp)) {
                        FilterChip(selected = script == OcrService.Script.LATIN, onClick = { vm.script.value = OcrService.Script.LATIN },
                            label = { Text(stringResource(R.string.ocr_latin)) })
                        FilterChip(selected = script == OcrService.Script.ARABIC, onClick = { vm.script.value = OcrService.Script.ARABIC },
                            label = { Text(stringResource(R.string.ocr_arabic)) })
                    }
                    if (script == OcrService.Script.ARABIC) {
                        Text(stringResource(R.string.ocr_arabic_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.padding(8.dp))
                    Button(onClick = ::launchCamera, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Rounded.CameraAlt, null); Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.take_photo))
                    }
                    OutlinedButton(
                        onClick = { pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Icon(Icons.Rounded.PhotoLibrary, null); Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.upload_image)) }
                    TextButton(onClick = vm::manualText) {
                        Icon(Icons.Rounded.EditNote, null); Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.type_ingredients))
                    }
                }
                OcrState.DownloadingModel -> LoadingState(stringResource(R.string.ocr_downloading_model))
                OcrState.Recognizing -> LoadingState(stringResource(R.string.ocr_reading))
                is OcrState.Text -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
                    Text(stringResource(R.string.ocr_check_text), style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.padding(4.dp))
                    OutlinedTextField(
                        value = s.text, onValueChange = vm::editText,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 200.dp),
                        label = { Text(stringResource(R.string.ingredients)) },
                    )
                    if (s.text.isBlank()) Text(stringResource(R.string.ocr_empty), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.padding(8.dp))
                    Button(onClick = { vm.analyze(s.text) }, enabled = s.text.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.analyze))
                    }
                }
                is OcrState.Result -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(stringResource(R.string.ocr_result_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    ConflictBanner(s.report.conflicts)
                    GlutenHeroCard(s.report.gluten)
                    AllergensCard(s.report.allergens)
                    IngredientsCard(s.report.ingredients, s.text)
                    OutlinedButton(onClick = vm::reset, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.scan_another_label)) }
                }
                is OcrState.Error -> MessageState(
                    Icons.Rounded.ErrorOutline,
                    stringResource(if (s.modelDownload) R.string.ocr_model_failed else R.string.ocr_failed),
                    stringResource(R.string.err_try_again_body),
                    stringResource(R.string.retry),
                    onAction = vm::reset,
                    modifier = Modifier.align(Alignment.Center),
                )
            }
        }
    }
}
