package com.ung6.ddaymuseum

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// 3단계 시험용 빈 앱: 폰에 설치되는지만 확인한다. 실제 화면은 4단계에서 만든다.
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val version = packageManager.getPackageInfo(packageName, 0).versionName ?: ""
        setContent { EmptyHome(version) }
    }
}

@Composable
fun EmptyHome(version: String) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF16141C))
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("D-DAY", color = Color(0xFFF5F5F5), fontSize = 64.sp, fontWeight = FontWeight.Bold)
        Text("설치 성공", color = Color(0xFFF5F5F5), fontSize = 20.sp)
        Text(
            "버전 $version",
            color = Color(0xCCF5F5F5),
            fontSize = 14.sp,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}
