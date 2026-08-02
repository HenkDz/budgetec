package com.budgetec.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.background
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
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.budgetec.MainActivity
import com.budgetec.R
import com.budgetec.data.AppContainer
import com.budgetec.util.Formatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking

class BudgetecWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repository = AppContainer.get(context)
        val left = runBlocking(Dispatchers.IO) { repository.budgetLeftNow() }

        provideContent {
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(ColorProvider(Color.White))
                    .padding(12.dp)
            ) {
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "BUDGETEC",
                        modifier = GlanceModifier.defaultWeight(),
                        style = TextStyle(
                            color = ColorProvider(Color(0xFF047857)),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = "${Formatters.formatDzd(left)} DZD left",
                        style = TextStyle(
                            color = ColorProvider(Color(0xFF1F2937)),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
                Spacer(GlanceModifier.height(10.dp))
                Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    BillButton(GlanceModifier.defaultWeight(), 2000, R.drawable.widget_bill_2000)
                    Spacer(GlanceModifier.width(8.dp))
                    BillButton(GlanceModifier.defaultWeight(), 1000, R.drawable.widget_bill_1000)
                }
                Spacer(GlanceModifier.height(8.dp))
                Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    BillButton(GlanceModifier.defaultWeight(), 500, R.drawable.widget_bill_500)
                    Spacer(GlanceModifier.width(8.dp))
                    CustomButton(GlanceModifier.defaultWeight())
                }
            }
        }
    }
}

@Composable
private fun BillButton(modifier: GlanceModifier, denomination: Int, backgroundRes: Int) {
    val context = LocalContext.current
    val intent = Intent(context, MainActivity::class.java).apply {
        putExtra(MainActivity.EXTRA_BILL, denomination)
    }
    Box(
        modifier = modifier
            .clickable(actionStartActivity(intent))
            .background(ImageProvider(backgroundRes))
            .padding(vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "$denomination",
            style = TextStyle(
                color = ColorProvider(Color.White),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        )
    }
}

@Composable
private fun CustomButton(modifier: GlanceModifier) {
    val context = LocalContext.current
    val intent = Intent(context, MainActivity::class.java).apply {
        putExtra(MainActivity.EXTRA_CUSTOM, true)
    }
    Box(
        modifier = modifier
            .clickable(actionStartActivity(intent))
            .background(ImageProvider(R.drawable.widget_plus))
            .padding(vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "+",
            style = TextStyle(
                color = ColorProvider(Color.White),
                fontSize = 26.sp
            )
        )
    }
}
