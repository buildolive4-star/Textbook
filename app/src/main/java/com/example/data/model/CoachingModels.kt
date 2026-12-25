package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class BlogArticle(
    @DocumentId val id: String = "",
    val title: String = "",
    val category: String = "CIA",
    val summary: String = "",
    val content: String = "",
    val author: String = "Finzo Faculty",
    val readMinutes: Long = 5L,
    val coverAccentHex: String = "#B37400",
    val published: Boolean = true,
    val createdBy: String = "system",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BlogComment(
    @DocumentId val id: String = "",
    val blogId: String = "",
    val userId: String = "",
    val userName: String = "Student",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BlogLike(
    @DocumentId val id: String = "",
    val blogId: String = "",
    val userId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OrderReceipt(
    @DocumentId val id: String = "",
    val userId: String = "",
    val orderNumber: String = "",
    val planTier: String = "MONTHLY",
    val planName: String = "Monthly Plus",
    val amountInr: Long = 99L,
    val paymentMethod: String = "UPI",
    val status: String = "PAID",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SupportFeedback(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "Student",
    val category: String = "HELP",
    val rating: Long = 5L,
    val subject: String = "",
    val message: String = "",
    val status: String = "SUBMITTED",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminStudentAlert(
    @DocumentId val id: String = "",
    val userId: String = "",
    val studentName: String = "Student",
    val studentEmail: String = "",
    val eventType: String = "APP_LOGIN",
    val summary: String = "",
    val readByAdmin: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class CoachingCourse(
    val id: String,
    val title: String,
    val shortCode: String,
    val category: String,
    val tagline: String,
    val description: String,
    val instructor: String,
    val modulesCount: Int,
    val lecturesCount: Int,
    val mockTestsCount: Int,
    val durationLabel: String,
    val feeLabel: String,
    val isFeatured: Boolean,
    val highlights: List<String>,
    val syllabusModules: List<String>,
    val linkedAssessmentId: String,
    val sampleYoutubeUrl: String
)

data class FaqItem(
    val question: String,
    val answer: String
)

data class SocialFeedHighlight(
    val id: String,
    val platform: String,
    val handle: String,
    val title: String,
    val caption: String,
    val timeAgo: String,
    val url: String
)

object CoachingCatalog {

    const val CENTER_NAME = "Gmsisuccess"
    const val CENTER_ADDRESS = "2nd Floor, New Vohra House, Above Kajal Jewellers, Opposite Goregaon Rly Station, Grampanchayat Road, Goregaon West, Mumbai 400104, Maharashtra, India"
    const val CENTER_MAP_QUERY = "New Vohra House, Opposite Goregaon Railway Station, Grampanchayat Road, Goregaon West, Mumbai 400104"
    const val GOOGLE_MAPS_DIRECT_URL = "https://maps.app.goo.gl/WWfB9ZKw45Supitx6?g_st=ac"
    const val CENTER_LAT = 19.1646
    const val CENTER_LNG = 72.8490
    const val SUPPORT_PHONE = "+919773464206"
    const val SUPPORT_PHONE_DISPLAY = "9773464206"
    const val SUPPORT_PHONE_ALT = "+919321840722"
    const val SUPPORT_PHONE_ALT_DISPLAY = "9321840722"
    const val SUPPORT_WHATSAPP = "919773464206"
    const val SUPPORT_EMAIL = "gmsisuccess1@gmail.com"

    const val FACEBOOK_URL = "https://www.facebook.com/share/1HSPei81pU/"
    const val INSTAGRAM_URL = "https://www.instagram.com/invites/contact/?utm_source=ig_contact_invite&utm_medium=copy_link&utm_content=koh2xmg"
    const val INSTAGRAM_HANDLE = "@gmsisuccessgms"
    const val YOUTUBE_URL = "https://www.youtube.com/"
    const val LINKEDIN_URL = "https://www.linkedin.com/"
    const val PINTEREST_URL = "https://www.pinterest.com/"
    const val X_TWITTER_URL = "https://x.com/"
    const val APP_WEBSITE_URL = "https://buildolive4-star.github.io/Textbook/"
    const val PRIVACY_POLICY_URL = "https://buildolive4-star.github.io/Textbook/privacy-policy.html"
    const val TERMS_URL = "https://buildolive4-star.github.io/Textbook/terms.html"
    const val ACCOUNT_DELETION_URL = "https://buildolive4-star.github.io/Textbook/delete-account.html"

    val blogCategories = listOf("All", "CIA", "CS", "CMA", "Exam Tips")

    val coachingCourses: List<CoachingCourse> = listOf(
        CoachingCourse(
            id = "course_cia_part1",
            title = "CIA Part 1 — Essentials of Internal Auditing",
            shortCode = "CIA Part 1",
            category = "CIA",
            tagline = "IIA Global 2026 Syllabus • Live + Recorded + 10 Full Mocks",
            description = "Master Foundations of Internal Auditing, Independence & Objectivity, Proficiency & Due Professional Care, Quality Assurance, Governance, Risk Management, and Fraud Risks.",
            instructor = "CA & CIA Senior Faculty",
            modulesCount = 6,
            lecturesCount = 48,
            mockTestsCount = 10,
            durationLabel = "12 Weeks • New Batch",
            feeLabel = "Included in Pro",
            isFeatured = true,
            highlights = listOf(
                "100% aligned to IIA Global Internal Audit Standards",
                "Case Study MCQ drills with topic-wise evaluation reports",
                "Downloadable PDF summary notes & 12-point exam checklist",
                "Weekly live doubt clearing & AI Tutor support"
            ),
            syllabusModules = listOf(
                "Domain 1: Foundations of Internal Auditing (15%)",
                "Domain 2: Independence and Objectivity (15%)",
                "Domain 3: Proficiency & Due Professional Care (18%)",
                "Domain 4: Quality Assurance & Improvement Program (7%)",
                "Domain 5: Governance, Risk Management & Control (35%)",
                "Domain 6: Fraud Risks & Red Flags (10%)"
            ),
            linkedAssessmentId = "exam_cia_part1_mock",
            sampleYoutubeUrl = "https://www.youtube.com/watch?v=M7lc1UVf-VE"
        ),
        CoachingCourse(
            id = "course_cia_part2",
            title = "CIA Part 2 — Practice of Internal Auditing",
            shortCode = "CIA Part 2",
            category = "CIA",
            tagline = "Engagement Planning, Audit Evidence & Reporting Mastery",
            description = "Hands-on training on Managing the Internal Audit Activity, Risk-Based Audit Planning, Performing Audit Engagements, Sampling Techniques, and Communicating Results.",
            instructor = "CIA Lead Mentor",
            modulesCount = 4,
            lecturesCount = 42,
            mockTestsCount = 10,
            durationLabel = "10 Weeks • New Batch",
            feeLabel = "Included in Pro",
            isFeatured = true,
            highlights = listOf(
                "Real-world audit engagement case scenarios",
                "Sampling, analytical procedures & workpaper mastery",
                "Full timed Virtual Exams with topper comparison",
                "Printable completion certificate upon 75%+ mock score"
            ),
            syllabusModules = listOf(
                "Domain 1: Managing the Internal Audit Activity (20%)",
                "Domain 2: Planning the Engagement (20%)",
                "Domain 3: Performing the Engagement (40%)",
                "Domain 4: Communicating Results & Monitoring Progress (20%)"
            ),
            linkedAssessmentId = "exam_cia_part2_mock",
            sampleYoutubeUrl = "https://www.youtube.com/watch?v=aqz-KE-bpKQ"
        ),
        CoachingCourse(
            id = "course_cma_pro",
            title = "CMA — Financial Planning, Performance & Analytics",
            shortCode = "CMA",
            category = "CMA",
            tagline = "Cost Management, Budgeting, Variance & Internal Controls",
            description = "Structured coaching for CMA candidates covering External Financial Reporting, Planning & Forecasting, Performance Management, Costing, and Technology Analytics.",
            instructor = "CMA & Finance Panel",
            modulesCount = 6,
            lecturesCount = 54,
            mockTestsCount = 8,
            durationLabel = "16 Weeks",
            feeLabel = "Included in Pro",
            isFeatured = false,
            highlights = listOf(
                "Step-by-step variance & budgeting numericals",
                "Chapter-wise timed practice quizzes",
                "Formula sheets & essay-prep structured outlines"
            ),
            syllabusModules = listOf(
                "Section A: External Financial Reporting Decisions",
                "Section B: Planning, Budgeting & Forecasting",
                "Section C: Performance Management & Variance",
                "Section D: Cost Management & Overhead Allocation",
                "Section E: Internal Controls & COSO Framework",
                "Section F: Technology & Data Analytics"
            ),
            linkedAssessmentId = "exam_cia_chapter_drill",
            sampleYoutubeUrl = "https://www.youtube.com/watch?v=M7lc1UVf-VE"
        ),
        CoachingCourse(
            id = "course_cs_exec",
            title = "CS Executive — Corporate Law & Governance",
            shortCode = "CS",
            category = "CS",
            tagline = "Companies Act, SEBI Compliance & Secretarial Audit",
            description = "Comprehensive corporate governance, board procedures, drafting, and statutory compliance program tailored for CS aspirants.",
            instructor = "CS Corporate Law Faculty",
            modulesCount = 5,
            lecturesCount = 40,
            mockTestsCount = 8,
            durationLabel = "14 Weeks",
            feeLabel = "Included in Pro",
            isFeatured = false,
            highlights = listOf(
                "Case law summaries & section memory charts",
                "Objective + case-based virtual mock tests",
                "Exam-day drafting checklists & revision notes"
            ),
            syllabusModules = listOf(
                "Module 1: Incorporation & Share Capital",
                "Module 2: Directors, Board Meetings & KMP",
                "Module 3: Secretarial Audit & Compliance",
                "Module 4: SEBI LODR & Capital Markets",
                "Module 5: Corporate Restructuring & Ethics"
            ),
            linkedAssessmentId = "exam_cia_chapter_drill",
            sampleYoutubeUrl = "https://www.youtube.com/watch?v=aqz-KE-bpKQ"
        )
    )

    val starterCoachingAssessments: List<Assessment> = listOf(
        Assessment(
            id = "exam_cia_part1_mock",
            title = "CIA Part 1 — Full Virtual Mock Exam",
            subject = "CIA Part 1",
            classLevel = "Professional",
            mode = "EXAM",
            category = "CIA Part 1",
            durationMinutes = 15,
            totalMarks = 24,
            instructions = "• Real Virtual Exam Mode: Countdown timer with auto-submit at 00:00.\n• Covers Independence, Governance, Risk Management, Internal Control & Fraud.\n• Includes MCQ, True/False, and Case Study MCQ formats.\n• Instant Evaluation Report with Topic-wise Analysis, Time Analysis, Topper Comparison & PDF Certificate.",
            premiumOnly = false,
            published = true,
            questions = listOf(
                QuestionItem(
                    prompt = "To preserve organizational independence, the Chief Audit Executive (CAE) should report functionally to which body?",
                    type = "MCQ",
                    options = listOf(
                        "Chief Financial Officer (CFO)",
                        "The Board / Audit Committee",
                        "External Statutory Auditors",
                        "Chief Operations Officer (COO)"
                    ),
                    correctIndex = 1,
                    explanation = "Under IIA Standards, the CAE must report functionally to the Board (or Audit Committee) and administratively to senior management (such as the CEO) to safeguard independence.",
                    topic = "Independence",
                    marks = 4
                ),
                QuestionItem(
                    prompt = "Based on the scenario above, what is the most appropriate action for the CAE?",
                    type = "CASE_STUDY",
                    casePassage = "CASE STUDY: Priya joined the internal audit team 5 months ago after serving for 3 years as the Accounts Payable Manager at the same company. The annual audit plan schedules an assurance review of the Accounts Payable disbursement controls next month.",
                    options = listOf(
                        "Assign Priya to lead the audit because she knows the process best",
                        "Prohibit Priya from providing assurance on Accounts Payable until at least 1 year has passed",
                        "Allow Priya to audit it if she signs a verbal disclaimer",
                        "Cancel the Accounts Payable audit for the current year"
                    ),
                    correctIndex = 1,
                    explanation = "Objectivity is presumed to be impaired if an internal auditor provides assurance services for an activity for which they had operational responsibility within the previous 12 months.",
                    topic = "Independence",
                    marks = 4
                ),
                QuestionItem(
                    prompt = "Which type of risk remains AFTER management has implemented internal controls and risk mitigation responses?",
                    type = "MCQ",
                    options = listOf(
                        "Inherent Risk",
                        "Control Risk",
                        "Residual Risk",
                        "Detection Risk"
                    ),
                    correctIndex = 2,
                    explanation = "Residual risk is the level of risk that remains after management takes action (implements controls) to reduce the impact and likelihood of an adverse event.",
                    topic = "Risk Management",
                    marks = 4
                ),
                QuestionItem(
                    prompt = "True or False: Implementing strong preventive controls guarantees 100% absolute assurance that financial fraud can never occur.",
                    type = "TRUE_FALSE",
                    options = listOf("True", "False"),
                    correctIndex = 1,
                    explanation = "False! Internal controls provide reasonable—not absolute—assurance due to inherent limitations such as management override, collusion, and human error.",
                    topic = "Internal Control",
                    marks = 4
                ),
                QuestionItem(
                    prompt = "In the scenario above, which fraud triangle element is MOST clearly illustrated by the manager's refusal to take leave and sole control over vendor approvals?",
                    type = "CASE_STUDY",
                    casePassage = "CASE STUDY: During a procurement audit, you observe that the Purchasing Manager has not taken a single vacation in 4 years, personally creates new vendor master records, and also approves vendor invoices without secondary sign-off.",
                    options = listOf(
                        "Financial Pressure",
                        "Perceived Opportunity",
                        "Rationalization",
                        "External Collusion"
                    ),
                    correctIndex = 1,
                    explanation = "Lack of segregation of duties (creating vendors AND approving invoices) and absence of mandatory rotation/vacation create a classic Perceived Opportunity to commit and conceal fraud.",
                    topic = "Fraud Risks",
                    marks = 4
                ),
                QuestionItem(
                    prompt = "Which component of the COSO Internal Control Framework serves as the foundation for all other components, setting the 'tone at the top'?",
                    type = "MCQ",
                    options = listOf(
                        "Monitoring Activities",
                        "Control Environment",
                        "Information & Communication",
                        "Control Activities"
                    ),
                    correctIndex = 1,
                    explanation = "The Control Environment establishes ethical values, integrity, governance structure, and tone at the top, forming the foundation of COSO's five components.",
                    topic = "Governance",
                    marks = 4
                )
            )
        ),
        Assessment(
            id = "exam_cia_part2_mock",
            title = "CIA Part 2 — Practice of Internal Auditing Mock",
            subject = "CIA Part 2",
            classLevel = "Professional",
            mode = "EXAM",
            category = "CIA Part 2",
            durationMinutes = 15,
            totalMarks = 20,
            instructions = "• Focused on CIA Part 2: Engagement Planning, Audit Evidence, Sampling & Reporting.\n• Includes Case Study MCQ, True/False & Standard MCQ.\n• Complete to unlock your Topic-wise Radar, Time-per-Question Report & Certificate.",
            premiumOnly = false,
            published = true,
            questions = listOf(
                QuestionItem(
                    prompt = "Which type of audit evidence is generally considered the MOST reliable?",
                    type = "MCQ",
                    options = listOf(
                        "Oral confirmation from the auditee",
                        "Internal spreadsheet prepared by the department clerk",
                        "Direct physical observation and re-performance by the auditor",
                        "Unsigned photocopy of a purchase order"
                    ),
                    correctIndex = 2,
                    explanation = "Direct auditor-generated evidence (physical inspection, re-performance) and independent third-party confirmations rank highest in reliability.",
                    topic = "Audit Evidence",
                    marks = 4
                ),
                QuestionItem(
                    prompt = "Which sampling method should the auditor choose in the scenario above?",
                    type = "CASE_STUDY",
                    casePassage = "CASE STUDY: An internal auditor is testing whether 5,000 purchase orders received proper supervisory approval signatures (Yes/No compliance check) and wants to estimate the control deviation rate statistically.",
                    options = listOf(
                        "Attribute Sampling",
                        "Monetary Unit Sampling (MUS)",
                        "Judgmental Haphazard Sampling",
                        "Cluster Geographic Sampling"
                    ),
                    correctIndex = 0,
                    explanation = "Attribute Sampling is specifically designed for tests of controls where each sampled item has a binary outcome (deviation / no deviation).",
                    topic = "Sampling",
                    marks = 4
                ),
                QuestionItem(
                    prompt = "True or False: Engagement workpapers belong to the organization, and access by external parties generally requires approval from senior management and/or legal counsel.",
                    type = "TRUE_FALSE",
                    options = listOf("True", "False"),
                    correctIndex = 0,
                    explanation = "True! Audit records are organizational property; the CAE must control access and obtain management/legal approval before releasing them externally.",
                    topic = "Engagement Management",
                    marks = 4
                ),
                QuestionItem(
                    prompt = "When an engagement observation is drafted in an audit report, what are the four classic attributes (4 Cs / CCCE) of a complete audit finding?",
                    type = "MCQ",
                    options = listOf(
                        "Cost, Control, Compliance, Closure",
                        "Criteria, Condition, Cause, Effect",
                        "Checklist, Context, Conclusion, Evidence",
                        "Charter, Competence, Communication, Ethics"
                    ),
                    correctIndex = 1,
                    explanation = "Every well-written audit finding includes Criteria (what should be), Condition (what is), Cause (why the gap occurred), and Effect (risk/impact).",
                    topic = "Audit Reporting",
                    marks = 4
                ),
                QuestionItem(
                    prompt = "If management decides to accept a high residual risk that the CAE believes exceeds the organization's risk appetite, what must the CAE do first?",
                    type = "MCQ",
                    options = listOf(
                        "Report immediately to the local police",
                        "Discuss the matter with senior management, and if unresolved, escalate to the Board",
                        "Modify the audit report to remove the risk rating",
                        "Resign from the organization immediately"
                    ),
                    correctIndex = 1,
                    explanation = "Under IIA Standards, the CAE must discuss unacceptable residual risk with senior management; if the issue remains unresolved, the CAE must communicate it to the Board.",
                    topic = "Risk Management",
                    marks = 4
                )
            )
        ),
        Assessment(
            id = "exam_cia_chapter_drill",
            title = "Chapter-wise Drill: Independence, Risk & Governance",
            subject = "CIA Part 1",
            classLevel = "Professional",
            mode = "QUIZ",
            category = "Chapter-wise",
            durationMinutes = 8,
            totalMarks = 16,
            instructions = "Quick chapter-wise practice drill to sharpen Independence & Risk Assessment accuracy.",
            premiumOnly = false,
            published = true,
            questions = listOf(
                QuestionItem(
                    prompt = "Which document formally defines the internal audit activity's purpose, authority, and responsibility?",
                    type = "MCQ",
                    options = listOf("Employee Handbook", "Internal Audit Charter", "Annual Financial Statement", "Vendor Policy"),
                    correctIndex = 1,
                    explanation = "The Internal Audit Charter is approved by the Board and establishes internal audit's mandate, authority, and reporting lines.",
                    topic = "Governance",
                    marks = 4
                ),
                QuestionItem(
                    prompt = "True or False: Performing a consulting engagement automatically impairs an auditor's objectivity for all future assurance engagements in unrelated departments.",
                    type = "TRUE_FALSE",
                    options = listOf("True", "False"),
                    correctIndex = 1,
                    explanation = "False! Consulting in one area does not impair objectivity in unrelated departments, provided the auditor did not assume management responsibility.",
                    topic = "Independence",
                    marks = 4
                ),
                QuestionItem(
                    prompt = "Evaluating risks by multiplying likelihood and impact BEFORE considering existing controls measures:",
                    type = "MCQ",
                    options = listOf("Inherent Risk", "Residual Risk", "Audit Risk", "Sampling Risk"),
                    correctIndex = 0,
                    explanation = "Inherent risk is the raw exposure to risk in the absence of any mitigating controls.",
                    topic = "Risk Management",
                    marks = 4
                ),
                QuestionItem(
                    prompt = "Which of the following is a Detective Control?",
                    type = "MCQ",
                    options = listOf(
                        "Pre-numbered invoice entry validation",
                        "Monthly bank reconciliation performed by an independent clerk",
                        "Password lock on ERP login",
                        "Segregation of authorization and custody"
                    ),
                    correctIndex = 1,
                    explanation = "Monthly bank reconciliation identifies errors or unauthorized transactions AFTER they have occurred, making it a detective control.",
                    topic = "Internal Control",
                    marks = 4
                )
            )
        )
    )

    val starterYoutubeLectures: List<StudyMaterial> = listOf(
        StudyMaterial(
            id = "yt_cia_part1_intro",
            title = "CIA Part 1: Independence, Objectivity & Governance Masterclass",
            category = "Video Lecture",
            subject = "CIA Part 1",
            classLevel = "Professional",
            chapterTitle = "Domain 1 & 2 • YouTube Lecture",
            description = "Watch inside the app: Functional vs Administrative reporting, impairment rules, and real exam MCQ tricks.",
            contentBody = """
                YOUTUBE LECTURE HIGHLIGHTS:
                [00:00] Internal Audit Charter & Board Reporting Lines
                [06:15] 1-Year Cooling-Off Rule for Objectivity Impairment
                [14:30] Solving High-Trap CIA Case Study MCQs
                [21:00] Summary Sheet & Practice Assignment
            """.trimIndent(),
            videoUrl = "https://www.youtube.com/watch?v=M7lc1UVf-VE",
            videoDurationMinutes = 24,
            premiumOnly = false,
            published = true
        ),
        StudyMaterial(
            id = "yt_cia_part2_sampling",
            title = "CIA Part 2: Audit Evidence, Sampling & 4Cs Audit Reporting",
            category = "Video Lecture",
            subject = "CIA Part 2",
            classLevel = "Professional",
            chapterTitle = "Domain 3 & 4 • YouTube Lecture",
            description = "Complete walkthrough of Attribute vs Monetary Unit Sampling and drafting high-impact audit findings.",
            contentBody = """
                YOUTUBE LECTURE HIGHLIGHTS:
                [00:00] Reliability Hierarchy of Audit Evidence
                [08:10] Attribute Sampling vs Discovery vs MUS
                [15:40] Writing Crisp Criteria-Condition-Cause-Effect Findings
                [22:15] Escalating Unacceptable Residual Risk to the Board
            """.trimIndent(),
            videoUrl = "https://www.youtube.com/watch?v=aqz-KE-bpKQ",
            videoDurationMinutes = 28,
            premiumOnly = false,
            published = true
        )
    )

    val starterBlogs: List<BlogArticle> = listOf(
        BlogArticle(
            id = "blog_how_to_attempt_cia_mcq",
            title = "How to Attempt CIA MCQ Without Second-Guessing",
            category = "CIA",
            summary = "A proven 4-step elimination technique to crack IIA's tricky 'MOST appropriate' and 'BEST next step' questions under time pressure.",
            content = """
                Cracking the Certified Internal Auditor (CIA) exam isn't just about memorizing standards—it's about reading the stem with surgical precision.

                1. Read the Last Sentence First
                Before diving into a 6-line case study, read the final question stem. Are they asking for the MOST effective control, the FIRST action, or the EXCEPT option? Highlighting qualifiers like MOST, LEAST, FIRST, and NOT prevents 40% of silly mistakes.

                2. Spot the Role You Are Playing
                CIA questions test whether you act as an Internal Auditor—never as Management. If an option says "implement the control" or "approve the vendor payment", eliminate it immediately. Internal auditors advise, evaluate, and report; management owns controls.

                3. Eliminate Two Distractors Fast
                In almost every IIA MCQ, two options violate either Independence, Risk Priority, or Standards. Narrow down to the final two and ask: "Which option addresses the root cause rather than just a symptom?"

                4. Respect the 70-Second Clock
                Never spend 4 minutes wrestling with a single question. Pick your best instinct, tap 'Mark for Review' in the Virtual Exam palette, and move on. You can revisit flagged items with fresh eyes at the end.

                Practice this exact strategy in Finzo's CIA Part 1 & Part 2 Virtual Mock Tests and inspect your Time-per-Question report after every test!
            """.trimIndent(),
            author = "Gmsisuccess CIA Faculty",
            readMinutes = 5,
            coverAccentHex = "#B37400",
            published = true
        ),
        BlogArticle(
            id = "blog_12_point_checklist",
            title = "12-Point Exam Day Checklist for CIA, CS & CMA Aspirants",
            category = "Exam Tips",
            summary = "Don't let exam-day stress cost you 10 marks. Follow this 12-point preparation and test-center readiness checklist.",
            content = """
                The last 48 hours before your certification exam can make or break your final score. Use this 12-point checklist:

                1. Confirm your exam appointment confirmation email and test center address.
                2. Pack two valid government-issued photo IDs matching your exact registration name.
                3. Review your Weak Topics list from your last 3 Mock Test Evaluation Reports.
                4. Revise short formula sheets and IIA Standard keywords—do NOT start brand-new chapters.
                5. Practice 1 timed mini-drill (15 mins) to keep your pacing warm without mental fatigue.
                6. Sleep at least 7.5 hours the night before—memory recall depends on REM sleep.
                7. Eat a light, low-sugar breakfast to avoid mid-exam energy crashes.
                8. Reach the center 45 minutes early to complete check-in calmly.
                9. Use the scratch pad to jot down tricky ratios or COSO/Standards mnemonics in minute 1.
                10. Follow the two-pass rule: answer confident questions first, flag lengthy case studies for pass two.
                11. Never leave any question unanswered—there is NO negative marking in CIA exams!
                12. Review flagged answers only if you find a clear logical flaw—trust your first analytical judgment.
            """.trimIndent(),
            author = "GMSiSuccess Mentors",
            readMinutes = 4,
            coverAccentHex = "#0E9F6E",
            published = true
        ),
        BlogArticle(
            id = "blog_cma_variance_blueprint",
            title = "CMA Cost & Variance Analysis: 5-Minute Memory Framework",
            category = "CMA",
            summary = "Master Direct Material, Labor, and Overhead variances with one visual column diagram you can draw in 30 seconds.",
            content = """
                Many CMA candidates lose precious minutes trying to memorize 12 separate variance formulas. Instead, master the 3-column engine:

                Column 1: Actual Quantity × Actual Price (AQ × AP)
                Column 2: Actual Quantity × Standard Price (AQ × SP)
                Column 3: Standard Quantity Allowed × Standard Price (SQ × SP)

                • Price / Rate Variance = Column 1 vs. Column 2
                • Efficiency / Usage Variance = Column 2 vs. Column 3

                Remember the golden rule for Favorable (F) vs. Unfavorable (U):
                For COSTS: Actual < Standard = Favorable!
                For REVENUES: Actual > Standard = Favorable!

                Apply this framework in our timed quizzes and track your accuracy jump in Topic-wise Analysis.
            """.trimIndent(),
            author = "CMA Finance Desk",
            readMinutes = 6,
            coverAccentHex = "#EA580C",
            published = true
        ),
        BlogArticle(
            id = "blog_cs_corporate_law_tips",
            title = "CS Executive: High-Weightage Companies Act Sections to Revise",
            category = "CS",
            summary = "Focus your final 30 days on Board Meetings, Related Party Transactions, CSR, and Secretarial Audit provisions.",
            content = """
                Scoring an exemption in CS Corporate Law requires sharp command over statutory limits, timelines, and board resolutions:

                • Section 173 (Board Meetings): Minimum 4 meetings per year, maximum gap of 120 days between two consecutive meetings, and 7 days' notice.
                • Section 177 & 178 (Audit & NRC Committees): Independence composition, vigil mechanism, and related party omnibus approvals.
                • Section 188 (Related Party Transactions): Arm's length & ordinary course of business exemptions.
                • Section 204 (Secretarial Audit): Form MR-3 applicability thresholds for listed and specified public companies.

                Tip: Summarize timelines (7 days, 15 days, 30 days, 60 days) on a single flashcard sheet and review it daily!
            """.trimIndent(),
            author = "CS Law Panel",
            readMinutes = 5,
            coverAccentHex = "#2563EB",
            published = true
        )
    )

    val socialFeedHighlights: List<SocialFeedHighlight> = listOf(
        SocialFeedHighlight(
            id = "soc_1",
            platform = "YouTube",
            handle = "@FinzoCoaching",
            title = "New Batch Live: CIA Part 1 & Part 2 Fast-Track 2026",
            caption = "Watch our free orientation session covering syllabus changes, study plan & 100+ case study MCQs.",
            timeAgo = "2 hours ago",
            url = YOUTUBE_URL
        ),
        SocialFeedHighlight(
            id = "soc_2",
            platform = "Instagram",
            handle = INSTAGRAM_HANDLE,
            title = "Daily Infographic: COSO 5 Components & 17 Principles",
            caption = "Follow @gmsisuccessgms for daily CIA, CS & CMA revision reels and exam checklists!",
            timeAgo = "Yesterday",
            url = INSTAGRAM_URL
        ),
        SocialFeedHighlight(
            id = "soc_3",
            platform = "LinkedIn",
            handle = "Finzo / GMSiSuccess",
            title = "Congratulations to our 42 New CIA & CMA Passouts!",
            caption = "Real dedication + timed virtual mock tests = Global Certification Success.",
            timeAgo = "3 days ago",
            url = LINKEDIN_URL
        ),
        SocialFeedHighlight(
            id = "soc_4",
            platform = "Facebook",
            handle = "Finzo Coaching Community",
            title = "Weekend Free All-India Mock Test Marathon",
            caption = "Join 1,500+ aspirants this Sunday for timed mock exams with live topper rankings.",
            timeAgo = "5 days ago",
            url = FACEBOOK_URL
        )
    )

    val faqItems: List<FaqItem> = listOf(
        FaqItem(
            question = "How does Virtual Exam Mode work?",
            answer = "Open the Tests tab and pick any CIA Part 1, CIA Part 2, Chapter-wise, or Board Mock Exam. You get a real countdown timer, Question Palette, Mark for Review, automatic submit when time ends, and an instant Evaluation Report with Topic-wise & Time analysis."
        ),
        FaqItem(
            question = "How do I download my PDF Evaluation Report & Certificate?",
            answer = "Right after submitting any Mock Test, scroll to the Evaluation Report actions and tap 'Download PDF Report' or 'Download Certificate'. The PDF is saved directly to your device and can be opened or shared on WhatsApp."
        ),
        FaqItem(
            question = "Can I watch YouTube lectures inside the app?",
            answer = "Yes! Open Videos from the Home quick strip or Courses, and tap any YouTube lecture to watch it directly inside Finzo's embedded player without leaving the app."
        ),
        FaqItem(
            question = "How do I contact the coaching center or get directions?",
            answer = "Open Connect & Map from Home or Profile. Visit Gmsisuccess at 2nd Floor, New Vohra House, Above Kajal Jewellers, Opposite Goregaon Rly Station, Grampanchayat Road, Goregaon West, Mumbai 400104, or call 9773464206 / 9321840722."
        ),
        FaqItem(
            question = "How can I change my account password or security settings?",
            answer = "Finzo uses secure Google Sign-In so you never have to remember a separate password. You can manage your Google account password, edit your profile details, or delete your account anytime under Profile → Account & Settings."
        )
    )
}
