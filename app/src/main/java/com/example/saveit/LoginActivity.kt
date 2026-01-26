package com.example.saveit

import android.content.Intent
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class LoginActivity : AppCompatActivity() {
    // 강의 자료 방식의 지연 초기화 변수 선언
    lateinit var dbHelper: DBHelper_User
    lateinit var sqliteDB: SQLiteDatabase

    lateinit var edtLoginId: EditText
    lateinit var edtLoginPw: EditText
    lateinit var btnLogin: Button
    lateinit var tvGoToSignup: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        // 위젯 연결
        edtLoginId = findViewById(R.id.edtLoginId)
        edtLoginPw = findViewById(R.id.edtLoginPw)
        btnLogin = findViewById(R.id.btnLogin)
        tvGoToSignup = findViewById(R.id.tvGoToSignup)

        dbHelper = DBHelper_User(this)

        // 로그인 버튼 클릭 리스너
        btnLogin.setOnClickListener {
            val inputId = edtLoginId.text.toString()
            val inputPw = edtLoginPw.text.toString()

            // 읽기 전용 DB 열기
            sqliteDB = dbHelper.readableDatabase

            // 입력된 아이디와 일치하는 데이터를 찾는 SELECT 쿼리문 실행
            val cursor: Cursor = sqliteDB.rawQuery("SELECT password FROM t_user WHERE user_id = '$inputId';", null)

            // 결과 확인 (아이디가 존재하는지 체크)
            if (cursor.moveToNext()) {
                // DB에서 가져온 실제 비밀번호와 사용자가 입력한 비밀번호 비교
                val dbPw = cursor.getString(0)

                if (inputPw == dbPw) {
                    Toast.makeText(this, "로그인 성공!", Toast.LENGTH_SHORT).show()

                    // 성공 시 홈 화면(MainActivity)으로 이동
                    val intent = Intent(this, MainActivity::class.java)
                    startActivity(intent)
                    finish()
                } else {
                    Toast.makeText(this, "비밀번호가 틀렸습니다.", Toast.LENGTH_SHORT).show()
                }
            } else {
                Toast.makeText(this, "존재하지 않는 아이디입니다.", Toast.LENGTH_SHORT).show()
            }

            // 자원 닫기
            cursor.close()
            sqliteDB.close()
        }

        // 회원가입하기 텍스트 클릭 시 회원가입 화면으로 이동
        tvGoToSignup.setOnClickListener {
            val intent = Intent(this, SignupNicknameActivity::class.java)
            startActivity(intent)
        }
    }
}