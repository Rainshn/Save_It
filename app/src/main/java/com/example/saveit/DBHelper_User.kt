package com.example.saveit

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class DBHelper_User(context: Context) : SQLiteOpenHelper(context, "saveitDB", null, 1) {
    override fun onCreate(db: SQLiteDatabase?) {
        // 사용자 테이블 (t_user)
        db!!.execSQL("CREATE TABLE t_user (user_id TEXT PRIMARY KEY, password TEXT)")

        // 설정 테이블 (t_user_setting) - 알림 여부, 온보딩 완료 여부
        db!!.execSQL("CREATE TABLE t_user_setting (user_id TEXT, is_alarm_on INTEGER, is_onboarding_finished INTEGER)")

        // 통합 구독 서비스 테이블 (t_subscription) - 카테고리 컬럼 포함
        db!!.execSQL("CREATE TABLE t_subscription (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "category TEXT, " + // 쇼핑_멤버십, 라이프스타일_기타 등
                "service_name TEXT, " +
                "plan_name TEXT, " +
                "standalone_price INTEGER, " +
                "bundle_type TEXT, " +
                "bundle_name TEXT, " +
                "bundle_price INTEGER, " +
                "note TEXT, " +
                "source_url TEXT)")
    }

    override fun onUpgrade(db: SQLiteDatabase?, oldVersion: Int, newVersion: Int) {
        db!!.execSQL("DROP TABLE IF EXISTS t_user")
        db!!.execSQL("DROP TABLE IF EXISTS t_user_setting")
        db!!.execSQL("DROP TABLE IF EXISTS t_subscription")
        onCreate(db)
    }
}