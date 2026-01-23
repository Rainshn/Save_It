package com.example.saveit

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class SignupNicknameActivity : AppCompatActivity() {
    // 위젯 변수 선언
    lateinit var edtNickname: EditText
    lateinit var btnNext: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_signup_nickname) // XML 파일명에 주의하세요

        // 위젯 연결
        edtNickname = findViewById(R.id.edtNickname)
        btnNext = findViewById(R.id.btnNext)

        // '다음' 버튼 클릭 시 로직
        btnNext.setOnClickListener {
            val nickname = edtNickname.text.toString()

            if (nickname.isNotEmpty()) {
                // 인텐트를 생성하여 다음 화면(비밀번호 입력)으로 이동
                val intent = Intent(this, SignupPasswordActivity::class.java)
                // 입력받은 닉네임을 'nickname'이라는 이름으로 담아서 보냄
                intent.putExtra("nickname", nickname)
                startActivity(intent)
            } else {
                Toast.makeText(this, "닉네임을 입력해주세요.", Toast.LENGTH_SHORT).show()
            }
        }
    }
}