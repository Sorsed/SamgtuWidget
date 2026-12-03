package com.samgtu.widget.widget

import android.content.Context
import android.os.SystemClock
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalContext
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.itemsIndexed
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.layout.wrapContentHeight
import androidx.glance.layout.wrapContentSize
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.samgtu.widget.R
import com.samgtu.widget.SamgtuApp
import com.samgtu.widget.domain.logic.LessonTimelineCalculator
import com.samgtu.widget.domain.logic.WidgetFeedItem
import com.samgtu.widget.domain.logic.WidgetTimelineState
import com.samgtu.widget.domain.model.Lesson
import com.samgtu.widget.domain.model.SamgtuBuildings
import com.samgtu.widget.domain.model.WidgetAppearanceConfig
import com.samgtu.widget.presentation.MainActivity
import com.samgtu.widget.work.ScheduleSyncWorker

private val DAY_OFFSET_KEY = intPreferencesKey("widget_day_offset")

class SamgtuWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SamgtuWidget()
}

class RefreshWidgetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        ScheduleSyncWorker.enqueueImmediate(context)
        SamgtuWidget().update(context, glanceId)
    }
}

class PrevDayAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        updateAppWidgetState(context, glanceId) { prefs ->
            val current = prefs[DAY_OFFSET_KEY] ?: 0
            prefs[DAY_OFFSET_KEY] = (current - 1).coerceAtLeast(0)
        }
        SamgtuWidget().update(context, glanceId)
    }
}

class NextDayAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        updateAppWidgetState(context, glanceId) { prefs ->
            val current = prefs[DAY_OFFSET_KEY] ?: 0
            prefs[DAY_OFFSET_KEY] = (current + 1).coerceAtMost(13)
        }
        SamgtuWidget().update(context, glanceId)
    }
}

class ResetDayAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        updateAppWidgetState(context, glanceId) { prefs ->
            prefs[DAY_OFFSET_KEY] = 0
        }
        SamgtuWidget().update(context, glanceId)
    }
}

class SamgtuWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(
            DpSize(180.dp, 110.dp),
            DpSize(260.dp, 140.dp),
            DpSize(260.dp, 220.dp),
            DpSize(320.dp, 300.dp),
        )
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = SamgtuApp.container(context).repository.getSnapshot()
        val appearance = snapshot.appearance
        val palette = WidgetPaletteResolver.resolve(context, appearance)

        provideContent {
            val widgetPrefs = currentState<Preferences>()
            val dayOffset = widgetPrefs[DAY_OFFSET_KEY] ?: 0
            val timeline = LessonTimelineCalculator.compute(
                currentWeek = snapshot.currentWeek,
                nextWeek = snapshot.nextWeek,
                groupName = snapshot.selectedGroup?.name,
                dayOffset = dayOffset,
                hidePe = snapshot.hidePe,
                hiddenDisciplines = snapshot.hiddenDisciplines,
            )

            GlanceTheme {
                WidgetContent(
                    timeline = timeline,
                    appearance = appearance,
                    palette = palette,
                )
            }
        }
    }
}

@Composable
private fun WidgetContent(
    timeline: WidgetTimelineState,
    appearance: WidgetAppearanceConfig,
    palette: ResolvedWidgetPalette,
) {
    val outerPadH = if (appearance.compactMode) 8.dp else 10.dp
    val outerPadV = if (appearance.compactMode) 6.dp else 8.dp

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ColorProvider(Color(palette.containerBg)))
            .cornerRadius(appearance.cornerStyle.containerDp.dp)
            .padding(horizontal = outerPadH, vertical = outerPadV),
    ) {
        when (timeline) {
            WidgetTimelineState.NotConfigured -> NotConfiguredBody(palette)
            is WidgetTimelineState.Empty -> EmptyBody(timeline, palette)
            is WidgetTimelineState.Ready -> ReadyBody(timeline, appearance, palette)
        }
    }
}

@Composable
private fun NotConfiguredBody(palette: ResolvedWidgetPalette) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .clickable(actionStartActivity<MainActivity>()),
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "СамГТУ Расписание",
            style = TextStyle(
                color = ColorProvider(Color(palette.primaryText)),
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
            ),
        )
        Spacer(modifier = GlanceModifier.height(4.dp))
        Text(
            text = "Нажмите, чтобы выбрать группу",
            style = TextStyle(
                color = ColorProvider(Color(palette.secondaryText)),
                fontSize = 12.sp,
            ),
        )
    }
}

