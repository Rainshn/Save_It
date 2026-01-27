package com.example.saveit

import android.app.Activity
import android.app.Application
import android.os.Bundle
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.EditText
import java.lang.reflect.Method

class SaveItApp : Application() {

    override fun onCreate() {
        super.onCreate()

        registerActivityLifecycleCallbacks(object : ActivityLifecycleCallbacks {

            override fun onActivityResumed(activity: Activity) {
                // ✅ 1) 로그인 화면이면: 로그인 버튼 누르는 순간 userId 저장 (LoginActivity 수정 없이)
                if (activity is LoginActivity) {
                    hookLoginButton(activity)
                }

                // ✅ 2) 어떤 화면이든: repo.currentUserId를 "현재 로그인 유저"로 강제 주입
                val uid = SessionManager.getUserId(activity)
                if (!uid.isNullOrBlank()) {
                    forceSetUserIdIntoRepositories(activity, uid)
                }
            }

            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {}
            override fun onActivityStarted(activity: Activity) {}
            override fun onActivityPaused(activity: Activity) {}
            override fun onActivityStopped(activity: Activity) {}
            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}
            override fun onActivityDestroyed(activity: Activity) {}
        })
    }

    private fun hookLoginButton(activity: LoginActivity) {
        val btnLogin = activity.findViewById<Button?>(R.id.btnLogin) ?: return
        val edtLoginId = activity.findViewById<EditText?>(R.id.edtLoginId) ?: return

        // 중복 훅 방지
        if (btnLogin.getTag(R.id.btnLogin) == true) return
        btnLogin.setTag(R.id.btnLogin, true)

        // ✅ 터치 순간 userId 저장 -> 기존 onClick(로그인 검증/화면이동)은 그대로 진행
        btnLogin.setOnTouchListener { _, event ->
            if (event.action == MotionEvent.ACTION_DOWN) {
                val inputId = edtLoginId.text?.toString()?.trim().orEmpty()
                if (inputId.isNotEmpty()) {
                    SessionManager.setUserId(activity, inputId)
                }
            }
            false
        }
    }

    /**
     * Activity 안에 있는 SubscriptionRepository 인스턴스들을 찾아서
     * currentUserId를 강제로 uid로 세팅.
     *
     * -> SubscriptionAddActivity가 demo로 세팅해도,
     *    저장 누르기 전에 onResume에서 uid로 덮어써서 demo 저장을 막음.
     */
    private fun forceSetUserIdIntoRepositories(activity: Activity, uid: String) {
        try {
            val fields = activity.javaClass.declaredFields
            for (f in fields) {
                try {
                    f.isAccessible = true
                    val obj = f.get(activity) ?: continue
                    val className = obj.javaClass.name

                    // 패키지/클래스명이 정확히 SubscriptionRepository일 때만 처리
                    if (className.endsWith("SubscriptionRepository")) {
                        setRepoCurrentUserId(obj, uid)
                    }
                } catch (_: Throwable) {
                    // lateinit 미초기화 / 접근 실패 등은 무시
                }
            }
        } catch (_: Throwable) {
        }
    }

    private fun setRepoCurrentUserId(repoObj: Any, uid: String) {
        // Kotlin var currentUserId -> 보통 setCurrentUserId(String) 생성됨
        try {
            val m: Method = repoObj.javaClass.getMethod("setCurrentUserId", String::class.java)
            m.invoke(repoObj, uid)
            return
        } catch (_: Throwable) {
        }

        // 혹시 필드로만 존재하면 필드 직접 세팅
        try {
            val f = repoObj.javaClass.getDeclaredField("currentUserId")
            f.isAccessible = true
            f.set(repoObj, uid)
        } catch (_: Throwable) {
        }
    }
}
