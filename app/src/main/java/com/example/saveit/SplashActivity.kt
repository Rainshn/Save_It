package com.example.saveit

import android.content.Intent
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity

class SplashActivity : AppCompatActivity() {
    // DB 관련 변수 선언
    lateinit var dbHelper: DBHelper_User
    lateinit var sqliteDB: SQLiteDatabase

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        // 2초(2000ms) 동안 스플래시 화면을 보여준 뒤 이동
        Handler(Looper.getMainLooper()).postDelayed({
            // 와이어프레임 흐름에 따라 로그인 화면(LoginActivity)으로 이동
            val intent = Intent(this, LoginActivity::class.java)
            startActivity(intent) // 액티비티 실행
            finish() // 스플래시 액티비티 종료
        }, 2000)
    }
}