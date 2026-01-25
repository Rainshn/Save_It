package com.example.saveit

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class DBHelper_User(context: Context) : SQLiteOpenHelper(context, "saveitDB", null, 3) {

    override fun onCreate(db: SQLiteDatabase?) {
        db ?: return

        db.execSQL("CREATE TABLE t_user (user_id TEXT PRIMARY KEY, password TEXT)")
        db.execSQL("CREATE TABLE t_user_setting (user_id TEXT, is_alarm_on INTEGER, is_onboarding_finished INTEGER)")

        db.execSQL(
            "CREATE TABLE t_subscription (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "category TEXT, " +
                    "service_name TEXT, " +
                    "plan_name TEXT, " +
                    "standalone_price INTEGER, " +
                    "bundle_type TEXT, " +
                    "bundle_name TEXT, " +
                    "bundle_price INTEGER, " +
                    "note TEXT, " +
                    "source_url TEXT)"
        )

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

        db.execSQL(
            "CREATE TABLE IF NOT EXISTS t_app_usage (" +
                    "user_id TEXT NOT NULL, " +
                    "package_name TEXT NOT NULL, " +
                    "date TEXT NOT NULL, " +
                    "launch_count INTEGER NOT NULL DEFAULT 0, " +
                    "PRIMARY KEY (user_id, package_name, date)" +
                    ")"
        )

        // ✅ seed는 1번만 (중복 제거)
        db.execSQL(
            "INSERT INTO t_subscription (category, service_name, plan_name, standalone_price, bundle_type, bundle_name, bundle_price, note, source_url) VALUES " +
                    "('OTT','Netflix','광고형 스탠다드',7000,NULL,NULL,NULL,'광고 포함',NULL)," +
                    "('OTT','Netflix','스탠다드',13500,NULL,NULL,NULL,NULL,NULL)," +
                    "('OTT','Netflix','프리미엄',17000,NULL,NULL,NULL,NULL,NULL)"
        )
    }

    override fun onUpgrade(db: SQLiteDatabase?, oldVersion: Int, newVersion: Int) {
        db ?: return
        db.execSQL("DROP TABLE IF EXISTS t_user")
        db.execSQL("DROP TABLE IF EXISTS t_user_setting")
        db.execSQL("DROP TABLE IF EXISTS t_subscription")
        db.execSQL("DROP TABLE IF EXISTS t_user_subscription")
        db.execSQL("DROP TABLE IF EXISTS t_app_usage")
        onCreate(db)
    }
}