@Composable
private fun EmptyBody(
    state: WidgetTimelineState.Empty,
    palette: ResolvedWidgetPalette,
) {
    Column(modifier = GlanceModifier.fillMaxSize()) {
        WidgetHeader(
            leftTitle = if (state.dayTitle.isNotBlank()) "${state.dayTitle} • ${state.dateLabel}" else "Расписание",
            rightLabel = "↻",
            dayOffset = state.dayOffset,
            canGoPrev = state.canGoPrev,
            canGoNext = state.canGoNext,
            palette = palette,
        )
        Column(
            modifier = GlanceModifier
                .fillMaxWidth()
                .defaultWeight()
                .clickable(actionStartActivity<MainActivity>()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = state.title,
                style = TextStyle(
                    color = ColorProvider(Color(palette.primaryText)),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                ),
            )
            Spacer(modifier = GlanceModifier.height(2.dp))
            Text(
                text = state.subtitle,
                style = TextStyle(
                    color = ColorProvider(Color(palette.secondaryText)),
                    fontSize = 12.sp,
                ),
            )
        }
    }
}

@Composable
private fun ReadyBody(
    state: WidgetTimelineState.Ready,
    appearance: WidgetAppearanceConfig,
    palette: ResolvedWidgetPalette,
) {
    Column(modifier = GlanceModifier.fillMaxSize()) {
        val refreshText = if (state.updatedAtLabel.isNotBlank()) "↻ ${state.updatedAtLabel}" else "↻"
        WidgetHeader(
            leftTitle = "${state.dayTitle} • ${state.dateLabel}",
            rightLabel = refreshText,
            dayOffset = state.dayOffset,
            canGoPrev = state.canGoPrev,
            canGoNext = state.canGoNext,
            palette = palette,
        )

        Spacer(modifier = GlanceModifier.height(if (appearance.compactMode) 1.dp else 2.dp))

        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .wrapContentHeight(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = state.weekLabel,
                style = TextStyle(
                    color = ColorProvider(Color(palette.secondaryText)),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                ),
                maxLines = 1,
                modifier = GlanceModifier.defaultWeight(),
            )
            Spacer(modifier = GlanceModifier.width(6.dp))
            CountdownOrStatusBadge(state = state, palette = palette)
        }

        Spacer(modifier = GlanceModifier.height(if (appearance.compactMode) 3.dp else 4.dp))

        val itemGap = if (appearance.compactMode) 2.dp else 3.dp
        LazyColumn(
            modifier = GlanceModifier
                .fillMaxWidth()
                .defaultWeight(),
        ) {
            itemsIndexed(
                items = state.feedItems,
                itemId = { index, item ->
                    when (item) {
                        is WidgetFeedItem.LessonItem -> (item.lesson.slotNumber.toLong() shl 16) + index.toLong()
                        is WidgetFeedItem.BreakItem -> item.id.hashCode().toLong()
                    }
                },
            ) { idx, item ->
                Column(modifier = GlanceModifier.fillMaxWidth()) {
                    when (item) {
                        is WidgetFeedItem.LessonItem -> {
                            LessonWidgetRow(
                                lesson = item.lesson,
                                isCurrent = item.isCurrent,
                                appearance = appearance,
                                palette = palette,
                            )
                        }
                        is WidgetFeedItem.BreakItem -> {
                            BreakWidgetRow(label = item.label, palette = palette)
                        }
                    }
                    if (idx < state.feedItems.lastIndex) {
                        Spacer(modifier = GlanceModifier.height(itemGap))
                    }
                }
            }
        }
    }
}

@Composable
private fun CountdownOrStatusBadge(
    state: WidgetTimelineState.Ready,
    palette: ResolvedWidgetPalette,
) {
    val targetMs = state.countdownTargetEpochMillis
    val format = state.countdownFormat
    Box(
        modifier = GlanceModifier
            .background(ColorProvider(Color(palette.pillBg)))
            .cornerRadius(8.dp),
    ) {
        if (targetMs != null && format != null && targetMs > System.currentTimeMillis()) {
            val context = LocalContext.current
            val baseElapsed = SystemClock.elapsedRealtime() + (targetMs - System.currentTimeMillis())
            val rv = RemoteViews(context.packageName, R.layout.widget_countdown_pill).apply {
                setChronometer(R.id.widget_countdown_chronometer, baseElapsed, format, true)
                setChronometerCountDown(R.id.widget_countdown_chronometer, true)
                setTextColor(R.id.widget_countdown_chronometer, palette.pillText)
            }
            AndroidRemoteViews(
                remoteViews = rv,
                modifier = GlanceModifier.wrapContentSize(),
            )
        } else {
            Text(
                text = state.statusText,
                style = TextStyle(
                    color = ColorProvider(Color(palette.pillText)),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                ),
                maxLines = 1,
                modifier = GlanceModifier.padding(horizontal = 7.dp, vertical = 2.dp),
            )
        }
    }
}

