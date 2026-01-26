package com.example.saveit

import android.app.AppOpsManager
import android.app.Dialog
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.res.ColorStateList
import android.os.Build
import android.os.Bundle
import android.os.Process
import android.view.LayoutInflater
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.database.getIntOrNull
import androidx.core.database.getStringOrNull
import com.example.saveit.model.SubscriptionEntity
import com.example.saveit.repository.SubscriptionRepository
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import java.util.Calendar
import java.util.Locale
import kotlin.concurrent.thread
import kotlin.math.min

class SubscriptionDetailDialogFragment : BottomSheetDialogFragment() {

    companion object {
        const val ARG_SUB_ID = "arg_sub_id"
        const val RESULT_KEY = "sub_detail_changed"

        // ✅ 상태 기준 (요청대로)
        private const val CANCEL_MAX = 10          // 1~10: 해지 예정
        private const val ACTIVE_MIN = 11          // 11 이상: 활성

        fun newInstance(subscriptionId: Long): SubscriptionDetailDialogFragment {
            val f = SubscriptionDetailDialogFragment()
            f.arguments = Bundle().apply { putLong(ARG_SUB_ID, subscriptionId) }
            return f
        }
    }

    private lateinit var repo: SubscriptionRepository

    private lateinit var tvBack: TextView
    private lateinit var tvServiceName: TextView
    private lateinit var tvCategory: TextView
    private lateinit var tvPlan: TextView
    private lateinit var tvPrice: TextView
    private lateinit var tvNextPayDate: TextView
    private lateinit var tvDday: TextView

    private lateinit var etMemo: TextInputEditText
    private lateinit var btnEdit: MaterialButton
    private lateinit var btnSave: MaterialButton
    private lateinit var btnDelete: MaterialButton

    private lateinit var btnActive: MaterialButton
    private lateinit var btnUnused: MaterialButton
    private lateinit var btnCancel: MaterialButton
    private lateinit var tvUsageNote: TextView

    private var sub: SubscriptionEntity? = null
    private var editMode = false

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val dialog = super.onCreateDialog(savedInstanceState)

        val v = LayoutInflater.from(requireContext())
            .inflate(R.layout.dialog_subscription_detail, null, false)

        repo = SubscriptionRepository(requireContext())
        repo.currentUserId = getUserIdOrDemo()

        bindViews(v)
        setupClicks()

        val subId = arguments?.getLong(ARG_SUB_ID) ?: -1L
        if (subId > 0) load(subId)

