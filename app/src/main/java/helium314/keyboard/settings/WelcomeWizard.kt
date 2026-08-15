// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings

import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import helium314.keyboard.latin.R
import helium314.keyboard.latin.utils.JniUtils
import helium314.keyboard.latin.utils.NextScreenIcon
import helium314.keyboard.latin.utils.Theme
import helium314.keyboard.latin.utils.UncachedInputMethodManagerUtils
import helium314.keyboard.latin.utils.previewDark
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun WelcomeWizard(
    close: () -> Unit,
    finish: () -> Unit
) {
    val ctx = LocalContext.current
    val imm = ctx.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
    fun determineStep(): Int = when {
        !UncachedInputMethodManagerUtils.isThisImeEnabled(ctx, imm) -> 0
        !UncachedInputMethodManagerUtils.isThisImeCurrent(ctx, imm) -> 2
        else -> 3
    }
    var step by rememberSaveable { mutableIntStateOf(determineStep()) }
    val scope = rememberCoroutineScope { Dispatchers.IO }
    LaunchedEffect(step) {
        if (step == 2)
            scope.launch {
                while (step == 2 && !UncachedInputMethodManagerUtils.isThisImeCurrent(ctx, imm)) {
                    delay(50)
                }
                step = 3
            }
    }
    val appName = stringResource(ctx.applicationInfo.labelRes)

    Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxSize()) {
        if (step == 0) {
            WelcomeStep(appName) { step = 1 }
        } else {
            val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
                step = determineStep()
            }
            StepsScreen(
                step = step,
                appName = appName,
                onStep1Click = {
                    val intent = Intent()
                    intent.action = Settings.ACTION_INPUT_METHOD_SETTINGS
                    intent.addCategory(Intent.CATEGORY_DEFAULT)
                    launcher.launch(intent)
                },
                onStep2Click = imm::showInputMethodPicker,
                onClose = close,
                onFinish = finish,
            )
        }
    }
}

@Composable
private fun WelcomeStep(appName: String, onGetStarted: () -> Unit) {
    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp)
                .padding(top = 40.dp, bottom = 100.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                stringResource(R.string.setup_welcome_title, appName),
                style = MaterialTheme.typography.displaySmall,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (JniUtils.sHaveGestureLib)
                Text(
                    stringResource(R.string.setup_welcome_additional_description),
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp)
                )
            Spacer(Modifier.height(32.dp))
            Image(
                painterResource(R.drawable.setup_welcome_image),
                null,
                contentScale = ContentScale.FillWidth,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp)),
            )
        }
        ExtendedFloatingActionButton(
            onClick = onGetStarted,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(24.dp),
            icon = { NextScreenIcon() },
            text = { Text(stringResource(R.string.setup_start_action)) },
        )
    }
}

@Composable
private fun StepsScreen(
    step: Int,
    appName: String,
    onStep1Click: () -> Unit,
    onStep2Click: () -> Unit,
    onClose: () -> Unit,
    onFinish: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(24.dp),
    ) {
        Text(
            stringResource(R.string.setup_steps_title, appName),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(24.dp))
        StepDots(step)
        Spacer(Modifier.height(24.dp))
        when (step) {
            1 -> StepCard(
                title = stringResource(R.string.setup_step1_title, appName),
                instruction = stringResource(R.string.setup_step1_instruction, appName),
                actionText = stringResource(R.string.setup_step1_action),
                icon = painterResource(R.drawable.ic_setup_key),
                onAction = onStep1Click,
            )
            2 -> Column {
                StepCard(
                    title = stringResource(R.string.setup_step2_title, appName),
                    instruction = stringResource(R.string.setup_step2_instruction, appName),
                    actionText = stringResource(R.string.setup_step2_action),
                    icon = painterResource(R.drawable.ic_setup_select),
                    onAction = onStep2Click,
                )
                Spacer(Modifier.height(12.dp))
                FilledTonalButton(onClick = onClose, modifier = Modifier.fillMaxWidth()) {
                    Icon(painterResource(R.drawable.sym_keyboard_language_switch), null, Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.setup_step3_action))
                }
            }
            else -> Column {
                StepCard(
                    title = stringResource(R.string.setup_step3_title),
                    instruction = stringResource(R.string.setup_step3_instruction, appName),
                    actionText = stringResource(R.string.setup_step3_action),
                    icon = painterResource(R.drawable.sym_keyboard_language_switch),
                    onAction = onClose,
                )
                Spacer(Modifier.height(12.dp))
                FilledTonalButton(onClick = onFinish, modifier = Modifier.fillMaxWidth()) {
                    Icon(painterResource(R.drawable.ic_setup_check), null, Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.setup_finish_action))
                }
            }
        }
    }
}

@Composable
private fun StepDots(step: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (i in 1..3) {
            val active = i == step
            Surface(
                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                shape = CircleShape,
                modifier = Modifier.size(if (active) 10.dp else 8.dp),
            ) {}
        }
    }
}

@Composable
private fun StepCard(
    title: String,
    instruction: String,
    actionText: String,
    icon: Painter,
    onAction: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(20.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(8.dp))
            Text(instruction, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(16.dp))
            FilledTonalButton(onClick = onAction, modifier = Modifier.fillMaxWidth()) {
                Icon(icon, null, Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(actionText)
            }
        }
    }
}

@Preview
@Composable
private fun Preview() {
    Theme(previewDark) {
        Surface {
            WelcomeWizard({}) {  }
        }
    }
}
