package com.zyca.sochitieu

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun Panel(
    modifier: Modifier = Modifier,
    padding: Int = 15,
    radius: Int = 18,
    fill: Color = Surf,
    border: Color = Line,
    content: @Composable () -> Unit
) {
    Box(
        modifier
            .fillMaxWidth()
            .background(fill, RoundedCornerShape(radius.dp))
            .border(1.dp, border, RoundedCornerShape(radius.dp))
            .padding(padding.dp)
    ) { Column { content() } }
}

@Composable
fun Label(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        modifier.padding(top = 20.dp, bottom = 10.dp),
        color = Ink3,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.6.sp
    )
}

@Composable
fun Dot(color: Color, size: Int = 9) {
    Box(Modifier.size(size.dp).background(color, CircleShape))
}

@Composable
fun TapBox(
    modifier: Modifier = Modifier,
    radius: Int = 15,
    fill: Color = Surf,
    border: Color = Line,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        modifier
            .background(fill, RoundedCornerShape(radius.dp))
            .border(1.dp, border, RoundedCornerShape(radius.dp))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) { content() }
}

@Composable
fun SoftButton(
    text: String,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    onClick: () -> Unit
) {
    TapBox(
        modifier.height(42.dp),
        radius = 12,
        fill = if (primary) Ink else Color.Transparent,
        border = if (primary) Ink else Line2,
        onClick = onClick
    ) {
        Text(
            text,
            color = if (primary) Bg else Ink,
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
            .background(Surf, RoundedCornerShape(999.dp))
            .border(1.dp, Line, RoundedCornerShape(999.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        for (o in options) {
            val on = o.first == selected
            TapBox(
                Modifier.weight(1f).height(38.dp),
                radius = 999,
                fill = if (on) Ink else Color.Transparent,
                border = Color.Transparent,
                onClick = { onPick(o.first) }
            ) {
                Text(
                    o.second,
                    color = if (on) Bg else Ink3,
                    fontSize = 13.sp,
                    fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium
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
    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
        for (r in rows) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                for (k in r) {
                    TapBox(
                        Modifier.weight(1f).height(58.dp),
                        radius = 16,
                        onClick = { onKey(k) }
                    ) {
                        Text(
                            if (k == "del") "\u232B" else k,
                            color = if (k == "del" || k == "000") Ink2 else Ink,
                            fontSize = if (k == "del" || k == "000") 15.sp else 22.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}
