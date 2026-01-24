package com.example.saveit

import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.database.sqlite.SQLiteDatabase
import android.graphics.Color
import android.os.Bundle
import android.provider.Settings
import android.widget.ImageView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton

class OnboardingActivity : AppCompatActivity() {
    lateinit var dbHelper: DBHelper_User
    lateinit var sqliteDB: SQLiteDatabase

    lateinit var imgCheck: ImageView
    lateinit var btnFinish: AppCompatButton

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_onboarding)

        dbHelper = DBHelper_User(this)
        imgCheck = findViewById(R.id.imgCheck)
        btnFinish = findViewById(R.id.btnFinishOnboarding)
    }

    override fun onResume() {
        super.onResume()

        // 권한 허용 여부에 따라 화면 상태를 동적으로 변경
        if (isPermissionGranted()) {
            setUIStateB() // 상태 B: 허용 완료
        } else {
            setUIStateA() // 상태 A: 권한 필요
        }
    }

    // [상태 A] 권한 허용 전: 설정 유도
    private fun setUIStateA() {
        imgCheck.setImageResource(R.drawable.ic_check_gray)
        btnFinish.text = "권한 설정하러 가기"
        // 회색 적용 (#407E869E)
        btnFinish.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#407E869E"))

        btnFinish.setOnClickListener {
            val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
            startActivity(intent)
            Toast.makeText(this, "SaveIt의 사용 정보 접근을 허용해 주세요.", Toast.LENGTH_SHORT).show()
        }
    }

    // [상태 B] 권한 허용 후: 시작하기
    private fun setUIStateB() {
        imgCheck.setImageResource(R.drawable.ic_check_orange)
        btnFinish.text = "시작하기"
        // 주황색 적용
        btnFinish.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#FF8B0C"))

        btnFinish.setOnClickListener {
            // 온보딩 완료 여부 DB 업데이트
            updateStatus()

            // 메인 화면으로 이동
            val intent = Intent(this, MainActivity::class.java)
            startActivity(intent)
            finish()
        }
    }

    // 권한 확인 헬퍼 함수
    private fun isPermissionGranted(): Boolean {
        val appOps = getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = appOps.checkOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            android.os.Process.myUid(),
            packageName
        )
        return mode == AppOpsManager.MODE_ALLOWED
    }

    // DB 업데이트 함수
    private fun updateStatus() {
        sqliteDB = dbHelper.writableDatabase
        // t_user_setting 테이블의 온보딩 완료 플래그를 1로 변경
        sqliteDB.execSQL("UPDATE t_user_setting SET is_onboarding_finished = 1;")
        sqliteDB.close()
    }
}