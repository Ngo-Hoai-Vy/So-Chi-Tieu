package com.zyca.sochitieu

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Vẽ icon từ chuỗi path 24x24, dùng chung chuỗi với bản web. */
@Composable
fun Ico(key: String, color: Color, size: Int = 18) {
    val data = iconOf(key)
    val path = remember(data) { PathParser().parsePathString(data).toPath() }
    Canvas(Modifier.size(size.dp)) {
        val k = this.size.minDimension / 24f
        scale(k, k, pivot = androidx.compose.ui.geometry.Offset.Zero) {
            drawPath(
                path,
                color = color,
                style = Stroke(width = 1.7f / k, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
    }
}

@Composable
fun IcoBox(key: String, color: Color, box: Int = 36, icon: Int = 18, radius: Int = 12) {
    Box(
        Modifier.size(box.dp).background(color.copy(alpha = 0.12f), RoundedCornerShape(radius.dp)),
        contentAlignment = Alignment.Center
    ) { Ico(key, color, icon) }
}

@Composable
fun Panel(
    modifier: Modifier = Modifier,
    padding: Int = 16,
    radius: Int = 20,
    fill: Color = S1,
    stroke: Color = Line,
    content: @Composable () -> Unit
) {
    Box(
        modifier
            .fillMaxWidth()
            .background(fill, RoundedCornerShape(radius.dp))
            .border(1.dp, stroke, RoundedCornerShape(radius.dp))
            .padding(padding.dp)
    ) { Column { content() } }
}

@Composable
fun Label(text: String, trailing: String = "") {
    Row(
        Modifier.fillMaxWidth().padding(top = 24.dp, bottom = 11.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        Text(
            text.uppercase(),
            Modifier.weight(1f),
            color = Ink3,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.sp
        )
        if (trailing.isNotEmpty()) Text(trailing, color = Ink2, fontSize = 12.sp)
    }
}

@Composable
fun Dot(color: Color, size: Int = 8) {
    Box(Modifier.size(size.dp).background(color, CircleShape))
}

@Composable
fun TapBox(
    modifier: Modifier = Modifier,
    radius: Int = 15,
    fill: Color = S1,
    stroke: Color = Line,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        modifier
            .background(fill, RoundedCornerShape(radius.dp))
            .border(1.dp, stroke, RoundedCornerShape(radius.dp))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) { content() }
}

@Composable
fun SoftButton(
    text: String,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    danger: Boolean = false,
    onClick: () -> Unit
) {
    TapBox(
        modifier.height(44.dp),
        radius = 13,
        fill = if (primary) Ink else Color.Transparent,
        stroke = if (primary) Ink else if (danger) Down.copy(alpha = 0.5f) else Line2,
        onClick = onClick
    ) {
        Text(
            text,
            color = if (primary) Bg else if (danger) Down else Ink,
            fontSize = 13.sp,
            fontWeight = if (primary) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}

@Composable
fun Segmented(options: List<Pair<String, String>>, selected: String, onPick: (String) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(S1, RoundedCornerShape(999.dp))
            .border(1.dp, Line, RoundedCornerShape(999.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        for (o in options) {
            val on = o.first == selected
            TapBox(
                Modifier.weight(1f).height(40.dp),
                radius = 999,
                fill = if (on) Ink else Color.Transparent,
                stroke = Color.Transparent,
                onClick = { onPick(o.first) }
            ) {
                Text(
                    o.second,
                    color = if (on) Bg else Ink3,
                    fontSize = 13.5.sp,
                    fontWeight = if (on) FontWeight.Bold else FontWeight.Medium
                )
            }
        }
    }
}

@Composable
fun KeyPad(onKey: (String) -> Unit) {
    val rows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9"),
        listOf("000", "0", "del")
    )
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        for (r in rows) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for (k in r) {
                    TapBox(
                        Modifier.weight(1f).height(60.dp),
                        radius = 18,
                        onClick = { onKey(k) }
                    ) {
                        Text(
                            if (k == "del") "\u232B" else k,
                            color = if (k == "del" || k == "000") Ink2 else Ink,
                            fontSize = if (k == "del" || k == "000") 15.sp else 23.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

/** Một dòng trong các danh sách: icon tròn, tên, phụ đề, số tiền bên phải. */
@Composable
fun ListRow(
    iconKey: String,
    color: Color,
    title: String,
    sub: String,
    amount: String,
    amountColor: Color = Ink,
    bar: Float = -1f,
    armed: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val shape = RoundedCornerShape(15.dp)
    var m = Modifier
        .fillMaxWidth()
        .background(if (armed) Down.copy(alpha = 0.07f) else S1, shape)
        .border(1.dp, if (armed) Down.copy(alpha = 0.5f) else Line, shape)
    if (onClick != null) m = m.clickable { onClick() }
    Row(
        m.padding(horizontal = 15.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IcoBox(iconKey, color)
        Column(Modifier.weight(1f).padding(start = 13.dp)) {
            Text(title, color = Ink, fontSize = 14.sp)
            Text(sub, color = Ink3, fontSize = 11.sp, modifier = Modifier.padding(top = 1.dp))
            if (bar >= 0f) {
                Box(
                    Modifier.fillMaxWidth().padding(top = 5.dp).height(3.dp)
                        .background(S3, RoundedCornerShape(3.dp))
                ) {
                    Box(
                        Modifier.fillMaxWidth(if (bar > 1f) 1f else bar).height(3.dp)
                            .background(color, RoundedCornerShape(3.dp))
                    )
                }
            }
        }
        Text(
            amount,
            color = if (armed) Down else amountColor,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}
