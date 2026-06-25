package com.example

import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.calculator.Calculation
import com.example.calculator.CalculatorViewModel
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            var isDarkThemeOverride by remember { mutableStateOf<Boolean?>(null) }
            val systemDarkTheme = isSystemInDarkTheme()
            val darkTheme = isDarkThemeOverride ?: systemDarkTheme

            MyApplicationTheme(darkTheme = darkTheme) {
                Scaffold(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("calculator_scaffold")
                ) { innerPadding ->
                    CalculatorScreen(
                        modifier = Modifier.padding(innerPadding),
                        darkTheme = darkTheme,
                        onToggleTheme = {
                            isDarkThemeOverride = !darkTheme
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun CalculatorScreen(
    modifier: Modifier = Modifier,
    darkTheme: Boolean,
    onToggleTheme: () -> Unit,
    viewModel: CalculatorViewModel = viewModel()
) {
    val input by viewModel.input.collectAsState()
    val realtimeResult by viewModel.realtimeResult.collectAsState()
    val isDegrees by viewModel.isDegrees.collectAsState()
    val isAdvancedOpen by viewModel.isAdvancedOpen.collectAsState()
    val isHistoryOpen by viewModel.isHistoryOpen.collectAsState()
    val isCalculated by viewModel.isCalculated.collectAsState()
    val history by viewModel.history.collectAsState()

    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val screenWidth = configuration.screenWidthDp
    
    val showSideHistory = isLandscape && screenWidth > 600

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
            if (showSideHistory) {
                SideHistoryPanel(
                    history = history,
                    onItemClick = { viewModel.selectHistoryItem(it) },
                    onClearClick = { viewModel.clearHistory() },
                    modifier = Modifier
                        .width(280.dp)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.5f))
                )
                VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                DisplaySection(
                    input = input,
                    realtimeResult = realtimeResult,
                    isDegrees = isDegrees,
                    isCalculated = isCalculated,
                    isDarkTheme = darkTheme,
                    showHistoryIcon = !showSideHistory,
                    onToggleTheme = onToggleTheme,
                    onToggleDegrees = { viewModel.toggleDegrees() },
                    onToggleHistory = { viewModel.toggleHistory() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1.2f)
                )

                Spacer(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(2f)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    if (isLandscape) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ScientificKeypadGrid(
                                onFunctionClick = { viewModel.onFunctionClick(it) },
                                onConstantClick = { viewModel.onConstantClick(it) },
                                onOperatorClick = { viewModel.onOperatorClick(it) },
                                modifier = Modifier
                                    .weight(0.4f)
                                    .fillMaxHeight()
                            )
                            BasicKeypadGrid(
                                viewModel = viewModel,
                                inputVal = input,
                                modifier = Modifier
                                    .weight(0.6f)
                                    .fillMaxHeight()
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(if (isAdvancedOpen) 0.65f else 1f)
                                    .fillMaxHeight()
                            ) {
                                BasicKeypadGrid(
                                    viewModel = viewModel,
                                    inputVal = input
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxHeight(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SlideHandleTab(
                                    isOpen = isAdvancedOpen,
                                    onClick = { viewModel.toggleAdvanced() }
                                )

                                AnimatedVisibility(
                                    visible = isAdvancedOpen,
                                    enter = slideInHorizontally(
                                        initialOffsetX = { it },
                                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                                    ) + fadeIn(),
                                    exit = slideOutHorizontally(
                                        targetOffsetX = { it },
                                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                                    ) + fadeOut()
                                ) {
                                    ScientificKeypadGrid(
                                        onFunctionClick = { viewModel.onFunctionClick(it) },
                                        onConstantClick = { viewModel.onConstantClick(it) },
                                        onOperatorClick = { viewModel.onOperatorClick(it) },
                                        modifier = Modifier
                                            .width(135.dp)
                                            .fillMaxHeight()
                                            .padding(start = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (!showSideHistory) {
            AnimatedVisibility(
                visible = isHistoryOpen,
                enter = slideInVertically(
                    initialOffsetY = { it },
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                ) + fadeIn(),
                exit = slideOutVertically(
                    targetOffsetY = { it },
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                ) + fadeOut(),
                modifier = Modifier.fillMaxSize()
            ) {
                HistoryDrawer(
                    history = history,
                    onItemClick = { viewModel.selectHistoryItem(it) },
                    onClearClick = { viewModel.clearHistory() },
                    onClose = { viewModel.toggleHistory() }
                )
            }
        }
    }
}

@Composable
fun DisplaySection(
    input: String,
    realtimeResult: String,
    isDegrees: Boolean,
    isCalculated: Boolean,
    isDarkTheme: Boolean,
    showHistoryIcon: Boolean,
    onToggleTheme: () -> Unit,
    onToggleDegrees: () -> Unit,
    onToggleHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f))
                    .clickable { onToggleDegrees() }
                    .padding(horizontal = 14.dp, vertical = 6.dp)
                    .testTag("btn_deg_rad_toggle")
            ) {
                Text(
                    text = if (isDegrees) "DEG" else "RAD",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(
                    onClick = onToggleTheme,
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape)
                        .testTag("btn_theme_toggle")
                ) {
                    if (isDarkTheme) {
                        LightModeIcon(color = MaterialTheme.colorScheme.primary)
                    } else {
                        DarkModeIcon(color = MaterialTheme.colorScheme.primary)
                    }
                }

                if (showHistoryIcon) {
                    IconButton(
                        onClick = onToggleHistory,
                        modifier = Modifier
                            .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape)
                            .testTag("btn_history")
                    ) {
                        HistoryIcon(color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val formulaSize = when {
                input.length > 24 -> 20.sp
                input.length > 16 -> 26.sp
                input.length > 10 -> 34.sp
                else -> 46.sp
            }
            
            val animatedFormulaSize by animateFloatAsState(
                targetValue = if (isCalculated) 20f else formulaSize.value,
                animationSpec = spring(stiffness = Spring.StiffnessLow),
                label = "formula_size"
            )
            val animatedFormulaOpacity by animateFloatAsState(
                targetValue = if (isCalculated) 0.5f else 1f,
                animationSpec = spring(stiffness = Spring.StiffnessLow),
                label = "formula_opacity"
            )

            Text(
                text = input.ifEmpty { "0" },
                style = MaterialTheme.typography.displayMedium.copy(
                    fontSize = animatedFormulaSize.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = FontFamily.SansSerif
                ),
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = animatedFormulaOpacity),
                textAlign = TextAlign.End,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("display_formula")
            )

            val resultSize = if (isCalculated) 44.sp else 28.sp
            val animatedResultSize by animateFloatAsState(
                targetValue = resultSize.value,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "result_size"
            )
            val animatedResultOpacity by animateFloatAsState(
                targetValue = if (realtimeResult.isEmpty()) 0f else if (isCalculated) 1f else 0.7f,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "result_opacity"
            )

            Text(
                text = if (isCalculated) realtimeResult else if (realtimeResult.isNotEmpty()) "= $realtimeResult" else "",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = animatedResultSize.sp,
                    fontWeight = if (isCalculated) FontWeight.Bold else FontWeight.Normal,
                    fontFamily = FontFamily.SansSerif
                ),
                color = if (realtimeResult == "Error") MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary.copy(alpha = animatedResultOpacity),
                textAlign = TextAlign.End,
                maxLines = 1,
                overflow = TextOverflow.Clip,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("display_result")
            )
        }
    }
}

@Composable
fun SlideHandleTab(
    isOpen: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .width(22.dp)
            .height(56.dp)
            .clip(RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp))
            .background(MaterialTheme.colorScheme.secondaryContainer)
            .clickable { onClick() }
            .testTag("btn_slide_handle"),
        contentAlignment = Alignment.Center
    ) {
        ChevronIcon(isOpen = isOpen, color = MaterialTheme.colorScheme.onSecondaryContainer)
    }
}

@Composable
fun BasicKeypadGrid(
    viewModel: CalculatorViewModel,
    inputVal: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val rows = listOf(
            listOf("AC", "()", "%", "÷"),
            listOf("7", "8", "9", "×"),
            listOf("4", "5", "6", "-"),
            listOf("1", "2", "3", "+"),
            listOf("0", ".", "⌫", "=")
        )

        rows.forEach { row ->
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                row.forEach { symbol ->
                    val weight = 1f
                    
                    Box(modifier = Modifier.weight(weight)) {
                        when (symbol) {
                            "AC" -> CalculatorButton(
                                symbol = "AC",
                                type = ButtonType.ACTION,
                                onClick = { viewModel.onClearClick() },
                                testTag = "btn_clear"
                            )
                            "()" -> CalculatorButton(
                                symbol = "( )",
                                type = ButtonType.ACTION,
                                onClick = {
                                    val openCount = inputVal.count { it == '(' } - inputVal.count { it == ')' }
                                    val lastChar = inputVal.lastOrNull()
                                    val appendParenthesis = if (openCount > 0 && lastChar != null && 
                                        (lastChar.isDigit() || lastChar == ')' || lastChar == 'π' || lastChar == 'e' || lastChar == '%')) {
                                        ")"
                                    } else {
                                        "("
                                    }
                                    viewModel.onParenthesisClick(appendParenthesis)
                                },
                                testTag = "btn_parentheses"
                            )
                            "%" -> CalculatorButton(
                                symbol = "%",
                                type = ButtonType.ACTION,
                                onClick = { viewModel.onPercentageClick() },
                                testTag = "btn_percent"
                            )
                            "÷" -> CalculatorButton(
                                symbol = "÷",
                                type = ButtonType.OPERATOR,
                                onClick = { viewModel.onOperatorClick("÷") },
                                testTag = "btn_divide"
                            )
                            "×" -> CalculatorButton(
                                symbol = "×",
                                type = ButtonType.OPERATOR,
                                onClick = { viewModel.onOperatorClick("×") },
                                testTag = "btn_multiply"
                            )
                            "-" -> CalculatorButton(
                                symbol = "−",
                                type = ButtonType.OPERATOR,
                                onClick = { viewModel.onOperatorClick("-") },
                                testTag = "btn_minus"
                            )
                            "+" -> CalculatorButton(
                                symbol = "+",
                                type = ButtonType.OPERATOR,
                                onClick = { viewModel.onOperatorClick("+") },
                                testTag = "btn_plus"
                            )
                            "=" -> CalculatorButton(
                                symbol = "=",
                                type = ButtonType.EQUALS,
                                onClick = { viewModel.onEqualClick() },
                                testTag = "btn_equals"
                            )
                            "⌫" -> CalculatorButton(
                                symbol = "⌫",
                                customIcon = { textColor -> BackspaceIcon(color = textColor) },
                                type = ButtonType.ACTION,
                                onClick = { viewModel.onBackspaceClick() },
                                testTag = "btn_backspace"
                            )
                            "." -> CalculatorButton(
                                symbol = ".",
                                type = ButtonType.NUMERIC,
                                onClick = { viewModel.onDecimalClick() },
                                testTag = "btn_dot"
                            )
                            else -> CalculatorButton(
                                symbol = symbol,
                                type = ButtonType.NUMERIC,
                                onClick = { viewModel.onDigitClick(symbol) },
                                testTag = "btn_$symbol"
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ScientificKeypadGrid(
    onFunctionClick: (String) -> Unit,
    onConstantClick: (String) -> Unit,
    onOperatorClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val rows = listOf(
            listOf("sin", "cos", "tan"),
            listOf("ln", "log", "√"),
            listOf("^", "π", "e")
        )

        rows.forEach { row ->
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                row.forEach { symbol ->
                    Box(modifier = Modifier.weight(1f)) {
                        when (symbol) {
                            "π", "e" -> CalculatorButton(
                                symbol = symbol,
                                type = ButtonType.ADVANCED,
                                onClick = { onConstantClick(symbol) },
                                testTag = "btn_$symbol"
                            )
                            "√" -> CalculatorButton(
                                symbol = "√",
                                type = ButtonType.ADVANCED,
                                onClick = { onFunctionClick("sqrt") },
                                testTag = "btn_sqrt"
                            )
                            "^" -> CalculatorButton(
                                symbol = "^",
                                type = ButtonType.ADVANCED,
                                onClick = { onOperatorClick("^") },
                                testTag = "btn_power"
                            )
                            else -> CalculatorButton(
                                symbol = symbol,
                                type = ButtonType.ADVANCED,
                                onClick = { onFunctionClick(symbol) },
                                testTag = "btn_$symbol"
                            )
                        }
                    }
                }
            }
        }
    }
}

enum class ButtonType {
    NUMERIC,
    OPERATOR,
    ACTION,
    EQUALS,
    ADVANCED
}

@Composable
fun CalculatorButton(
    symbol: String,
    type: ButtonType,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    customIcon: (@Composable (Color) -> Unit)? = null,
    testTag: String = ""
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.90f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "button_scale"
    )

    val backgroundColor = when (type) {
        ButtonType.NUMERIC -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        ButtonType.OPERATOR -> MaterialTheme.colorScheme.secondaryContainer
        ButtonType.ACTION -> MaterialTheme.colorScheme.tertiaryContainer
        ButtonType.EQUALS -> MaterialTheme.colorScheme.primary
        ButtonType.ADVANCED -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.9f)
    }

    val textColor = when (type) {
        ButtonType.NUMERIC -> MaterialTheme.colorScheme.onSurface
        ButtonType.OPERATOR -> MaterialTheme.colorScheme.onSecondaryContainer
        ButtonType.ACTION -> MaterialTheme.colorScheme.onTertiaryContainer
        ButtonType.EQUALS -> MaterialTheme.colorScheme.onPrimary
        ButtonType.ADVANCED -> MaterialTheme.colorScheme.primary
    }

    val shape = when (type) {
        ButtonType.EQUALS -> RoundedCornerShape(24.dp)
        else -> RoundedCornerShape(32.dp)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .scale(scale)
            .clip(shape)
            .background(backgroundColor)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(),
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onClick()
                }
            )
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        if (customIcon != null) {
            customIcon(textColor)
        } else {
            Text(
                text = symbol,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = if (symbol.length > 2) 16.sp else 24.sp,
                    fontWeight = if (type == ButtonType.NUMERIC) FontWeight.Normal else FontWeight.Bold,
                    fontFamily = FontFamily.SansSerif
                ),
                color = textColor,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun SideHistoryPanel(
    history: List<Calculation>,
    onItemClick: (Calculation) -> Unit,
    onClearClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .padding(16.dp)
            .testTag("side_history_panel")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "History",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )
            if (history.isNotEmpty()) {
                IconButton(
                    onClick = onClearClick,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Clear History",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (history.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No recent calculations",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                state = rememberLazyListState()
            ) {
                items(history) { item ->
                    HistoryItemCard(item = item, onClick = { onItemClick(item) })
                }
            }
        }
    }
}

@Composable
fun HistoryDrawer(
    history: List<Calculation>,
    onItemClick: (Calculation) -> Unit,
    onClearClick: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.5f))
            .clickable { onClose() }
            .testTag("history_drawer")
    ) {
        Card(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .fillMaxHeight(0.6f)
                .clickable(enabled = false) {},
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(40.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f))
                        .align(Alignment.CenterHorizontally)
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "History",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (history.isNotEmpty()) {
                            IconButton(
                                onClick = onClearClick,
                                modifier = Modifier.background(MaterialTheme.colorScheme.errorContainer, CircleShape)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Clear History",
                                    tint = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                        IconButton(
                            onClick = onClose,
                            modifier = Modifier.background(MaterialTheme.colorScheme.surfaceVariant, CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close History",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (history.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HistoryIcon(
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f),
                                modifier = Modifier.size(48.dp)
                            )
                            Text(
                                text = "No recent calculations",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(history) { item ->
                            HistoryItemCard(item = item, onClick = { onItemClick(item) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HistoryItemCard(
    item: Calculation,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag("history_item_card"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = item.formula,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                textAlign = TextAlign.End,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "= " + item.result,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.End,
                maxLines = 1
            )
        }
    }
}

// Custom Sharp Vectors drawn inline on Canvas (Avoids icon-extended library dependency issues)

@Composable
fun BackspaceIcon(color: Color, modifier: Modifier = Modifier) {
    androidx.compose.foundation.Canvas(modifier = modifier.size(24.dp)) {
        val w = size.width
        val h = size.height
        val path = androidx.compose.ui.graphics.Path().apply {
            moveTo(w * 0.25f, h * 0.5f)
            lineTo(w * 0.5f, h * 0.25f)
            lineTo(w * 0.85f, h * 0.25f)
            lineTo(w * 0.85f, h * 0.75f)
            lineTo(w * 0.5f, h * 0.75f)
            close()
        }
        drawPath(
            path = path,
            color = color,
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx())
        )
        
        val offset = 0.08f
        drawLine(
            color = color,
            start = androidx.compose.ui.geometry.Offset(w * 0.58f, h * (0.5f - offset)),
            end = androidx.compose.ui.geometry.Offset(w * 0.74f, h * (0.5f + offset)),
            strokeWidth = 2.dp.toPx()
        )
        drawLine(
            color = color,
            start = androidx.compose.ui.geometry.Offset(w * 0.74f, h * (0.5f - offset)),
            end = androidx.compose.ui.geometry.Offset(w * 0.58f, h * (0.5f + offset)),
            strokeWidth = 2.dp.toPx()
        )
    }
}

@Composable
fun HistoryIcon(color: Color, modifier: Modifier = Modifier) {
    androidx.compose.foundation.Canvas(modifier = modifier.size(24.dp)) {
        val w = size.width
        val h = size.height
        val r = w * 0.35f
        drawCircle(
            color = color,
            radius = r,
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx())
        )
        drawLine(
            color = color,
            start = androidx.compose.ui.geometry.Offset(w * 0.5f, h * 0.5f),
            end = androidx.compose.ui.geometry.Offset(w * 0.5f, h * 0.25f),
            strokeWidth = 2.dp.toPx()
        )
        drawLine(
            color = color,
            start = androidx.compose.ui.geometry.Offset(w * 0.5f, h * 0.5f),
            end = androidx.compose.ui.geometry.Offset(w * 0.65f, h * 0.5f),
            strokeWidth = 2.dp.toPx()
        )
    }
}

@Composable
fun LightModeIcon(color: Color, modifier: Modifier = Modifier) {
    androidx.compose.foundation.Canvas(modifier = modifier.size(24.dp)) {
        val w = size.width
        val h = size.height
        drawCircle(
            color = color,
            radius = w * 0.2f
        )
        for (i in 0 until 8) {
            val angle = i * Math.PI / 4
            val startX = w * 0.5f + Math.cos(angle).toFloat() * (w * 0.28f)
            val startY = h * 0.5f + Math.sin(angle).toFloat() * (h * 0.28f)
            val endX = w * 0.5f + Math.cos(angle).toFloat() * (w * 0.42f)
            val endY = h * 0.5f + Math.sin(angle).toFloat() * (h * 0.42f)
            drawLine(
                color = color,
                start = androidx.compose.ui.geometry.Offset(startX, startY),
                end = androidx.compose.ui.geometry.Offset(endX, endY),
                strokeWidth = 2.dp.toPx()
            )
        }
    }
}

@Composable
fun DarkModeIcon(color: Color, modifier: Modifier = Modifier) {
    androidx.compose.foundation.Canvas(modifier = modifier.size(24.dp)) {
        val w = size.width
        val h = size.height
        val path = androidx.compose.ui.graphics.Path().apply {
            moveTo(w * 0.35f, h * 0.25f)
            quadraticTo(w * 0.8f, h * 0.5f, w * 0.35f, h * 0.75f)
            quadraticTo(w * 0.55f, h * 0.5f, w * 0.35f, h * 0.25f)
        }
        drawPath(path = path, color = color)
    }
}

@Composable
fun ChevronIcon(isOpen: Boolean, color: Color, modifier: Modifier = Modifier) {
    androidx.compose.foundation.Canvas(modifier = modifier.size(16.dp)) {
        val w = size.width
        val h = size.height
        val path = androidx.compose.ui.graphics.Path().apply {
            if (isOpen) {
                moveTo(w * 0.35f, h * 0.25f)
                lineTo(w * 0.65f, h * 0.5f)
                lineTo(w * 0.35f, h * 0.75f)
            } else {
                moveTo(w * 0.65f, h * 0.25f)
                lineTo(w * 0.35f, h * 0.5f)
                lineTo(w * 0.65f, h * 0.75f)
            }
        }
        drawPath(
            path = path,
            color = color,
            style = androidx.compose.ui.graphics.drawscope.Stroke(
                width = 2.dp.toPx(),
                cap = androidx.compose.ui.graphics.StrokeCap.Round,
                join = androidx.compose.ui.graphics.StrokeJoin.Round
            )
        )
    }
}

@Preview(showBackground = true)
@Composable
fun CalculatorPreview() {
    MyApplicationTheme(darkTheme = false) {
        CalculatorScreen(
            darkTheme = false,
            onToggleTheme = {}
        )
    }
}
