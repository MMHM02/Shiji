package com.shiji.app.ui.data

import com.shiji.app.ui.components.feedbackClick

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import com.shiji.app.navigation.TabBarClearance
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import com.shiji.app.ui.components.trendCurve
import com.shiji.app.ui.i18n.currentLang
import com.shiji.app.ui.i18n.t
import com.shiji.core.common.i18n.I18nFormats
import com.shiji.core.common.i18n.tr
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shiji.app.ui.theme.*
import com.shiji.core.data.entity.FoodRecordEntity
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * Data dashboard: real weekly trends from Room + data-driven AI suggestion cards.
 * Suggestions are computed from actual records; tapping "追问" hands a
 * pre-filled question to the AI advisor.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DataScreen(
    modifier: Modifier = Modifier,
    weekRecords: List<FoodRecordEntity> = emptyList(),
    todayRecords: List<FoodRecordEntity> = emptyList(),
    calorieTarget: Double = 2000.0,
    proteinTarget: Double = 60.0,
    fatTarget: Double = 65.0,
    onNavigateToDietLog: () -> Unit = {},
    onNavigateToWeight: () -> Unit = {},
    onNavigateToAIChat: (String) -> Unit = {}
) {
    val today = LocalDate.now()

    // ---- real aggregations ----
    val dailyCalories = todayRecords.sumOf { it.calories }.toInt()
    val dailyProtein = todayRecords.sumOf { it.proteinGrams }.toInt()
    val dailyCarbs = todayRecords.sumOf { it.carbsGrams }.toInt()
    val dailyFat = todayRecords.sumOf { it.fatGrams }.toInt()

    val weekByDay: List<Pair<LocalDate, Double>> = (6 downTo 0).map { offset ->
        val date = today.minusDays(offset.toLong())
        date to weekRecords.filter { it.recordDate == date.toString() }.sumOf { it.calories }
    }
    val daysLogged = weekByDay.count { it.second > 0 }
    val weekAvgCalories = if (daysLogged > 0) weekByDay.filter { it.second > 0 }
        .map { it.second }.average().toInt() else 0
    val weekAvgProtein = if (daysLogged > 0) {
        weekRecords.groupBy { it.recordDate }
            .filter { it.value.isNotEmpty() }
            .map { (_, rs) -> rs.sumOf { it.proteinGrams } }
            .average().toInt()
    } else 0

    // ---- data-driven suggestions ----
    val suggestions = buildSuggestions(
        daysLogged = daysLogged,
        weekAvgCalories = weekAvgCalories,
        weekAvgProtein = weekAvgProtein,
        calorieTarget = calorieTarget.toInt(),
        proteinTarget = proteinTarget.toInt(),
        todayCalories = dailyCalories
    )

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        t("数据看板", "數據看板", "Analytics", "データ", "Datos", "Analyses"),
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        }
    ) { innerPadding ->
        val activeLang = currentLang()
        val statusZero = t("开始记录", "開始紀錄", "Log first meal", "記録を開始", "Sin registro", "À enregistrer")
        val statusOk = t("已摄入", "已攝取", "Logged", "摂取済み", "Registrado", "Enregistré")
        LazyColumn(
            contentPadding = PaddingValues(bottom = TabBarClearance),
            modifier = Modifier.fillMaxSize().padding(innerPadding).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Section: Today
            item {
                Text("📊 ${t("今日概览", "今日概覽", "Today's Summary", "今日の概要", "Resumen de hoy", "Aperçu du jour")}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(vertical = 8.dp))
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatCard(t("今日热量", "今日熱量", "Calories", "摂取カロリー", "Calorías", "Calories"), "$dailyCalories",
                            if (dailyCalories == 0) statusZero else statusOk,
                            if (dailyCalories == 0) StatStatus.WARN else StatStatus.OK, modifier = Modifier.weight(1f))
                        StatCard(t("今日蛋白", "今日蛋白", "Protein", "たんぱく質", "Proteína", "Protéines"), "${dailyProtein}g",
                            if (dailyProtein == 0) statusZero else statusOk,
                            if (dailyProtein == 0) StatStatus.WARN else StatStatus.OK, modifier = Modifier.weight(1f))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatCard(t("今日碳水", "今日碳水", "Carbs", "炭水化物", "Carbos", "Glucides"), "${dailyCarbs}g",
                            if (dailyCarbs == 0) statusZero else statusOk,
                            if (dailyCarbs == 0) StatStatus.WARN else StatStatus.OK, modifier = Modifier.weight(1f))
                        StatCard(t("今日脂肪", "今日脂肪", "Fat", "脂質", "Grasas", "Lipides"), "${dailyFat}g",
                            if (dailyFat == 0) statusZero else statusOk,
                            if (dailyFat == 0) StatStatus.WARN else StatStatus.OK, modifier = Modifier.weight(1f))
                    }
                }
            }

            // Section: calorie trend (real data)
            item { Spacer(Modifier.height(16.dp)) }
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("📈 ${t("近7天热量", "近7天熱量", "7-Day Calories", "7日間のカロリー", "Calorías 7 días", "Calories 7 jours")}",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold)
                            if (daysLogged > 0) {
                                Text("${t("日均", "日均", "Avg", "平均", "Prom.", "Moy.")} $weekAvgCalories kcal",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                        if (daysLogged < 2) {
                            Box(modifier = Modifier.fillMaxWidth().height(120.dp),
                                contentAlignment = Alignment.Center) {
                                Text(
                                    t("记录 2 天以上后显示趋势图", "紀錄 2 天以上後顯示趨勢圖", "Log at least 2 days to see your trend", "2日以上の記録で推移グラフを表示します", "Registra al menos 2 días para ver la tendencia", "Enregistrez au moins 2 jours pour afficher la courbe"),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            SimpleLineChart(
                                points = weekByDay.map { (date, cal) ->
                                    ChartPoint(I18nFormats.shortMonthDay(date, activeLang), cal.toFloat())
                                },
                                color = MaterialTheme.colorScheme.primary,
                                targetLine = calorieTarget.toFloat(),
                                modifier = Modifier.fillMaxWidth().height(140.dp)
                            )
                        }
                    }
                }
            }

            // Section: AI suggestions (data-driven)
            item { Spacer(Modifier.height(8.dp)) }
            item {
                Text("🤖 ${t("AI 建议", "AI 建議", "AI Insights", "AI アドバイス", "Consejos IA", "Conseils IA")}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(vertical = 8.dp))
            }

            if (suggestions.isEmpty()) {
                item {
                    AiSuggestionCard(
                        header = t("🌱 开始记录吧", "🌱 開始紀錄吧", "🌱 Start Logging", "🌱 記録を始めましょう", "🌱 Empieza a registrar", "🌱 Commencez à noter"),
                        body = t(
                            "记录几天饮食后，这里会出现基于你真实数据的个性化建议。",
                            "紀錄幾天飲食後，這裡會出現基於你真實數據的個人化建議。",
                            "Log meals for a few days to unlock tailored nutrition insights.",
                            "数日分の食事を記録すると、あなた専用のアドバイスが表示されます。",
                            "Registra varios días para ver sugerencias personalizadas.",
                            "Notez vos repas quelques jours pour recevoir des conseils personnalisés."
                        ),
                        actionLabel = t("去记录 →", "去紀錄 →", "Log Meal →", "記録する →", "Registrar →", "Noter →"),
                        onAction = onNavigateToDietLog
                    )
                }
            } else {
                items(suggestions.size) { i ->
                    val s = suggestions[i]
                    AiSuggestionCard(
                        header = s.header,
                        body = s.body,
                        actionLabel = t("追问 AI →", "追問 AI →", "Ask AI →", "AI に聞く →", "Preguntar IA →", "Demander à l'IA →"),
                        onAction = { onNavigateToAIChat(s.followUp) }
                    )
                }
            }

            // Deep AI insight entry
            item {
                val deepPrompt = t(
                    "请全面分析我最近的饮食情况，指出优点和最需要改进的2个问题",
                    "請全面分析我最近的飲食情況，指出優點和最需要改進的2個問題",
                    "Review my recent nutrition logs comprehensively: highlight what's going well and the top 2 areas to improve.",
                    "最近の食事記録を総合的に分析し、良い点と改善すべきポイントを2つ教えてください。",
                    "Analiza mis registros recientes: dime mis puntos fuertes y las 2 mejoras principales.",
                    "Analysez mes repas récents : indiquez mes points forts et les 2 axes d'amélioration prioritaires."
                )
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    onClick = feedbackClick { onNavigateToAIChat(deepPrompt) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("✨", style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(t("AI 深度分析", "AI 深度分析", "AI Deep Dive", "AI 詳細分析", "Análisis profundo IA", "Analyse complète IA"),
                                fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.bodyLarge)
                            Text(t("让 AI 顾问结合你的记录做全面复盘", "讓 AI 顧問結合你的紀錄做全面複盤", "Get a full nutrition review from your real logs", "記録データをもとにAIアドバイザーが総合診断", "Revisión completa según tus registros reales", "Bilan complet basé sur vos vrais repas"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text("→", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            // Quick links
            item { Spacer(Modifier.height(8.dp)) }
            item {
                Column {
                    TextButton(onClick = feedbackClick(onNavigateToDietLog)) {
                        Text("📋 ${t("饮食日志", "飲食日誌", "Food Log", "食事ログ", "Registro", "Journal")} →", color = MaterialTheme.colorScheme.primary)
                    }
                    TextButton(onClick = feedbackClick(onNavigateToWeight)) {
                        Text("⚖️ ${t("体重详情", "體重詳情", "Weight Details", "体重データ", "Detalles de peso", "Suivi du poids")} →", color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

// ==================== suggestion engine ====================

private data class Suggestion(val header: String, val body: String, val followUp: String)

private fun buildSuggestions(
    daysLogged: Int,
    weekAvgCalories: Int,
    weekAvgProtein: Int,
    calorieTarget: Int,
    proteinTarget: Int,
    todayCalories: Int
): List<Suggestion> {
    val list = mutableListOf<Suggestion>()

    if (daysLogged >= 3 && weekAvgProtein > 0 && weekAvgProtein < proteinTarget * 0.8) {
        list += Suggestion(
            tr("💡 蛋白质摄入偏低", "💡 蛋白質攝取偏低", "💡 Low Protein Intake", "💡 たんぱく質が不足気味", "💡 Poca proteína", "💡 Apport faible en protéines"),
            tr(
                "近一周日均蛋白质约 ${weekAvgProtein}g，低于目标 ${proteinTarget}g。建议每餐加入鸡蛋、瘦肉或豆制品。",
                "近一週日均蛋白質約 ${weekAvgProtein}g，低於目標 ${proteinTarget}g。建議每餐加入雞蛋、瘦肉或豆製品。",
                "7-day avg protein is ${weekAvgProtein}g, below your ${proteinTarget}g goal. Try adding eggs, lean meat, or tofu.",
                "過去7日間のたんぱく質平均は${weekAvgProtein}g（目標${proteinTarget}g）です。卵や赤身肉、大豆製品を取り入れましょう。",
                "Tu promedio semanal de proteína es ${weekAvgProtein}g frente a tu meta de ${proteinTarget}g. Añade huevos, pollo o legumbres.",
                "Votre moyenne hebdo est de ${weekAvgProtein}g de protéines (objectif ${proteinTarget}g). Ajoutez œufs, poisson ou tofu."
            ),
            tr(
                "我蛋白质摄入不足，推荐一些方便的高蛋白食物",
                "我蛋白質攝取不足，推薦一些方便的高蛋白食物",
                "My protein intake is low. What are easy high-protein foods you recommend?",
                "たんぱく質が不足しています。手軽にとれる高たんぱく食品を教えてください。",
                "Consumo poca proteína, ¿qué alimentos ricos en proteína y fáciles me recomiendas?",
                "Je manque de protéines, quels aliments simples et riches en protéines me conseillez-vous ?"
            )
        )
    }
    if (daysLogged >= 3 && weekAvgCalories > calorieTarget * 1.15) {
        list += Suggestion(
            tr("🔥 热量持续超标", "🔥 熱量持續超標", "🔥 High Calorie Trend", "🔥 カロリー超過が続いています", "🔥 Calorías elevadas", "🔥 Excédent calorique"),
            tr(
                "近一周日均摄入约 ${weekAvgCalories} kcal，超出目标 ${calorieTarget} kcal。建议减少高糖饮品和油炸食品。",
                "近一週日均攝取約 ${weekAvgCalories} kcal，超出目標 ${calorieTarget} kcal。建議減少含糖飲品和油炸食物。",
                "Weekly avg is ${weekAvgCalories} kcal, above your ${calorieTarget} kcal goal. Cut back on sugary drinks and fried foods.",
                "直近の平均は${weekAvgCalories} kcal（目標${calorieTarget} kcal）です。甘い飲み物や揚げ物を控えてみましょう。",
                "Promedio de ${weekAvgCalories} kcal frente a ${calorieTarget} kcal. Reduce refrescos y fritos.",
                "Moyenne de ${weekAvgCalories} kcal contre ${calorieTarget} kcal. Limitez boissons sucrées et fritures."
            ),
            tr(
                "我总是热量超标，有什么控制热量的实用技巧？",
                "我總是熱量超標，有什麼控制熱量的實用技巧？",
                "I keep going over my calorie goal. Any practical tips to stay on track?",
                "カロリーが超過しがちです。無理なく抑えるコツを教えてください。",
                "Me paso de calorías seguido, ¿qué trucos prácticos me recomiendas?",
                "Je dépasse souvent mon objectif calorique, des astuces simples pour mieux gérer ?"
            )
        )
    }
    if (daysLogged >= 3 && weekAvgCalories > 0 && weekAvgCalories < calorieTarget * 0.6) {
        list += Suggestion(
            tr("⚠️ 热量摄入过低", "⚠️ 熱量攝取過低", "⚠️ Very Low Calories", "⚠️ カロリー摂取が少なすぎます", "⚠️ Calorías muy bajas", "⚠️ Apport très faible"),
            tr(
                "近一周日均摄入约 ${weekAvgCalories} kcal，远低于目标。长期过低会影响代谢，建议规律三餐。",
                "近一週日均攝取約 ${weekAvgCalories} kcal，遠低於目標。長期過低會影響代謝，建議規律三餐。",
                "Weekly avg is ${weekAvgCalories} kcal, well below target. Undereating can slow metabolism — aim for balanced meals.",
                "平均${weekAvgCalories} kcalで目標を大きく下回っています。代謝低下を防ぐため規則正しく食べましょう。",
                "Solo ${weekAvgCalories} kcal diarios de media. Comer demasiado poco afecta el metabolismo.",
                "Seulement ${weekAvgCalories} kcal/jour en moyenne. Un déficit trop fort nuit au métabolisme."
            ),
            tr(
                "吃得太少有什么危害？如何健康地吃够热量？",
                "吃得太少有什麼危害？如何健康地吃夠熱量？",
                "What are the risks of eating too little and how can I meet my calories healthily?",
                "少なすぎる食事のリスクと、健康的に必要カロリーを摂る方法を教えてください。",
                "¿Qué riesgos tiene comer muy poco y cómo alcanzar mis calorías de forma sana?",
                "Quels risques à manger trop peu et comment atteindre mes calories sainement ?"
            )
        )
    }
    if (todayCalories > calorieTarget * 1.2) {
        list += Suggestion(
            tr("🍽️ 今日热量已超标", "🍽️ 今日熱量已超標", "🍽️ Today Over Target", "🍽️ 今日のカロリーが目標超過", "🍽️ Calorías de hoy altas", "🍽️ Objectif dépassé aujourd'hui"),
            tr(
                "今天已摄入 $todayCalories kcal，晚餐建议清淡，如蔬菜沙拉或清蒸类。",
                "今天已攝取 $todayCalories kcal，晚餐建議清淡，如蔬菜沙拉或清蒸類。",
                "You've logged $todayCalories kcal today. Consider a light dinner like steamed veggies and lean protein.",
                "本日すでに$todayCalories kcal摂取しています。夕食はサラダや蒸し料理など軽めがおすすめです。",
                "Llevas $todayCalories kcal hoy. Te conviene una cena ligera con verduras y proteína magra.",
                "Vous totalisez $todayCalories kcal aujourd'hui. Privilégiez un dîner léger et riche en légumes."
            ),
            tr(
                "今天热量超了，晚餐怎么补救？",
                "今天熱量超了，晚餐怎麼補救？",
                "I went over calories today — what should I eat for a balanced light dinner?",
                "今日はカロリーがオーバー気味です。夕食の調整方法を教えてください。",
                "Hoy superé mis calorías, ¿qué cena ligera me conviene?",
                "J'ai dépassé mes calories aujourd'hui, que manger ce soir pour équilibrer ?"
            )
        )
    }
    if (list.isEmpty() && daysLogged >= 3) {
        list += Suggestion(
            tr("✅ 饮食节奏不错", "✅ 飲食節奏不錯", "✅ Great Balance", "✅ 良いペースです", "✅ Muy buen ritmo", "✅ Bon équilibre"),
            tr(
                "近一周摄入整体在目标范围内，继续保持！可以试试多样化蛋白质来源。",
                "近一週攝取整體在目標範圍內，繼續保持！可以試試多樣化蛋白質來源。",
                "Your weekly intake stays right on track — keep it up and vary your protein sources!",
                "過去1週間は目標範囲内で安定しています。この調子で食品のバリエーションを増やしましょう！",
                "Tu ingesta semanal está dentro del objetivo. ¡Sigue así y varía las proteínas!",
                "Votre rythme hebdomadaire est bien dans la cible. Continuez en variant vos protéines !"
            ),
            tr(
                "我的饮食目前不错，还能怎么优化？",
                "我的飲食目前不錯，還能怎麼優化？",
                "My nutrition is on track — how can I optimize micronutrients and variety further?",
                "今の食事バランスは良好ですが、さらに改善できる点はありますか？",
                "Mi dieta va bien ahora mismo, ¿cómo puedo optimizarla aún más?",
                "Mon alimentation est équilibrée, comment l'optimiser encore davantage ?"
            )
        )
    }
    return list.take(3)
}

// ==================== shared pieces ====================

data class ChartPoint(val day: String, val value: Float)

enum class StatStatus { OK, WARN }

@Composable
private fun StatCard(label: String, value: String, status: String, statusType: StatStatus, modifier: Modifier = Modifier) {
    val statusColor = when (statusType) {
        StatStatus.OK -> Success
        StatStatus.WARN -> Warning
    }
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(4.dp))
            Text(value, fontFamily = FontFamily.Monospace,
                style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text(status, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, color = statusColor)
        }
    }
}

@Composable
private fun AiSuggestionCard(header: String, body: String, actionLabel: String, onAction: () -> Unit = {}) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(header, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(8.dp))
            Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = feedbackClick(onAction), modifier = Modifier.align(Alignment.End)) {
                Text(actionLabel, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
private fun SimpleLineChart(
    points: List<ChartPoint>,
    color: Color,
    targetLine: Float?,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val padLeft = 12.dp.toPx()
        val padRight = 12.dp.toPx()
        val padBottom = 8.dp.toPx()
        val padTop = 8.dp.toPx()

        val chartW = w - padLeft - padRight
        val chartH = h - padTop - padBottom

        val maxVal = (points.maxOf { it.value } * 1.15f).coerceAtLeast(targetLine ?: 0f).coerceAtLeast(1f)
        val minVal = 0f

        // Grid lines
        for (i in 0..3) {
            val y = padTop + chartH * i / 3
            drawLine(Color.LightGray.copy(alpha = 0.4f), Offset(padLeft, y), Offset(w - padRight, y), strokeWidth = 1f)
        }

        fun yOf(v: Float) = padTop + chartH * (1 - (v - minVal) / (maxVal - minVal))

        // Target line
        if (targetLine != null) {
            drawLine(
                Color.Gray.copy(alpha = 0.6f), Offset(padLeft, yOf(targetLine)), Offset(w - padRight, yOf(targetLine)),
                strokeWidth = 1.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 4f))
            )
        }

        val plotted = points.mapIndexed { index, point ->
            val fraction = if (points.size == 1) .5f else index.toFloat() / points.lastIndex
            Offset(padLeft + chartW * fraction, yOf(point.value))
        }
        if (plotted.size >= 2) {
            val curve = trendCurve(plotted)
            val area = Path().apply {
                addPath(curve)
                lineTo(plotted.last().x, padTop + chartH)
                lineTo(plotted.first().x, padTop + chartH)
                close()
            }
            drawPath(area, color.copy(alpha = .12f))
            drawPath(curve, color, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round))
        }
        plotted.forEach { drawCircle(color, 4.dp.toPx(), it) }
    }
}