        dialog.setContentView(v)
        return dialog
    }

    private fun bindViews(v: View) {
        tvBack = v.findViewById(R.id.tvBack)
        tvServiceName = v.findViewById(R.id.tvServiceName)
        tvCategory = v.findViewById(R.id.tvCategory)
        tvPlan = v.findViewById(R.id.tvPlan)
        tvPrice = v.findViewById(R.id.tvPrice)
        tvNextPayDate = v.findViewById(R.id.tvNextPayDate)
        tvDday = v.findViewById(R.id.tvDday)

        etMemo = v.findViewById(R.id.etMemo)
        btnEdit = v.findViewById(R.id.btnEdit)
        btnSave = v.findViewById(R.id.btnSave)
        btnDelete = v.findViewById(R.id.btnDelete)

        btnActive = v.findViewById(R.id.btnStatusActive)
        btnUnused = v.findViewById(R.id.btnStatusUnused)
        btnCancel = v.findViewById(R.id.btnStatusCancel)
        tvUsageNote = v.findViewById(R.id.tvUsageNote)
    }

    private fun setupClicks() {
        tvBack.setOnClickListener { dismiss() }

        btnEdit.setOnClickListener {
            editMode = true
            renderEditMode()
        }

        btnSave.setOnClickListener {
            val memo = etMemo.text?.toString()?.trim().orEmpty().ifBlank { null }
            val s = sub ?: return@setOnClickListener

            repo.updateUserSubscriptionMemo(s.subscriptionId, memo)

            parentFragmentManager.setFragmentResult(
                RESULT_KEY,
                Bundle().apply { putBoolean("changed", true) }
            )

            Toast.makeText(requireContext(), "저장 완료", Toast.LENGTH_SHORT).show()
            dismiss()
        }

        btnDelete.setOnClickListener {
            val s = sub ?: return@setOnClickListener
            repo.deleteUserSubscription(s.subscriptionId)

            parentFragmentManager.setFragmentResult(
                RESULT_KEY,
                Bundle().apply { putBoolean("changed", true) }
            )

            Toast.makeText(requireContext(), "삭제 완료", Toast.LENGTH_SHORT).show()
            dismiss()
        }
    }

    private fun load(subscriptionId: Long) {
        val s = repo.getUserSubscriptionDetail(subscriptionId)
        sub = s
        if (s == null) {
            Toast.makeText(requireContext(), "데이터를 불러오지 못했어요.", Toast.LENGTH_SHORT).show()
            dismiss()
            return
        }

        renderDetail(s)
        renderEditMode()

        // ✅ 상태 표시 (화면에 실제 결과가 나오게)
        loadUsageAndRenderStatus(s.serviceName)
    }

    private fun renderDetail(s: SubscriptionEntity) {
        tvServiceName.text = s.serviceName
        tvCategory.text = s.category ?: "-"
        tvPlan.text = s.planName ?: "-"
        tvPrice.text = "${s.standalonePrice}원"

        val (nextPayText, ddayText) = calcNextPayText(s.billingDay)
        tvNextPayDate.text = nextPayText
        tvDday.text = ddayText

        etMemo.setText(s.memo ?: "")
    }

    private fun renderEditMode() {
        etMemo.isEnabled = editMode
        btnSave.isEnabled = editMode
    }

    /**
     * 로그인/회원가입 붙어도 깨지지 않게:
     * - SharedPreferences user_id 있으면 그걸 사용
     * - 없으면 demo fallback
     */
    private fun getUserIdOrDemo(): String {
        val ctx = requireContext()
        val sp = ctx.getSharedPreferences("saveit_prefs", Context.MODE_PRIVATE)
        return sp.getString("user_id", null)
            ?: sp.getString("currentUserId", null)
            ?: sp.getString("USER_ID", null)
            ?: "demo"
    }

    private fun loadUsageAndRenderStatus(serviceName: String) {
        tvUsageNote.text = "사용 횟수 계산중..."

        val pkg = resolvePackageName(serviceName)
        if (pkg == null) {
            renderStatusUnknown(
                "앱 사용횟수를 계산하려면 서비스명 → 패키지명 매핑이 필요해요.\n" +
                        "(예: Netflix → com.netflix.mediaclient)\n" +
                        "resolvePackageName()에 매핑을 추가해줘."
            )
            return
        }

        // ✅ 회원가입 때 권한을 이미 받았다면 여기서는 “확인만” 하고 끝
        if (!hasUsageStatsPermission()) {
            renderStatusUnknown(
                "앱 사용기록 권한(Usage Access)이 꺼져있어요.\n" +
                        "설정 > 애플리케이션 > 특별 접근 > 사용기록 접근에서 SaveIt을 허용해줘."
            )
            return
        }

        thread {
            val count = countLaunchesLast30Days(pkg)

            if (!isAdded) return@thread
            requireActivity().runOnUiThread {
                if (!isAdded) return@runOnUiThread
                renderStatus(count)
            }
        }
    }

    private fun renderStatus(usageCount: Int) {
        val stateLabel = when {
            usageCount == 0 -> "미사용"
            usageCount >= ACTIVE_MIN -> "활성"
            else -> "해지 예정"
        }

        tvUsageNote.text =
            "최근 30일 사용 횟수: ${usageCount}회 · $stateLabel\n" +
                    "(0=미사용, 1~${CANCEL_MAX}=해지 예정, ${ACTIVE_MIN}+=활성)"

        when {
            usageCount == 0 -> styleStatusButtons(selected = btnUnused)
            usageCount >= ACTIVE_MIN -> styleStatusButtons(selected = btnActive)
            else -> styleStatusButtons(selected = btnCancel)
        }
    }

    private fun renderStatusUnknown(message: String) {
        tvUsageNote.text = message
        styleStatusButtons(selected = null)
    }

    private fun styleStatusButtons(selected: MaterialButton?) {
        val ctx = requireContext()

        val orange = ContextCompat.getColor(ctx, R.color.brand_orange)
        val white = ContextCompat.getColor(ctx, R.color.white)
        val tertiary = ContextCompat.getColor(ctx, R.color.text_tertiary)

        fun apply(btn: MaterialButton, isSelected: Boolean) {
            btn.isClickable = false
            btn.isFocusable = false
            btn.isEnabled = true  // disabled로 만들면 회색으로 죽어서 “선택 강조”가 안 보임

            if (isSelected) {
                btn.backgroundTintList = ColorStateList.valueOf(orange)
                btn.setTextColor(ContextCompat.getColor(ctx, android.R.color.white))
                btn.strokeWidth = 0
                btn.strokeColor = null
            } else {
                btn.backgroundTintList = ColorStateList.valueOf(white)
                btn.setTextColor(tertiary)
                btn.strokeWidth = (2f * resources.displayMetrics.density).toInt()
                btn.strokeColor = ColorStateList.valueOf(tertiary)
            }
        }

        apply(btnActive, selected === btnActive)
        apply(btnUnused, selected === btnUnused)
        apply(btnCancel, selected === btnCancel)
    }

    private fun hasUsageStatsPermission(): Boolean {
        val ctx = requireContext()
        val appOps = ctx.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                ctx.packageName
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                ctx.packageName
            )
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    /**
     * 최근 30일 “실행 횟수”를 근사치로 계산:
     * - ACTIVITY_RESUMED 이벤트를 카운트
     * - 같은 세션에서 여러 번 RESUMED 잡히는 걸 줄이려고 10초 디바운스
     */
    private fun countLaunchesLast30Days(targetPackage: String): Int {
        val ctx = requireContext()
        val usm = ctx.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager

        val end = System.currentTimeMillis()
        val start = end - 30L * 24 * 60 * 60 * 1000

        val events = usm.queryEvents(start, end)
        val e = UsageEvents.Event()

        var count = 0
        var lastCountedAt = 0L

        while (events.hasNextEvent()) {
            events.getNextEvent(e)
            if (e.packageName == targetPackage && e.eventType == UsageEvents.Event.ACTIVITY_RESUMED) {
                if (e.timeStamp - lastCountedAt > 10_000) {
                    count++
                    lastCountedAt = e.timeStamp
                }
            }
        }
        return count
    }

    /**
     * util 파일 없이 Fragment 안에서 처리.
     * 여기 매핑에 너희가 쓰는 서비스들 계속 추가하면 됨.
     */
    private fun resolvePackageName(serviceName: String): String? {
        val s = serviceName.lowercase(Locale.getDefault())

        return when {
            s.contains("netflix") || s.contains("넷플릭스") ->
                "com.netflix.mediaclient"

            s.contains("disney") || s.contains("디즈니") ->
                "com.disney.disneyplus"

            s.contains("tving") || s.contains("티빙") ->
                "net.cj.cjhv.gs.tving"

            s.contains("wavve") || s.contains("웨이브") ->
                "kr.co.captv.pooqV2"

            s.contains("watcha") || s.contains("왓챠") ->
                "com.frograms.wplay"

            s.contains("laftel") || s.contains("라프텔") ->
                "laftel.net.laftel" // (글로벌 버전이 따로 있으면 net.laftel.global 도 존재)

            // Apple TV는 기기/스토어 리스팅에 따라 2개가 보이기도 해서 필요하면 둘 다 체크
            s.contains("apple tv") || s.contains("애플tv") || s.contains("애플 tv") || s.contains("애플티비") ->
                "com.apple.atve.androidtv.appletv" // 또는 com.apple.atve.sony.appletv

            s.contains("coupang play") || s.contains("쿠팡플레이") ->
                "com.coupang.mobile.play"

            // MUSIC
            s.contains("youtube music") || s.contains("유튜브뮤직") || s.contains("유튜브 뮤직") ->
                "com.google.android.apps.youtube.music"

            s.contains("youtube") || s.contains("유튜브") ->
                "com.google.android.youtube"

            s.contains("spotify") || s.contains("스포티파이") ->
                "com.spotify.music"

            s.contains("apple music") || s.contains("애플뮤직") ->
                "com.apple.android.music"

            s.contains("melon") || s.contains("멜론") ->
                "com.iloen.melon"

            s.contains("flo") || s.contains("플로") ->
                "skplanet.musicmate"

            s.contains("genie") || s.contains("지니") ->
                "com.ktmusic.geniemusic"

            s.contains("bugs") || s.contains("벅스") ->
                "com.neowiz.android.bugs"

            // LIFE
            s.contains("snow") || s.contains("스노우") ->
                "com.campmobile.snow"

            s.contains("배달의민족") || s.contains("배달의 민족") || s.contains("배민") ->
                "com.sampleapp"

            // 카카오 이모티콘 플러스/톡클라우드도 보통 '카카오톡' 앱 안에서 쓰는 서비스라 카톡으로 매핑
            s.contains("kakao") || s.contains("카카오") || s.contains("톡클라우드") || s.contains("이모티콘") ->
                "com.kakao.talk"

            // SHOPPING
            // (쿠팡플레이보다 아래에 있어야 함: "coupang play" 먼저 잡히게)
            s.contains("coupang") || s.contains("쿠팡") || s.contains("와우") ->
                "com.coupang.mobile"

            s.contains("naver") || s.contains("네이버") ->
                "com.nhn.android.search"

            s.contains("마켓컬리") || s.contains("컬리") || s.contains("kurly") ->
                "com.dbs.kurly.m2"

            // PRODUCTIVITY
            s.contains("notion") || s.contains("노션") ->
                "notion.id"

            // Google Workspace는 '하나의 앱'이라기보다 Gmail/Drive/Meet 등 묶음이라,
            // 여기선 대표로 Drive(구글 드라이브)로 매핑 (원하면 후보 리스트 방식으로 바꿔줄게)
            s.contains("google workspace") || s.contains("구글 워크스페이스") || s.contains("workspace") ->
                "com.google.android.apps.docs"

            s.contains("microsoft 365") || s.contains("office 365") || s.contains("ms 365") ->
                "com.microsoft.office.officehubrow"

            s.contains("chatgpt") ->
                "com.openai.chatgpt"

            s.contains("figma") ->
                "com.figma.mirror"

            // GAME
            // Game Pass는 전용앱이 사라지거나 지역에 따라 달라서, 현재는 Xbox 앱으로 매핑하는 편이 안전함
            s.contains("xbox") || s.contains("game pass") || s.contains("게임패스") ->
                "com.microsoft.xboxone.smartglass"

            s.contains("playstation") || s.contains("ps plus") || s.contains("플레이스테이션") || s.contains("플스") ->
                "com.scee.psxandroid"

            // EDUCATION
            s.contains("duolingo") || s.contains("듀오링고") ->
                "com.duolingo"

            s.contains("말해보카") ->
                "kr.epopsoft.word"

            s.contains("qanda") || s.contains("콴다") ->
                "com.mathpresso.qanda"

            s.contains("밀리") || s.contains("millie") ->
                "kr.co.millie.millieshelf"

            s.contains("리디") || s.contains("ridi") ->
                "com.initialcoms.ridi"

            s.contains("speak") || s.contains("스픽") ->
                "com.selabs.speak"

            // iCloud+는 안드로이드 공식 앱이 없어서 null 처리
            s.contains("icloud") || s.contains("아이클라우드") ->
                null

            else -> null
        }
    }

    private fun calcNextPayText(billingDay: Int): Pair<String, String> {
        val cal = Calendar.getInstance()
        val today = cal.clone() as Calendar

        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH)

        cal.set(Calendar.DAY_OF_MONTH, min(billingDay, cal.getActualMaximum(Calendar.DAY_OF_MONTH)))
        if (!cal.after(today)) {
            cal.add(Calendar.MONTH, 1)
            cal.set(Calendar.DAY_OF_MONTH, min(billingDay, cal.getActualMaximum(Calendar.DAY_OF_MONTH)))
        }

        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)

        val nextPay = String.format("%04d-%02d-%02d", y, m, d)

        val diffMillis = cal.timeInMillis - today.timeInMillis
        val diffDays = (diffMillis / (24 * 60 * 60 * 1000)).toInt()
        val dday = if (diffDays == 0) "D-DAY" else "D-$diffDays"

        return "다음 결제일: $nextPay" to dday
    }
}
