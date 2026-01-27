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

        // seed 데이터
        val c = db.rawQuery(
            "SELECT COUNT(*) FROM t_subscription WHERE service_name='Netflix' AND plan_name='광고형 스탠다드'",
            null
        )
        val exists = c.use { it.moveToFirst(); it.getInt(0) > 0 }
        if (!exists) {
            db.execSQL(
                "INSERT INTO t_subscription " +
                        "(category, service_name, plan_name, standalone_price, bundle_type, bundle_name, bundle_price, note, source_url) VALUES " +
                        "('OTT','Netflix','광고형 스탠다드',7000,NULL,NULL,NULL,'광고 포함',NULL)," +
                        "('OTT','Netflix','스탠다드',13500,NULL,NULL,NULL,NULL,NULL)," +
                        "('OTT','Netflix','프리미엄',17000,NULL,NULL,NULL,NULL,NULL)," +
                        "('OTT','디즈니+','스탠다드',9900,NULL,NULL,NULL,NULL,NULL)," +
                        "('OTT','디즈니+','프리미엄',13900,NULL,NULL,NULL,NULL,NULL)," +
                        "('OTT','TVING','광고형 스탠다드',5500,NULL,NULL,NULL,NULL,NULL)," +
                        "('OTT','TVING','베이직',9500,NULL,NULL,NULL,NULL,NULL)," +
                        "('OTT','TVING','스탠다드',13500,NULL,NULL,NULL,NULL,NULL)," +
                        "('OTT','TVING','프리미엄',17000,NULL,NULL,NULL,NULL,NULL)," +
                        "('OTT','Wavve','광고형 스탠다드',5500,NULL,NULL,NULL,NULL,NULL)," +
                        "('OTT','Wavve','베이직',7900,NULL,NULL,NULL,NULL,NULL)," +
                        "('OTT','Wavve','스탠다드',10900,NULL,NULL,NULL,NULL,NULL)," +
                        "('OTT','Wavve','프리미엄',13900,NULL,NULL,NULL,NULL,NULL)," +
                        "('OTT','WATCHA','베이직',7900,NULL,NULL,NULL,NULL,NULL)," +
                        "('OTT','WATCHA','프리미엄',12900,NULL,NULL,NULL,NULL,NULL)," +
                        "('OTT','LAFTEL','베이직',9900,NULL,NULL,NULL,NULL,NULL)," +
                        "('OTT','LAFTEL','프리미엄',14900,NULL,NULL,NULL,NULL,NULL)," +
                        "('OTT','Apple TV','',6500,NULL,NULL,NULL,NULL,NULL)," +
                        "('OTT','coupang play','와우 멤버십',7890,NULL,NULL,NULL,NULL,NULL)," +
                        "('OTT','coupang play','스포츠 패스',16600,NULL,NULL,NULL,NULL,NULL),"+
                        "('MUSIC','Spotify','Premium 듀오',16350,NULL,NULL,NULL,NULL,NULL)," +
                        "('MUSIC','Spotify','Premium 개인',10900,NULL,NULL,NULL,NULL,NULL)," +
                        "('MUSIC','Spotify','Premium 베이직',7900,NULL,NULL,NULL,NULL,NULL)," +
                        "('MUSIC','Spotify','Premium 학생',6000,NULL,NULL,NULL,NULL,NULL)," +
                        "('MUSIC','Apple Music','개인',8900,NULL,NULL,NULL,NULL,NULL)," +
                        "('MUSIC','Apple Music','가족',13500,NULL,NULL,NULL,NULL,NULL)," +
                        "('MUSIC','YouTube Music','Premium',11900,NULL,NULL,NULL,NULL,NULL)," +
                        "('MUSIC','Melon','스트리밍 플러스 정기결제',11990,NULL,NULL,NULL,NULL,NULL)," +
                        "('MUSIC','Melon','스트리밍클럽 정기결제',8690,NULL,NULL,NULL,NULL,NULL)," +
                        "('MUSIC','Melon','Hi-Fi스트리밍클럽 정기결제',13200,NULL,NULL,NULL,NULL,NULL)," +
                        "('MUSIC','Melon','모바일 스트리밍클럽 정기결제',7590,NULL,NULL,NULL,NULL,NULL)," +
                        "('MUSIC','Melon','모바일 무제한 듣기 정기결제',7590,NULL,NULL,NULL,NULL,NULL)," +
                        "('MUSIC','Melon','무제한 듣기 정기결제',8690,NULL,NULL,NULL,NULL,NULL)," +
                        "('MUSIC','FLO','모바일 무제한 듣기 정기결제',7590,NULL,NULL,NULL,NULL,NULL)," +
                        "('MUSIC','FLO','무제한 듣기 정기결제',8690,NULL,NULL,NULL,NULL,NULL)," +
                        "('MUSIC','genie','스마트 음악감상',8140,NULL,NULL,NULL,NULL,NULL)," +
                        "('MUSIC','genie','음악감상',9240,NULL,NULL,NULL,NULL,NULL)," +
                        "('MUSIC','genie','데이터 세이프 음악감상',11990,NULL,NULL,NULL,NULL,NULL)," +
                        "('MUSIC','Bugs','무제한 듣기',8690,NULL,NULL,NULL,NULL,NULL)," +
                        "('MUSIC','Bugs','모바일 무제한 듣기',7590,NULL,NULL,NULL,NULL,NULL)," +
                        "('MUSIC','Bugs','Premium 무제한 듣기',13200,NULL,NULL,NULL,NULL,NULL),"+
                        "('LIFE','스노우','스노우 VIP',6900,NULL,NULL,NULL,NULL,NULL)," +
                        "('LIFE','배달의 민족','배민클럽',0,NULL,NULL,NULL,'가격 입력 필요',NULL)," +
                        "('LIFE','카카오','카카오 이모티콘 플러스',3900,NULL,NULL,NULL,NULL,NULL)," +
                        "('LIFE','카카오','카카오톡 톡클라우드 - 30GB',2100,NULL,NULL,NULL,NULL,NULL)," +
                        "('LIFE','카카오','카카오톡 톡클라우드 - 50GB',3100,NULL,NULL,NULL,NULL,NULL)," +
                        "('LIFE','카카오','카카오톡 톡클라우드 - 200GB',5100,NULL,NULL,NULL,NULL,NULL)," +
                        "('LIFE','카카오','카카오톡 톡클라우드 - 2TB',12000,NULL,NULL,NULL,NULL,NULL)," +
                        "('LIFE','Apple','iCloud+ - 50GB',1100,NULL,NULL,NULL,NULL,NULL)," +
                        "('LIFE','Apple','iCloud+ - 200GB',4400,NULL,NULL,NULL,NULL,NULL)," +
                        "('LIFE','Apple','iCloud+ - 2TB',14000,NULL,NULL,NULL,NULL,NULL)," +
                        "('LIFE','Apple','iCloud+ - 6TB',44000,NULL,NULL,NULL,NULL,NULL)," +
                        "('LIFE','Apple','iCloud+ - 12TB',88000,NULL,NULL,NULL,NULL,NULL),"+
                        "('SHOPPING','coupang','와우 멤버십',7890,NULL,NULL,NULL,NULL,NULL)," +
                        "('SHOPPING','NAVER','네이버플러스 멤버십',4900,NULL,NULL,NULL,NULL,NULL)," +
                        "('SHOPPING','마켓컬리','컬리멤버스',1900,NULL,NULL,NULL,NULL,NULL),"+
                        "('PRODUCTIVITY_TOOLS','Notion','Plus',16200,NULL,NULL,NULL,NULL,NULL)," +
                        "('PRODUCTIVITY_TOOLS','Google Workspace','Business Starter',8100,NULL,NULL,NULL,NULL,NULL)," +
                        "('PRODUCTIVITY_TOOLS','Google Workspace','Business Standard',16200,NULL,NULL,NULL,NULL,NULL)," +
                        "('PRODUCTIVITY_TOOLS','Google Workspace','Business Plus',24300,NULL,NULL,NULL,NULL,NULL)," +
                        "('PRODUCTIVITY_TOOLS','Microsoft 365','Personal',12900,NULL,NULL,NULL,NULL,NULL)," +
                        "('PRODUCTIVITY_TOOLS','Microsoft 365','Family',16900,NULL,NULL,NULL,NULL,NULL)," +
                        "('PRODUCTIVITY_TOOLS','Microsoft 365','Business Basic',8900,NULL,NULL,NULL,NULL,NULL)," +
                        "('PRODUCTIVITY_TOOLS','Microsoft 365','Business Standard',16900,NULL,NULL,NULL,NULL,NULL)," +
                        "('PRODUCTIVITY_TOOLS','ChatGPT','Plus',19000,NULL,NULL,NULL,NULL,NULL)," +
                        "('PRODUCTIVITY_TOOLS','Figma','Professional',20000,NULL,NULL,NULL,NULL,NULL),"+
                        "('GAME_CONTENT','Xbox Game Pass','Console',13900,NULL,NULL,NULL,NULL,NULL)," +
                        "('GAME_CONTENT','Xbox Game Pass','Ultimate',18900,NULL,NULL,NULL,NULL,NULL)," +
                        "('GAME_CONTENT','Xbox Game Pass','PC',13900,NULL,NULL,NULL,NULL,NULL)," +
                        "('GAME_CONTENT','PlayStation Plus','Essential',10900,NULL,NULL,NULL,NULL,NULL)," +
                        "('GAME_CONTENT','PlayStation Plus','Extra',16900,NULL,NULL,NULL,NULL,NULL)," +
                        "('GAME_CONTENT','PlayStation Plus','Premium',21900,NULL,NULL,NULL,NULL,NULL),"+
                        "('EDUCATION_LEARNING','듀오링고','개인',12900,NULL,NULL,NULL,NULL,NULL)," +
                        "('EDUCATION_LEARNING','말해보카','멤버십',16000,NULL,NULL,NULL,NULL,NULL)," +
                        "('EDUCATION_LEARNING','콴다','프리미엄',12900,NULL,NULL,NULL,NULL,NULL)," +
                        "('EDUCATION_LEARNING','밀리의 서재','전자책 정기구독',9900,NULL,NULL,NULL,NULL,NULL)," +
                        "('EDUCATION_LEARNING','리디셀렉트','리디셀렉트',9900,NULL,NULL,NULL,NULL,NULL)," +
                        "('EDUCATION_LEARNING','스픽','프리미엄',129000,NULL,NULL,NULL,NULL,NULL)"
            )
        }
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
