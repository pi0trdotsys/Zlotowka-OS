package pl.nullpointerstudio.zlotowka

import org.junit.rules.ExternalResource
import pl.nullpointerstudio.zlotowka.data.CategoryEntity
import pl.nullpointerstudio.zlotowka.data.ContributionEntity
import pl.nullpointerstudio.zlotowka.data.ContributionSource
import pl.nullpointerstudio.zlotowka.data.GoalEntity
import pl.nullpointerstudio.zlotowka.data.PaymentMethod
import pl.nullpointerstudio.zlotowka.data.TransactionEntity
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.TimeZone

val WARSAW: ZoneId = ZoneId.of("Europe/Warsaw")

/** Obliczenia używają strefy domyślnej — testy muszą dawać ten sam wynik na Macu i w CI (UTC). */
class WarsawTimeZoneRule : ExternalResource() {
    private lateinit var previous: TimeZone
    override fun before() {
        previous = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone(WARSAW))
    }
    override fun after() = TimeZone.setDefault(previous)
}

/** "2026-10-25T23:30" czasu warszawskiego → epoch millis. */
fun at(local: String): Long = LocalDateTime.parse(local).atZone(WARSAW).toInstant().toEpochMilli()

fun tx(local: String, amountMinor: Long, categoryId: String = "transport") = TransactionEntity(
    title = "t", categoryId = categoryId, amountMinor = amountMinor, timestamp = at(local), method = PaymentMethod.CARD,
)

fun category(id: String, budgetMinor: Long = 0L, isImpulse: Boolean = false) =
    CategoryEntity(id, id, "•", "lime", budgetMinor, isImpulse = isImpulse)

fun goal(targetMinor: Long, savedMinor: Long = 0L, monthlyMinor: Long = 0L, id: String = "g") =
    GoalEntity(id, id, targetMinor, savedMinor, deadline = 0L, monthlyContribMinor = monthlyMinor, priority = 1)

fun contribution(local: String, amountMinor: Long, goalId: String = "g") =
    ContributionEntity(goalId = goalId, amountMinor = amountMinor, timestamp = at(local), source = ContributionSource.MANUAL)
