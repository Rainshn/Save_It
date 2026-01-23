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

        // DB 헬퍼 초기화
        dbHelper = DBHelper_User(this)

        // 2초(2000ms) 대기 후 실행
        Handler(Looper.getMainLooper()).postDelayed({

            // 가입된 사용자가 있는지 확인 (SELECT 쿼리문)
            sqliteDB = dbHelper.readableDatabase
            val cursor: Cursor = sqliteDB.rawQuery("SELECT * FROM t_user", null)

            if (cursor.count > 0) {
                // 가입된 정보가 있다면 로그인 화면으로 이동
                val intent = Intent(this, LoginActivity::class.java)
                startActivity(intent)
            } else {
                // 가입된 정보가 없다면 회원가입(닉네임 입력) 화면으로 이동
                val intent = Intent(this, SignupNicknameActivity::class.java)
                startActivity(intent)
            }

            // 자원 닫기 및 스플래시 종료
            cursor.close()
            sqliteDB.close()
            finish()

        }, 2000) // 화면을 2초 정도 보여준 후, DBHelper_User를 통해 가입된 사용자가 있는지 확인
    }
}