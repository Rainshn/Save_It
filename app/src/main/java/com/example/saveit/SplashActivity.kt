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

        // 2초(2000ms) 동안 스플래시 화면을 보여준 뒤 이동
        Handler(Looper.getMainLooper()).postDelayed({
            checkUserStatusAndNavigate()
        }, 2000)
    }

    private fun checkUserStatusAndNavigate() {
        // 읽기 전용으로 DB 열기
        sqliteDB = dbHelper.readableDatabase

        // 가입된 사용자가 있는지 t_user 테이블 확인
        val userCursor: Cursor = sqliteDB.rawQuery("SELECT * FROM t_user", null)

        if (userCursor.count > 0) {
            // 가입된 정보가 있다면 -> 온보딩 완료 여부 확인
            val settingCursor: Cursor = sqliteDB.rawQuery("SELECT is_onboarding_finished FROM t_user_setting", null)

            if (settingCursor.moveToFirst()) {
                val isOnboardingFinished = settingCursor.getInt(0)

                if (isOnboardingFinished == 1) {
                    // 케이스 A: 가입 완료 + 온보딩 완료 -> 로그인 화면으로 이동
                    startActivity(Intent(this, LoginActivity::class.java))
                } else {
                    // 케이스 B: 가입 완료 + 온보딩 미완료 -> 온보딩 화면으로 이동
                    startActivity(Intent(this, OnboardingActivity::class.java))
                }
            } else {
                // 혹시 세팅 데이터가 없으면 로그인으로 이동
                startActivity(Intent(this, LoginActivity::class.java))
            }
            settingCursor.close()
        } else {
            // 케이스 C: 가입된 정보가 전혀 없음 -> 회원가입 시작(닉네임 입력) 화면으로 이동
            startActivity(Intent(this, SignupNicknameActivity::class.java))
        }

        // 4. 자원 닫기 및 스플래시 종료
        userCursor.close()
        sqliteDB.close()
        finish()
    }
}