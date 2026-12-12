package com.simastar.quran

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.simastar.quran.data.AndroidSqlReader
import com.simastar.quran.data.QuranDatabase
import com.simastar.quran.data.QuranRepository

/**
 * Temporary start screen that proves the bundled database opens on a device.
 * The real reader UI replaces it once the Figma design is approved.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val database = QuranDatabase(applicationContext)
        val repository = QuranRepository(AndroidSqlReader { database.get() })
        setContent {
            MaterialTheme {
                Surface(Modifier.fillMaxSize()) {
                    var status by remember { mutableStateOf("Opening the Quran database…") }
                    LaunchedEffect(Unit) {
                        status = runCatching {
                            val surahs = repository.surahs()
                            val first = repository.mushafPage(1).ayahs.first()
                            "${surahs.size} surahs ready\n\n${first.textArabicDisplay}"
                        }.getOrElse { "Could not open the database: ${it.message}" }
                    }
                    Column(
                        Modifier.fillMaxSize().padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge)
                        Text(status, modifier = Modifier.padding(top = 16.dp), style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
    }
}
