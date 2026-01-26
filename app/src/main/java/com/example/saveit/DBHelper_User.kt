package com.example.saveit

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class DBHelper_User(context: Context) : SQLiteOpenHelper(context, "saveitDB", null, 3) {

    override fun onCreate(db: SQLiteDatabase?) {
        db ?: return

        // 사용자 테이블
        db.execSQL("CREATE TABLE IF NOT EXISTS t_user (user_id TEXT PRIMARY KEY, password TEXT)")

        // 설정 테이블 (알림 여부, 온보딩 완료 여부)
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS t_user_setting (" +
                    "user_id TEXT, " +
                    "is_alarm_on INTEGER, " +
                    "is_onboarding_finished INTEGER" +
                    ")"
        )

        // 구독 서비스 마스터 테이블 (seed 데이터 들어가는 테이블)
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS t_subscription (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "category TEXT, " +
                    "service_name TEXT, " +
                    "plan_name TEXT, " +
                    "standalone_price INTEGER, " +
                    "bundle_type TEXT, " +
                    "bundle_name TEXT, " +
                    "bundle_price INTEGER, " +
                    "note TEXT, " +
                    "source_url TEXT" +
                    ")"
        )

        // 유저별 구독 테이블
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS t_user_subscription (" +
                    "subscription_id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "user_id TEXT NOT NULL, " +
                    "service_name TEXT NOT NULL, " +
                    "category TEXT, " +
                    "plan_name TEXT, " +
                    "standalone_price INTEGER NOT NULL, " +
                    "billing_day INTEGER NOT NULL, " +
                    "start_date TEXT, " +
                    "memo TEXT, " +
                    "status TEXT DEFAULT 'ACTIVE', " +
                    "created_at TEXT DEFAULT (datetime('now')), " +
                    "updated_at TEXT DEFAULT (datetime('now'))" +
                    ")"
        )

        db.execSQL("CREATE INDEX IF NOT EXISTS idx_sub_user ON t_user_subscription(user_id)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_sub_billday ON t_user_subscription(user_id, billing_day)")

        // 앱 사용량 테이블
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS t_app_usage (" +
                    "user_id TEXT NOT NULL, " +
                    "package_name TEXT NOT NULL, " +
                    "date TEXT NOT NULL, " +
                    "launch_count INTEGER NOT NULL DEFAULT 0, " +
                    "PRIMARY KEY (user_id, package_name, date)" +
                    ")"
        )

        // ✅ seed 데이터 (중복 삽입 방지: 기존에 Netflix row가 없을 때만)
        val c = db.rawQuery(
            "SELECT COUNT(*) FROM t_subscription WHERE service_name='Netflix' AND plan_name='광고형 스탠다드'",
            null
        )
        val exists = c.use { it.moveToFirst(); it.getInt(0) > 0 }
        if (!exists) {
            db.execSQL(
                "INSERT INTO t_subscription (category, service_name, plan_name, standalone_price, bundle_type, bundle_name, bundle_price, note, source_url) VALUES " +
                        "('OTT','Netflix','광고형 스탠다드',7000,NULL,NULL,NULL,'광고 포함',NULL)," +
                        "('OTT','Netflix','스탠다드',13500,NULL,NULL,NULL,NULL,NULL)," +
                        "('OTT','Netflix','프리미엄',17000,NULL,NULL,NULL,NULL,NULL)"
            )
        }
    }

    override fun onUpgrade(db: SQLiteDatabase?, oldVersion: Int, newVersion: Int) {
        db ?: return

        // 개발 단계에서는 전체 재생성 방식이 편함
        db.execSQL("DROP TABLE IF EXISTS t_user")
        db.execSQL("DROP TABLE IF EXISTS t_user_setting")
        db.execSQL("DROP TABLE IF EXISTS t_subscription")
        db.execSQL("DROP TABLE IF EXISTS t_user_subscription")
        db.execSQL("DROP TABLE IF EXISTS t_app_usage")

        onCreate(db)
    }
}
