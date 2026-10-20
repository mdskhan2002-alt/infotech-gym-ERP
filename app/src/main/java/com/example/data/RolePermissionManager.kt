package com.example.data

/**
 * Granular application permissions for Role-Based Access Control (RBAC).
 * Enforces least-privilege access across the Infotech Gym ERP system.
 */
enum class AppPermission(val code: String, val description: String) {
    // Navigation & Views
    VIEW_DASHBOARD("view:dashboard", "View high-level overview, revenue metrics, and attendance"),
    VIEW_MEMBERS("view:members", "Browse and search member profiles"),
    VIEW_ATTENDANCE("view:attendance", "Inspect physical access turnstile attendance history"),
    VIEW_FINANCES("view:finances", "Inspect invoices, revenue reports, and GST tax statements"),
    VIEW_OPERATIONS("view:operations", "View club expenses and pro-shop store inventory"),
    VIEW_CLASSES_TRAINERS("view:classes_trainers", "View trainer roster, classes, and schedules"),
    VIEW_CRM_LEADS("view:crm_leads", "View sales enquiries, walk-ins, and lead pipeline"),

    // Administrative & Management
    MANAGE_ORGANIZATION("manage:organization", "Update organization settings, KYC, and billing"),
    MANAGE_BRANCHES("manage:branches", "Add, configure, or retire club branch locations"),
    MANAGE_MEMBERS("manage:members", "Register new members, renew plans, freeze or cancel memberships"),
    MANAGE_PLANS("manage:plans", "Create, price, and update membership packages"),
    MANAGE_STAFF("manage:staff", "Manage trainers, receptionists, and staff salaries"),
    MANAGE_EXPENSES("manage:expenses", "Record facility expenses, rent, and utility costs"),
    MANAGE_CLASSES("manage:classes", "Create and schedule fitness classes with capacity limits"),

    // Check-in & Turnstiles
    PERFORM_CHECK_IN("perform:check_in", "Validate turnstile check-ins and grant physical entry"),

    // Invoicing & WhatsApp Billing
    MANAGE_BILLING("manage:billing", "Create invoices, record payments, and issue receipts"),
    SEND_WHATSAPP_BILL("send:whatsapp_bill", "Dispatch invoices and receipts via WhatsApp Business API"),

    // AI & Advanced Tools
    ACCESS_AI_ADVISOR("access:ai_advisor", "Access generative AI business advisor and churn analysis"),
    ACCESS_VOICE_TRANSCRIBE("access:voice_transcribe", "Record and transcribe audio voice notes"),

    // Data Governance & Disaster Recovery
    BACKUP_RESTORE_DATA("backup_restore:data", "Generate cryptographic backups and execute disaster recovery"),
    SUPER_ADMIN_CONSOLE("admin:saas_console", "Manage platform-wide SaaS subscriptions and gym tenants"),

    // Member Self-Service
    MEMBER_PORTAL_ACCESS("portal:self_service", "Access personal digital pass, class booking, and invoice history")
}

/**
 * Authoritative Role-Based Access Control (RBAC) Engine.
 *
 * Implements P0 Foundation Requirements:
 * - Least-privilege role definitions
 * - Centralized authorization check for UI components and backend workflows
 * - Enforces security boundaries for Super Admins, Owners, Managers, Receptionists, Trainers, Accountants, and Members.
 */
object RolePermissionManager {

