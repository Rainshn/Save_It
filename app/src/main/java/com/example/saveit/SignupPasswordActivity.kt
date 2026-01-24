package com.example.saveit

import android.content.Intent
import android.database.sqlite.SQLiteDatabase
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class SignupPasswordActivity : AppCompatActivity() {
    // 지연 초기화 변수 선언
    lateinit var dbHelper: DBHelper_User // DB 관리 클래스
    lateinit var sqliteDB: SQLiteDatabase // SQL 실행을 위한 DB 객체

    lateinit var edtPw: EditText // 비밀번호 입력란
    lateinit var btnComplete: Button // 완료 버튼

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_signup_password) // 레이아웃 XML 연결

        // 이전 화면(SignupNicknameActivity)에서 보낸 닉네임 데이터 받기
        val nickname = intent.getStringExtra("nickname")

        // 위젯 연결
        edtPw = findViewById(R.id.edtPw)
        btnComplete = findViewById(R.id.btnComplete)

        // DBHelper 객체 생성
        dbHelper = DBHelper_User(this)

        // 버튼 클릭 시 DB 저장 로직 실행
        btnComplete.setOnClickListener {
            val password = edtPw.text.toString()

            if (password.isNotEmpty()) {
                // 쓰기 가능한 DB 열기
                sqliteDB = dbHelper.writableDatabase

                // t_user 테이블에 최종 데이터 삽입 (INSERT) 
                // 닉네임과 비밀번호를 각각 테이블 컬럼에 맞게 삽입
                sqliteDB.execSQL("INSERT INTO t_user VALUES ('$nickname', '$password');")

                // 해당 사용자의 초기 설정 데이터 생성 (INSERT)
                // user_id, 알림여부(0), 온보딩완료여부(0)
                sqliteDB.execSQL("INSERT INTO t_user_setting VALUES ('$nickname', 0, 0);")

                // DB 사용 후 닫기
                sqliteDB.close()

                Toast.makeText(this, "회원가입이 완료되었습니다.", Toast.LENGTH_SHORT).show()

                // 다음 화면(온보딩)으로 이동
                val intent = Intent(this, OnboardingActivity::class.java)
                startActivity(intent)
                finish() // 회원가입 단계가 끝났으므로 현재 액티비티 종료
            } else {
                Toast.makeText(this, "비밀번호를 입력해주세요.", Toast.LENGTH_SHORT).show()
            }
        }
    }
}