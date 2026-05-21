package com.example.taskproject.data.model

// ── Enums ────────────────────────────────────────────────────────────────────
// Stockés en BDD comme strings (ex: "HIGH") via enum.name / TicketStatus.valueOf()

enum class Priority { LOW, MEDIUM, HIGH, CRITICAL }

enum class TicketStatus { BACKLOG, IN_PROGRESS, REVIEW, DONE }

// Rôle d'un membre dans un projet (OWNER = créateur, ADMIN = droits étendus, MEMBER = lecture/écriture)
enum class MemberRole { OWNER, ADMIN, MEMBER }

// Récurrence d'un ticket (NONE = pas de récurrence)
enum class Recurrence { NONE, DAILY, WEEKLY, MONTHLY }

// Type de rappel : EMAIL géré côté serveur, PUSH géré par ReminderScheduler + ReminderWorker
enum class ReminderType { EMAIL, PUSH }

enum class NotificationType {
    TICKET_ASSIGNED, TICKET_COMMENTED, TICKET_MENTIONED, REMINDER
}

enum class ActivityAction {
    CREATED, STATUS_CHANGED, PRIORITY_CHANGED, ASSIGNED, COMMENTED, ATTACHMENT_ADDED
}

// ── User ─────────────────────────────────────────────────────────────────────

data class User(
    val id: String,
    val email: String,
    val username: String,
    val passwordHash: String = "", // jamais stocké dans SessionManager, uniquement utilisé à la connexion
    val avatar: String? = null,
    val bio: String? = null,
    val isAdmin: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

// Version allégée de User pour les JOIN (assignee, creator, membres) — évite de charger tout le profil
data class UserLight(
    val id: String,
    val username: String,
    val avatar: String? = null,
    val email: String? = null
)

// ── Project ───────────────────────────────────────────────────────────────────

data class Project(
    val id: String,
    val name: String,
    val description: String? = null,
    val color: String = "#c9a84c",
    val isArchived: Boolean = false,
    val ownerId: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val owner: UserLight? = null,
    val members: List<ProjectMember> = emptyList(),
    val labels: List<Label> = emptyList(),
    val ticketCount: Int = 0
)

data class ProjectMember(
    val id: String,
    val projectId: String,
    val userId: String,
    val role: MemberRole = MemberRole.MEMBER,
    val joinedAt: Long = System.currentTimeMillis(),
    val user: UserLight? = null
)

// ── Column ────────────────────────────────────────────────────────────────────

data class Column(
    val id: String,
    val name: String,
    val color: String = "#64748b",
    val order: Int = 0,
    val projectId: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

// ── Label ─────────────────────────────────────────────────────────────────────

data class Label(
    val id: String,
    val name: String,
    val color: String = "#c9a84c",
    val projectId: String
)

// ── Ticket ────────────────────────────────────────────────────────────────────

data class Ticket(
    val id: String,
    val title: String,
    val description: String? = null,
    val status: TicketStatus = TicketStatus.BACKLOG,
    val priority: Priority = Priority.MEDIUM,
    val color: String? = null,
    val dueDate: Long? = null,
    val order: Int = 0,
    val recurrence: Recurrence = Recurrence.NONE,
    val projectId: String,
    val columnId: String? = null,
    val assigneeId: String? = null,
    val creatorId: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val assignee: UserLight? = null,
    val creator: UserLight? = null,
    val column: Column? = null,
    val labels: List<Label> = emptyList(),
    val comments: List<Comment> = emptyList(),
    val subTasks: List<SubTask> = emptyList(),
    val commentCount: Int = 0,
    val subTaskCount: Int = 0
)

// ── SubTask ───────────────────────────────────────────────────────────────────

data class SubTask(
    val id: String,
    val title: String,
    val isCompleted: Boolean = false,
    val order: Int = 0,
    val ticketId: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

// ── Comment ───────────────────────────────────────────────────────────────────

data class Comment(
    val id: String,
    val content: String,
    val ticketId: String,
    val authorId: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val author: UserLight? = null
)

// ── Reminder ──────────────────────────────────────────────────────────────────

data class Reminder(
    val id: String,
    val ticketId: String,
    val userId: String,
    val reminderDate: Long,
    val type: ReminderType = ReminderType.PUSH,
    val sent: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

// ── Attachment ────────────────────────────────────────────────────────────────

data class Attachment(
    val id: String,
    val ticketId: String,
    val userId: String,
    val filename: String,
    val originalName: String,
    val mimetype: String,
    val size: Long,
    val createdAt: Long = System.currentTimeMillis(),
    val user: UserLight? = null
)

// ── Notification ──────────────────────────────────────────────────────────────

data class Notification(
    val id: String,
    val userId: String,
    val type: NotificationType,
    val message: String,
    val isRead: Boolean = false,
    val ticketId: String? = null,
    val ticketTitle: String? = null,
    val ticketProjectId: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

// ── PersonalTask ──────────────────────────────────────────────────────────────

// Tâche perso de l'user (indépendante des projets), peut être liée à un ticket Kanban
data class PersonalTask(
    val id: String,
    val title: String,
    val isCompleted: Boolean = false,
    val dueDate: Long? = null,
    val priority: Priority = Priority.MEDIUM,
    val order: Int = 0,
    val userId: String,
    // Lien optionnel vers un ticket Kanban (affichage uniquement, pas de sync automatique)
    val linkedTicketId: String? = null,
    val linkedTicketTitle: String? = null,
    val linkedTicketProjectId: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

// ── ActivityLog ───────────────────────────────────────────────────────────────

data class ActivityLog(
    val id: String,
    val ticketId: String,
    val userId: String,
    val action: ActivityAction,
    val oldValue: String? = null,
    val newValue: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val user: UserLight? = null
)

// ── Auth ──────────────────────────────────────────────────────────────────────

data class AuthResult(
    val user: User,
    val token: String
)

// ── Dashboard ─────────────────────────────────────────────────────────────────

data class DashboardStats(
    val byStatus: Map<TicketStatus, Int>,
    val byPriority: Map<Priority, Int>,
    val projectProgress: List<ProjectProgress>
)

data class ProjectProgress(
    val id: String,
    val name: String,
    val color: String,
    val total: Int,
    val done: Int,
    val percent: Int
)

data class ActivityItem(
    val id: String,
    val type: String, // "ticket_created" ou "comment_added" — utilisé pour l'affichage dans le dashboard
    val date: Long,
    val user: UserLight,
    val projectId: String,
    val projectName: String,
    val ticketId: String,
    val ticketTitle: String,
    val excerpt: String? = null
)

// ── Search ────────────────────────────────────────────────────────────────────

data class SearchResults(
    val tickets: List<SearchTicket>,
    val projects: List<SearchProject>
)

data class SearchTicket(
    val id: String,
    val title: String,
    val description: String?,
    val status: TicketStatus,
    val priority: Priority,
    val projectId: String,
    val projectName: String,
    val projectColor: String,
    val assignee: UserLight? = null
)

data class SearchProject(
    val id: String,
    val name: String,
    val description: String?,
    val color: String,
    val ticketCount: Int
)

// ── Admin ─────────────────────────────────────────────────────────────────────

data class AdminUser(
    val id: String,
    val email: String,
    val username: String,
    val avatar: String?,
    val bio: String?,
    val createdAt: Long,
    val isAdmin: Boolean = false,
    val ownedProjectsCount: Int,
    val createdTicketsCount: Int,
    val commentsCount: Int
)
