package com.alfamaniya.ghestyar
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.alfamaniya.ghestyar.database.GhestYarDatabase
import com.alfamaniya.ghestyar.ui.MainScreen
class MainActivity:ComponentActivity() {
 override fun onCreate(savedInstanceState:Bundle?) {
  super.onCreate(savedInstanceState)
  val driver=AndroidSqliteDriver(GhestYarDatabase.Schema,this,"ghestyar.db")
  setContent { MainScreen(AndroidInstallmentRepository(GhestYarDatabase(driver))) }
 }
}