@Composable
private fun WidgetHeader(
    leftTitle: String,
    rightLabel: String,
    dayOffset: Int,
    canGoPrev: Boolean,
    canGoNext: Boolean,
    palette: ResolvedWidgetPalette,
) {
    Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (canGoPrev) {
            Box(
                modifier = GlanceModifier
                    .clickable(actionRunCallback<PrevDayAction>())
                    .padding(horizontal = 8.dp, vertical = 1.dp),
            ) {
                Text(
                    text = "‹",
                    style = TextStyle(
                        color = ColorProvider(Color(palette.accent)),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                )
            }
        }

        val titleModifier = if (dayOffset > 0) {
            GlanceModifier
                .defaultWeight()
                .clickable(actionRunCallback<ResetDayAction>())
        } else {
            GlanceModifier.defaultWeight()
        }

        Text(
            text = leftTitle,
            style = TextStyle(
                color = ColorProvider(Color(palette.accent)),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
            ),
            maxLines = 1,
            modifier = titleModifier,
        )

        if (canGoNext) {
            Box(
                modifier = GlanceModifier
                    .clickable(actionRunCallback<NextDayAction>())
                    .padding(horizontal = 8.dp, vertical = 1.dp),
            ) {
                Text(
                    text = "›",
                    style = TextStyle(
                        color = ColorProvider(Color(palette.accent)),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                )
            }
        }

        Box(
            modifier = GlanceModifier
                .clickable(actionRunCallback<RefreshWidgetAction>())
                .padding(horizontal = 6.dp, vertical = 1.dp),
        ) {
            Text(
                text = rightLabel,
                style = TextStyle(
                    color = ColorProvider(Color(palette.secondaryText)),
                    fontSize = 11.sp,
                ),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun BreakWidgetRow(
    label: String,
    palette: ResolvedWidgetPalette,
) {
    Text(
        text = "— $label —",
        style = TextStyle(
            color = ColorProvider(Color(palette.accent)),
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
        ),
        maxLines = 1,
        modifier = GlanceModifier
            .fillMaxWidth()
            .padding(vertical = 1.dp),
    )
}

@Composable
private fun LessonWidgetRow(
    lesson: Lesson,
    isCurrent: Boolean,
    appearance: WidgetAppearanceConfig,
    palette: ResolvedWidgetPalette,
) {
    val bgColor = if (isCurrent) palette.currentCardBg else palette.cardBg
    val placeText = SamgtuBuildings.formatLocation(
        lesson = lesson,
        compact = true,
        includeAddress = appearance.showFullAddress,
    )
    val rowPadV = if (appearance.compactMode) 4.dp else 5.dp

    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .background(ColorProvider(Color(bgColor)))
            .cornerRadius(appearance.cornerStyle.cardDp.dp)
            .clickable(actionStartActivity<MainActivity>())
            .padding(horizontal = 8.dp, vertical = rowPadV),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (appearance.showTypeStrip) {
            val stripColor = if (isCurrent) palette.accent else palette.lessonTypeColor(lesson.lessonType)
            Box(
                modifier = GlanceModifier
                    .width(3.dp)
                    .height(if (appearance.compactMode) 24.dp else 26.dp)
                    .background(ColorProvider(Color(stripColor)))
                    .cornerRadius(2.dp),
            ) {}
            Spacer(modifier = GlanceModifier.width(6.dp))
        }

        Column(modifier = GlanceModifier.width(44.dp)) {
            Text(
                text = lesson.startTime,
                style = TextStyle(
                    color = ColorProvider(Color(palette.primaryText)),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                ),
                maxLines = 1,
            )
            Text(
                text = lesson.endTime,
                style = TextStyle(
                    color = ColorProvider(Color(palette.secondaryText)),
                    fontSize = 10.sp,
                ),
                maxLines = 1,
            )
        }

        Spacer(modifier = GlanceModifier.width(6.dp))

        Column(modifier = GlanceModifier.defaultWeight()) {
            Text(
                text = lesson.discipline,
                style = TextStyle(
                    color = ColorProvider(Color(palette.primaryText)),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                ),
                maxLines = 1,
            )
            Text(
                text = placeText,
                style = TextStyle(
                    color = ColorProvider(Color(palette.secondaryText)),
                    fontSize = 10.sp,
                ),
                maxLines = 1,
            )
        }
    }
}