    private val ROLE_PERMISSIONS: Map<UserRole, Set<AppPermission>> = mapOf(
        UserRole.SUPER_ADMIN to AppPermission.values().toSet(),

        UserRole.GYM_OWNER to setOf(
            AppPermission.VIEW_DASHBOARD,
            AppPermission.VIEW_MEMBERS,
            AppPermission.VIEW_ATTENDANCE,
            AppPermission.VIEW_FINANCES,
            AppPermission.VIEW_OPERATIONS,
            AppPermission.VIEW_CLASSES_TRAINERS,
            AppPermission.VIEW_CRM_LEADS,
            AppPermission.MANAGE_ORGANIZATION,
            AppPermission.MANAGE_BRANCHES,
            AppPermission.MANAGE_MEMBERS,
            AppPermission.MANAGE_PLANS,
            AppPermission.MANAGE_STAFF,
            AppPermission.MANAGE_EXPENSES,
            AppPermission.MANAGE_CLASSES,
            AppPermission.PERFORM_CHECK_IN,
            AppPermission.MANAGE_BILLING,
            AppPermission.SEND_WHATSAPP_BILL,
            AppPermission.ACCESS_AI_ADVISOR,
            AppPermission.ACCESS_VOICE_TRANSCRIBE,
            AppPermission.BACKUP_RESTORE_DATA
        ),

        UserRole.BRANCH_MANAGER to setOf(
            AppPermission.VIEW_DASHBOARD,
            AppPermission.VIEW_MEMBERS,
            AppPermission.VIEW_ATTENDANCE,
            AppPermission.VIEW_FINANCES,
            AppPermission.VIEW_OPERATIONS,
            AppPermission.VIEW_CLASSES_TRAINERS,
            AppPermission.VIEW_CRM_LEADS,
            AppPermission.MANAGE_MEMBERS,
            AppPermission.MANAGE_EXPENSES,
            AppPermission.MANAGE_CLASSES,
            AppPermission.PERFORM_CHECK_IN,
            AppPermission.MANAGE_BILLING,
            AppPermission.SEND_WHATSAPP_BILL,
            AppPermission.ACCESS_AI_ADVISOR,
            AppPermission.ACCESS_VOICE_TRANSCRIBE,
            AppPermission.BACKUP_RESTORE_DATA
        ),

        UserRole.RECEPTIONIST to setOf(
            AppPermission.VIEW_DASHBOARD,
            AppPermission.VIEW_MEMBERS,
            AppPermission.MANAGE_MEMBERS,
            AppPermission.VIEW_ATTENDANCE,
            AppPermission.PERFORM_CHECK_IN,
            AppPermission.MANAGE_BILLING,
            AppPermission.SEND_WHATSAPP_BILL,
            AppPermission.VIEW_CLASSES_TRAINERS,
            AppPermission.VIEW_CRM_LEADS,
            AppPermission.ACCESS_VOICE_TRANSCRIBE
        ),

        UserRole.TRAINER to setOf(
            AppPermission.VIEW_CLASSES_TRAINERS,
            AppPermission.VIEW_MEMBERS,
            AppPermission.ACCESS_VOICE_TRANSCRIBE
        ),

        UserRole.ACCOUNTANT to setOf(
            AppPermission.VIEW_DASHBOARD,
            AppPermission.VIEW_FINANCES,
            AppPermission.VIEW_MEMBERS,
            AppPermission.VIEW_OPERATIONS,
            AppPermission.MANAGE_EXPENSES,
            AppPermission.MANAGE_BILLING,
            AppPermission.SEND_WHATSAPP_BILL
        ),

        UserRole.MEMBER to setOf(
            AppPermission.MEMBER_PORTAL_ACCESS
        )
    )

    /**
     * Checks if a user role is authorized for a specific permission.
     */
    fun hasPermission(role: UserRole, permission: AppPermission): Boolean {
        return ROLE_PERMISSIONS[role]?.contains(permission) ?: false
    }

    /**
     * Returns the complete set of granted permissions for a role.
     */
    fun getPermissions(role: UserRole): Set<AppPermission> {
        return ROLE_PERMISSIONS[role] ?: emptySet()
    }

    /**
     * Throws SecurityException if the role lacks the required permission.
     */
    fun assertPermission(role: UserRole, permission: AppPermission) {
        if (!hasPermission(role, permission)) {
            throw SecurityException(
                "Access Denied: Role '${role.name}' does not hold required permission '${permission.code}' (${permission.description})"
            )
        }
    }
}
