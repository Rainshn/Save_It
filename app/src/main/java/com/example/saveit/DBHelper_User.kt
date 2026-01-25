package com.example.saveit

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class DBHelper_User(context: Context) : SQLiteOpenHelper(context, "saveitDB", null, 2) {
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

        // 유저 구독 테이블 (t_user_subscription) - 유저가 등록한 구독 CRUD 대상
        db!!.execSQL("CREATE TABLE IF NOT EXISTS t_user_subscription (" +
                "subscription_id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "user_id TEXT NOT NULL, " +
                "service_name TEXT NOT NULL, " +
                "category TEXT, " +
                "standalone_price INTEGER NOT NULL, " +
                "billing_day INTEGER NOT NULL, " +
                "start_date TEXT, " +
                "memo TEXT, " +
                "status TEXT DEFAULT 'ACTIVE', " +
                "created_at TEXT DEFAULT (datetime('now')), " +
                "updated_at TEXT DEFAULT (datetime('now'))" +
                ")")

        // 인덱스
        db!!.execSQL("CREATE INDEX IF NOT EXISTS idx_sub_user ON t_user_subscription(user_id)")
        db!!.execSQL("CREATE INDEX IF NOT EXISTS idx_sub_billday ON t_user_subscription(user_id, billing_day)")

        // 앱 사용 횟수 테이블 (t_app_usage) - 옵션
        db!!.execSQL("CREATE TABLE IF NOT EXISTS t_app_usage (" +
                "user_id TEXT NOT NULL, " +
                "package_name TEXT NOT NULL, " +
                "date TEXT NOT NULL, " +
                "launch_count INTEGER NOT NULL DEFAULT 0, " +
                "PRIMARY KEY (user_id, package_name, date)" +
                ")")


        db.execSQL(
            "INSERT INTO t_subscription (category, service_name, plan_name, standalone_price, bundle_type, bundle_name, bundle_price, note, source_url) " +
                    "VALUES ('OTT','Netflix','Premium',17000,NULL,NULL,NULL,NULL,NULL)"
        )


    }

    override fun onUpgrade(db: SQLiteDatabase?, oldVersion: Int, newVersion: Int) {
        db!!.execSQL("DROP TABLE IF EXISTS t_user")
        db.execSQL("DROP TABLE IF EXISTS t_user_setting")
        db.execSQL("DROP TABLE IF EXISTS t_subscription")

        // 추가한 테이블도 drop
        db!!.execSQL("DROP TABLE IF EXISTS t_user_subscription")
        db!!.execSQL("DROP TABLE IF EXISTS t_app_usage")

        onCreate(db)
    }
}