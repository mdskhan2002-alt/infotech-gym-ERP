package com.example.data

import kotlinx.coroutines.delay

data class ChatMessage(
    val id: String,
    val sender: String, // "user" or "ai"
    val text: String,
    val timestamp: String,
    val isActionRecommendation: Boolean = false,
    val suggestedAction: String? = null
)

class AiGymAssistant {

    suspend fun processQuery(
        prompt: String,
        currentUser: CurrentUser,
        members: List<Member>,
        leads: List<Lead>,
        invoices: List<Invoice>,
        trainers: List<Trainer>,
        attendance: List<AttendanceRecord>,
        expenses: List<ExpenseItem>
    ): String {
        // Simulate thoughtful generative inference based on actual ERP metrics
        delay(600)

        val query = prompt.lowercase()

        val activeMembers = members.count { it.effectiveStatus == MembershipStatus.ACTIVE }
        val expiredMembers = members.count { it.effectiveStatus == MembershipStatus.EXPIRED }
        val frozenMembers = members.count { it.effectiveStatus == MembershipStatus.FROZEN }
        val totalRevenue = invoices.sumOf { it.paidAmount }
        val pendingDues = members.sumOf { it.balanceDue }
        val totalExpenses = expenses.sumOf { it.amount }
        val netOperatingMargin = totalRevenue - totalExpenses

        return when {
            query.contains("summary") || query.contains("performance") || query.contains("overview") -> {
                """
                📊 **Executive Business Summary (Infotech AI)**
                • **Active Members**: $activeMembers (Across registered centers)
                • **At-Risk / Expired**: $expiredMembers members need urgent renewal outreach.
                • **Revenue Collected**: ₹${String.format("%.0f", totalRevenue)} (via Razorpay Mandates & POS)
                • **Operating Expenses**: ₹${String.format("%.0f", totalExpenses)}
                • **Net Operating Result**: ₹${String.format("%.0f", netOperatingMargin)}
                • **Today's Check-ins**: ${attendance.size} visits recorded.
                
                💡 **Recommendation**: Deploy WhatsApp 1-click renewal links to the $expiredMembers expired members to recoup an estimated ₹${(expiredMembers * 8000)} in renewals this month.
                """.trimIndent()
            }
            query.contains("churn") || query.contains("renew") || query.contains("expired") -> {
                val expiredList = members.filter { it.effectiveStatus == MembershipStatus.EXPIRED }
                val names = expiredList.joinToString(", ") { "${it.fullName} (${it.phone})" }
                """
                ⚠️ **Churn Risk & Expiration Report**
                • Found ${expiredList.size} memberships currently expired:
                  $names
                • **Action Draft Ready**:
                  "Hi [Member], your fitness journey at Titan Elite has paused! Renew before Friday to lock in your legacy rate with 0 registration fee."
                """.trimIndent()
            }
            query.contains("lead") || query.contains("sales") || query.contains("pipeline") -> {
                val trials = leads.filter { it.stage == LeadStage.TRIAL_BOOKED }
                """
                🎯 **Sales & Lead Intelligence**
                • Total Prospects: ${leads.size} in active CRM funnel
                • **Hot Trials Booked**: ${trials.size} trial sessions scheduled:
                  ${trials.joinToString("\n") { "  - ${it.fullName} (${it.phone}) interested in ${it.interestedPlan}" }}
                • Recommended Action: Assign front-desk followup 2 hours post-trial for same-day conversion discount.
                """.trimIndent()
            }
            query.contains("expense") || query.contains("profit") || query.contains("finance") -> {
                """
                💰 **Financial Health & Profitability**
                • Total Inflow: ₹${String.format("%.0f", totalRevenue)}
                • Total Outflow: ₹${String.format("%.0f", totalExpenses)}
                • Net Surplus: ₹${String.format("%.0f", netOperatingMargin)}
                • Uncollected Dues: ₹${String.format("%.0f", pendingDues)}
                • Top Expense Category: Rent & Payroll (68% of total operating budget)
                """.trimIndent()
            }
            query.contains("trainer") || query.contains("coach") -> {
                """
                🏋️ **Trainer Productivity Analysis**
                • Active Coaches: ${trainers.size}
                • Top Rated: ${trainers.maxByOrNull { it.rating }?.name} (${trainers.maxByOrNull { it.rating }?.rating} ⭐)
                • Highest Client Load: ${trainers.maxByOrNull { it.assignedMembersCount }?.name} with ${trainers.maxByOrNull { it.assignedMembersCount }?.assignedMembersCount} PT clients.
                • Utilization: Group classes currently averaging 82% capacity.
                """.trimIndent()
            }
            else -> {
                """
                🤖 **Infotech AI Assistant**
                I have analyzed your live gym data. You currently have $activeMembers active members and ₹${String.format("%.0f", totalRevenue)} in collections. 
                
                You can ask me:
                • "Give me a daily executive summary"
                • "Who is at risk of churn?"
                • "Analyze sales leads and follow-up priorities"
                • "How is our financial margin and expenses?"
                • "Summarize trainer workload"
                """.trimIndent()
            }
        }
    }
}
