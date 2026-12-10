package org.example.ui.auth

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import org.example.domain.model.AuthUser
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import org.example.ui.components.FixButton
import org.example.ui.components.FixChip
import org.example.ui.components.FixIcons
import org.example.ui.components.FixInput
import org.example.ui.theme.Fix
import org.example.ui.theme.FixType

/** Экран входа и регистрации (макет «1 · Вход»). */
@Composable
fun LoginScreen(
    onLoggedIn: (AuthUser) -> Unit,
    viewModel: LoginViewModel = viewModel(factory = LoginViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val focusManager = LocalFocusManager.current
    val c = Fix.colors
    val isRegister = state.mode == LoginMode.Register

    fun submit() {
        focusManager.clearFocus()
        viewModel.submit(onLoggedIn)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        // Бренд
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Image(
                imageVector = remember(c.text) { FixIcons.logo(ink = c.text) },
                contentDescription = "ФиксПро",
                modifier = Modifier.size(96.dp),
            )
            Text("ФиксПро", style = FixType.title, color = c.text)
            Text("Мониторинг птицефабрики", style = FixType.body, color = c.textSecondary)
        }

        // Вход / Регистрация
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FixChip(
                text = "Вход",
                selected = !isRegister,
                onClick = { viewModel.switchMode(LoginMode.Login) },
                modifier = Modifier.weight(1f),
            )
            FixChip(
                text = "Регистрация",
                selected = isRegister,
                onClick = { viewModel.switchMode(LoginMode.Register) },
                modifier = Modifier.weight(1f),
            )
        }

        if (isRegister) {
            FixInput(
                label = "ФИО",
                value = state.fullName,
                onValueChange = viewModel::onFullNameChange,
                placeholder = "Фамилия Имя Отчество",
                enabled = !state.isLoading,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            )
        }

        FixInput(
            label = "Email",
            value = state.email,
            onValueChange = viewModel::onEmailChange,
            placeholder = "Email",
            enabled = !state.isLoading,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
        )

        FixInput(
            label = "Пароль",
            value = state.password,
            onValueChange = viewModel::onPasswordChange,
            placeholder = "••••••••",
            enabled = !state.isLoading,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { submit() }),
        )

        if (isRegister) {
            Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
                androidx.compose.material3.Text(
                    text = "Роль",
                    style = FixType.bodyMedium,
                    color = c.textSecondary,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
                ) {
                    UserRole.entries.forEach { role ->
                        FixChip(
                            text = role.label,
                            selected = state.role == role,
                            onClick = { viewModel.onRoleChange(role) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        FixButton(
            text = if (isRegister) "Создать аккаунт" else "Войти",
            onClick = ::submit,
            loading = state.isLoading,
            modifier = Modifier.fillMaxWidth(),
        )

        val (hint, targetMode) = if (isRegister) {
            "Уже есть аккаунт? Войти" to LoginMode.Login
        } else {
            "Нет аккаунта? Зарегистрироваться" to LoginMode.Register
        }
        Text(
            text = hint,
            style = FixType.bodyMedium,
            color = c.link,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { viewModel.switchMode(targetMode) },
        )

        state.error?.let { message ->
            Text(
                text = message,
                style = FixType.body,
                color = c.danger,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = viewModel::dismissError),
            )
        }
    }
}
